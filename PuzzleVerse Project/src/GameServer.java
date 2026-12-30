import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** HTTP layer. It only routes requests: every game rule lives in the Game classes and services. */
public class GameServer implements HttpHandler {
    private final UserManager users = new UserManager();
    private final QuestionBank questions = new QuestionBank();
    private final ProgressService progress = new ProgressService();
    private final RewardPolicy rewardPolicy = new RewardPolicy();
    private final ShopService shop = new ShopService();
    private final Path web = Path.of("web");
    private final Map<String, Round> rounds = new ConcurrentHashMap<>();
    private static final List<String> GAME_NAMES = List.of("Word to Image", "Image to Word", "Jigsaw Puzzle", "Crossword", "Quiz", "Memory Matrix");

    /** One running level for one logged-in user. The timer starts here, on the server. */
    private static final class Round {
        final String type, category, difficulty;
        final int level;
        final Game game;
        final long started = System.currentTimeMillis();
        boolean finished = false;
        Round(String t, String c, String d, int l, Game g) { type = t; category = c; difficulty = d; level = l; game = g; }
    }

    @Override public void handle(HttpExchange x) throws IOException {
        try {
            String path = x.getRequestURI().getPath();
            if (path.startsWith("/api/")) { api(x, path); return; }
            serve(x, path.equals("/") ? "index.html" : path.substring(1));
        } catch (Exception e) {
            json(x, 400, Json.of(Json.map("error", e.getMessage() == null ? "Request failed" : e.getMessage())));
        }
    }

    private void api(HttpExchange x, String path) throws Exception {
        Map<String, String> p = params(x);
        String token = x.getRequestHeaders().getFirst("X-Session");
        if (path.equals("/api/avatars")) { json(x, 200, Json.of(Json.map("avatars", Avatar.payload(), "games", GAME_NAMES))); return; }
        if (path.equals("/api/check-username")) {   // live check while the player types (step 1)
            String typed = p.getOrDefault("username", "");
            String problem = AccountValidator.checkUsername(typed);
            boolean free = problem == null && users.isUsernameFree(typed);
            json(x, 200, Json.of(Json.map("available", free, "message", problem != null ? problem : free ? "Great, this username is available." : "This username is already taken.")));
            return;
        }
        if (path.equals("/api/check-password")) {   // strength meter and checklist (step 2)
            String pass = p.getOrDefault("password", ""), user = p.getOrDefault("username", "");
            List<Map<String, Object>> rules = new ArrayList<>();
            for (AccountValidator.Rule r : AccountValidator.passwordRules(pass, user)) rules.add(Json.map("text", r.text(), "ok", r.ok()));
            int strength = AccountValidator.strength(pass, user);
            json(x, 200, Json.of(Json.map("valid", AccountValidator.checkPassword(pass, user) == null, "strength", strength,
                    "label", AccountValidator.strengthLabel(strength), "rules", rules)));
            return;
        }
        if (path.equals("/api/register")) {
            String t = users.register(p.getOrDefault("username", ""), p.getOrDefault("password", ""), p.getOrDefault("confirm", ""),
                    p.getOrDefault("displayName", ""), p.getOrDefault("avatar", ""), p.getOrDefault("favorite", ""));
            json(x, 200, Json.of(Json.map("token", t, "username", users.get(t).getUsername(), "welcomeCoins", UserManager.WELCOME_COINS)));
            return;
        }
        if (path.equals("/api/login")) {
            String t = users.login(p.getOrDefault("username", ""), p.getOrDefault("password", ""));
            json(x, 200, Json.of(Json.map("token", t, "username", users.get(t).getUsername())));
            return;
        }
        if (path.equals("/api/logout")) { users.logout(token); rounds.remove(token == null ? "" : token); json(x, 200, "{\"ok\":true}"); return; }
        User u = users.get(token);
        if (u == null) { json(x, 401, "{\"error\":\"Please log in first.\"}"); return; }

        switch (path) {
            case "/api/me" -> json(x, 200, Json.of(profile(u)));
            case "/api/levels" -> {
                String type = GameFactory.canonical(p.get("type"));
                String key = key(type, GameFactory.categoryFor(type, p.getOrDefault("category", "")), rewardPolicy.checkDifficulty(p.getOrDefault("difficulty", "")));
                json(x, 200, Json.of(Json.map("unlocked", progress.getNextUnlocked(u, key), "cleared", progress.getClearedLevels(u, key), "total", progress.getTotalLevels())));
            }
            case "/api/start" -> start(x, u, token, p);
            case "/api/check" -> json(x, 200, Json.of(activeRound(token).game.progress(p)));
            case "/api/answer" -> answer(x, u, token, p);
            case "/api/powerup" -> powerUp(x, u, token, p);
            case "/api/act" -> json(x, 200, Json.of(activeRound(token).game.act(p)));   // live moves (Memory Matrix)
            case "/api/shop" -> {
                synchronized (u) { shop.purchase(u, p.getOrDefault("item", "")); users.save(); }
                json(x, 200, Json.of(profile(u)));
            }
            default -> json(x, 404, "{\"error\":\"API route not found.\"}");
        }
    }

    private void start(HttpExchange x, User u, String token, Map<String, String> p) throws IOException {
        String type = GameFactory.canonical(p.get("type"));
        String cat = GameFactory.categoryFor(type, p.getOrDefault("category", ""));
        String diff = rewardPolicy.checkDifficulty(p.getOrDefault("difficulty", ""));
        int level;
        try { level = Integer.parseInt(p.getOrDefault("level", "1")); } catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid level."); }
        if (!progress.canStart(u, key(type, cat, diff), level)) throw new IllegalArgumentException("Level must be 1-50 and the previous level must be cleared first.");
        Game game = GameFactory.create(type, cat, diff, level, questions);
        rounds.put(token, new Round(type, cat, diff, level, game));
        Map<String, Object> out = Json.map("type", type, "category", cat, "difficulty", diff, "level", level, "kind", game.getKind(),
                "instruction", game.getInstruction(), "timer", rewardPolicy.timeLimitSeconds(diff), "attempts", game.getAttemptsLeft());
        out.putAll(game.buildPuzzle());
        json(x, 200, Json.of(out));
    }

    /** Returns the running round, or throws if there is none or the server clock says time is up. */
    private Round activeRound(String token) {
        Round r = token == null ? null : rounds.get(token);
        if (r == null || r.finished) throw new IllegalArgumentException("Start a level first.");
        if (rewardPolicy.millisLeft(r.started, r.difficulty, r.game.getBonusSeconds()) < -2000) {
            r.finished = true;
            throw new IllegalArgumentException("Time is up. Try this level again.");
        }
        return r;
    }

    private void answer(HttpExchange x, User u, String token, Map<String, String> p) throws IOException {
        Round r = activeRound(token);
        long secondsLeft = Math.max(0, rewardPolicy.millisLeft(r.started, r.difficulty, r.game.getBonusSeconds()) / 1000);
        Game.Outcome o = r.game.check(p);
        Map<String, Object> out = Json.map("won", o.won(), "feedback", o.feedback(), "correctParts", o.correctParts(), "totalParts", o.totalParts());
        synchronized (u) {
            if (o.won()) {
                r.finished = true;
                String gameKey = key(r.type, r.category, r.difficulty);
                int score = rewardPolicy.score(r.difficulty, secondsLeft, r.game.scorePenalty());
                boolean first = progress.markClearedOnce(u, gameKey, r.level);   // coins only the first time
                int reward = first ? rewardPolicy.coinsFor(r.difficulty) : 0;
                if (first) u.addCoins(reward);
                u.getScores().merge(gameKey + "|" + r.level, score, Math::max);
                users.save();
                out.putAll(Json.map("finished", true, "retry", false, "reward", reward, "score", score, "alreadyCleared", !first,
                        "coins", u.getCoins(), "explanation", r.game.getExplanation(), "answer", r.game.getCorrectAnswerText(),
                        "hasNext", r.level < progress.getTotalLevels()));
            } else {
                boolean retry = r.game.registerMistake();
                if (!retry) r.finished = true;
                out.putAll(Json.map("finished", !retry, "retry", retry, "attempts", r.game.getAttemptsLeft(), "reward", 0, "score", 0));
                if (!retry) out.putAll(Json.map("answer", r.game.getCorrectAnswerText(), "explanation", r.game.getExplanation()));
            }
        }
        json(x, 200, Json.of(out));
    }

    private void powerUp(HttpExchange x, User u, String token, Map<String, String> p) throws IOException {
        Round r = activeRound(token);
        String item = p.getOrDefault("item", "");
        shop.getPrice(item);   // throws if the name is not a real power-up
        synchronized (u) {
            if (u.getInventory().getOrDefault(item, 0) < 1) throw new IllegalArgumentException("You do not own this power-up.");
            Map<String, Object> effect = r.game.usePowerUp(item, p);   // may throw: then nothing is consumed
            shop.consume(u, item);
            users.save();
            effect.put("item", item);
            effect.put("inventory", u.getInventory());
            json(x, 200, Json.of(effect));
        }
    }

    private Map<String, Object> profile(User u) {
        Map<String, Object> perGame = new LinkedHashMap<>();
        for (String g : GAME_NAMES) perGame.put(g, progress.countCleared(u, g));
        return Json.map("username", u.getUsername(), "displayName", u.getDisplayName(), "avatar", u.getAvatar().getEmoji(),
                "favoriteGame", u.getFavoriteGame(), "coins", u.getCoins(), "inventory", u.getInventory(),
                "clearedCount", u.getCleared().size(), "totalScore", u.getTotalScore(), "progress", perGame);
    }

    private String key(String t, String c, String d) { return t + "|" + c + "|" + d; }

    private Map<String, String> params(HttpExchange x) throws IOException {
        String raw = x.getRequestURI().getRawQuery();
        if ("post".equalsIgnoreCase(x.getRequestMethod())) {
            String body = new String(x.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            raw = raw == null ? body : raw + "&" + body;
        }
        Map<String, String> m = new HashMap<>();
        if (raw != null && !raw.isEmpty()) for (String s : raw.split("&")) {
            String[] a = s.split("=", 2);
            m.put(URLDecoder.decode(a[0], StandardCharsets.UTF_8), a.length > 1 ? URLDecoder.decode(a[1], StandardCharsets.UTF_8) : "");
        }
        return m;
    }

    private void serve(HttpExchange x, String name) throws IOException {
        Path root = web.toAbsolutePath().normalize(), f = root.resolve(name).normalize();
        if (!f.startsWith(root) || !Files.exists(f) || Files.isDirectory(f)) {
            byte[] b = "Not found".getBytes();
            x.sendResponseHeaders(404, b.length);
            x.getResponseBody().write(b);
            x.close();
            return;
        }
        String type = name.endsWith(".css") ? "text/css" : name.endsWith(".js") ? "application/javascript" : name.endsWith(".svg") ? "image/svg+xml" : "text/html";
        byte[] b = Files.readAllBytes(f);
        x.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        x.getResponseHeaders().set("Cache-Control", "no-cache");
        x.sendResponseHeaders(200, b.length);
        x.getResponseBody().write(b);
        x.close();
    }

    private void json(HttpExchange x, int status, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.sendResponseHeaders(status, b.length);
        x.getResponseBody().write(b);
        x.close();
    }
}
