import java.util.*;

/** Offline checks for all five games. Run instructions are in README.md. */
public class GameTests {
    static int failures = 0;
    static void check(boolean ok, String msg) { if (!ok) { failures++; System.out.println("FAIL: " + msg); } }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        QuestionBank bank = new QuestionBank();
        String[] diffs = {"Easy", "Medium", "Hard", "Super Hard"};
        String[] types = {"quiz", "word-to-image", "image-to-word", "jigsaw", "crossword", "memory"};
        int puzzles = 0;
        for (String type : types) for (String d : diffs) {
            Set<String> signatures = new HashSet<>();
            for (int lv = 1; lv <= 50; lv++) {
                String name = GameFactory.canonical(type);
                String cat = name.equals("Quiz") ? "Mathematics" : "All";
                Game g = GameFactory.create(type, cat, d, lv, bank);
                Map<String, Object> pz = g.buildPuzzle();
                String json = Json.of(pz);
                puzzles++;
                check(!json.contains(g.getCorrectAnswerText()) || name.equals("Quiz") || name.equals("Word to Image") || name.equals("Image to Word") && g.getKind().equals("choice"),
                        name + " " + d + " " + lv + ": answer leaked");
                signatures.add(g instanceof MemoryGame ? Json.of(g.usePowerUp("Hint Bulb", Map.of())) : json);   // memory levels differ in their hidden layout
                if (g instanceof MemoryGame) for (PictureBank.Item it : PictureBank.items()) check(!json.contains(it.emoji()), "memory " + d + " " + lv + ": layout leaked in puzzle data");
                if (g instanceof CrosswordGame) validateCrossword(g, d, lv);
                if (g instanceof JigsawGame) {
                    int n = (int) pz.get("rows") * (int) pz.get("cols");
                    String id = String.join(",", java.util.stream.IntStream.range(0, n).mapToObj(String::valueOf).toList());
                    check(g.check(Map.of("placement", id)).won(), "jigsaw identity must win");
                    check(!g.check(Map.of("placement", "")).won(), "empty jigsaw must not win");
                }
            }
            check(signatures.size() == 50, type + " " + d + ": only " + signatures.size() + " distinct levels out of 50");
        }
        // Quiz: all 4 categories x 4 difficulties x 50 levels must be solvable and not repeat
        for (String cat : GameFactory.QUIZ_CATEGORIES) for (String d : diffs) {
            Set<String> prompts = new HashSet<>();
            for (int lv = 1; lv <= 50; lv++) {
                Game g = GameFactory.create("quiz", cat, d, lv, bank);
                List<Map<String, Object>> opts = (List<Map<String, Object>>) g.buildPuzzle().get("options");
                boolean solvable = false;
                for (Map<String, Object> o : opts) {
                    Game fresh = GameFactory.create("quiz", cat, d, lv, bank);
                    if (fresh.check(Map.of("answer", String.valueOf(o.get("id")))).won()) { solvable = true; check(String.valueOf(o.get("text")).equalsIgnoreCase(g.getCorrectAnswerText()), cat + " answer label mismatch"); }
                }
                check(solvable, "quiz " + cat + " " + d + " " + lv + " has no correct option");
                check(opts.size() >= 3, "quiz " + cat + " " + d + " " + lv + " too few options");
                prompts.add((String) g.buildPuzzle().get("prompt"));
            }
            check(prompts.size() >= 48, "quiz " + cat + " " + d + ": only " + prompts.size() + " distinct questions");
        }
        // Memory Matrix: real play through act(), mismatch lock, power-ups, score penalty
        for (String d : diffs) {
            Game g = GameFactory.create("memory", "All", d, 1, bank);
            int n = (int) g.buildPuzzle().get("rows") * (int) g.buildPuzzle().get("cols");
            check(!g.check(Map.of()).won(), "memory must not be won before playing");
            List<Map<String, Object>> peek = (List<Map<String, Object>>) g.usePowerUp("Hint Bulb", Map.of()).get("cards");
            check(peek.size() == n, "peek shows all " + n + " hidden cards");
            Map<String, List<Integer>> by = new LinkedHashMap<>();
            for (Map<String, Object> c : peek) by.computeIfAbsent((String) c.get("symbol"), k -> new ArrayList<>()).add((int) c.get("i"));
            check(by.size() == n / 2 && by.values().stream().allMatch(l -> l.size() == 2), "memory deck: every picture appears exactly twice");
            List<List<Integer>> deck = new ArrayList<>(by.values());
            // wrong pair -> no match, then the board is locked until the flip-back time passes
            Map<String, Object> r1 = g.act(Map.of("card", String.valueOf(deck.get(0).get(0))));
            check("first".equals(r1.get("state")), "first flip");
            Map<String, Object> r2 = g.act(Map.of("card", String.valueOf(deck.get(1).get(0))));
            check(Boolean.FALSE.equals(r2.get("match")) && (int) r2.get("moves") == 1, "different pictures do not match");
            boolean locked = false;
            try { g.act(Map.of("card", String.valueOf(deck.get(2).get(0)))); } catch (IllegalArgumentException e) { locked = true; }
            check(locked, "flip right after a mismatch must be rejected (server-side lock)");
            try { Thread.sleep((int) r2.get("flipBackMs") + 50); } catch (InterruptedException e) { }
            boolean doubleFlip = false;
            g.act(Map.of("card", String.valueOf(deck.get(0).get(0))));
            try { g.act(Map.of("card", String.valueOf(deck.get(0).get(0)))); } catch (IllegalArgumentException e) { doubleFlip = true; }
            check(doubleFlip, "same card cannot be flipped twice");
            check(g.usePowerUp("Magic Hand", Map.of()).get("resetFirst").equals(Boolean.TRUE), "Magic Hand puts a half-flipped card back");
            // flip the rest by hand (matching pairs only), skipping the pair Magic Hand already matched
            int solvedByHand = 0;
            for (List<Integer> pair : deck) {
                try {
                    g.act(Map.of("card", String.valueOf(pair.get(0))));
                    Map<String, Object> r = g.act(Map.of("card", String.valueOf(pair.get(1))));
                    check(Boolean.TRUE.equals(r.get("match")), "matching pair must match"); solvedByHand++;
                } catch (IllegalArgumentException alreadyMatched) { /* matched by Magic Hand */ }
            }
            check(g.check(Map.of()).won(), "memory " + d + " is won after all pairs");
            check(g.scorePenalty() == 5 + 2 * 10, "memory penalty = 1 wrong flip x5 + 2 power-ups x10, was " + g.scorePenalty());
            check(solvedByHand == n / 2 - 1, "Magic Hand matched exactly one pair");
            boolean over = false;
            try { g.usePowerUp("Power Bomb", Map.of()); } catch (IllegalArgumentException e) { over = true; }
            check(over, "power-up with nothing left to match must be refused (and not consumed)");
        }
        Game bomb = GameFactory.create("memory", "All", "Easy", 2, bank);
        Map<String, Object> bx = bomb.usePowerUp("Power Bomb", Map.of());
        check(((List<?>) bx.get("pairs")).size() == 2 && (int) bx.get("pairsFound") == 2, "Power Bomb matches two pairs");
        check(((Map<?, ?>) bomb.usePowerUp("Extra Life", Map.of())).get("effect").equals("time") && bomb.getBonusSeconds() == 15, "Extra Life adds 15 seconds in memory");
        check(GameFactory.canonical("memory").equals("Memory Matrix") && GameFactory.canonical("Memory Matrix").equals("Memory Matrix"), "memory ids map to one name");
        check(rp2().score("Easy", 20, 0) == 140 && new RewardPolicy().score("Easy", 0, 500) == 10, "score formula uses the penalty and never drops below 10");
        // timers / coins / scoring
        RewardPolicy rp = new RewardPolicy();
        check(rp.timeLimitSeconds("Easy") == 30 && rp.timeLimitSeconds("Medium") == 45 && rp.timeLimitSeconds("Hard") == 60 && rp.timeLimitSeconds("Super Hard") == 90, "timers");
        check(rp.coinsFor("Easy") == 2 && rp.coinsFor("Medium") == 3 && rp.coinsFor("Hard") == 5 && rp.coinsFor("Super Hard") == 8, "coins");
        // sequential unlocking
        ProgressService ps = new ProgressService();
        User u = new User("t", "x");
        check(ps.canStart(u, "k", 1) && !ps.canStart(u, "k", 2), "level 2 locked at start");
        check(ps.markClearedOnce(u, "k", 1) && !ps.markClearedOnce(u, "k", 1), "reward claim only once");
        check(ps.canStart(u, "k", 2) && !ps.canStart(u, "k", 3), "level 2 unlocks after level 1");
        // sign-up rules (AccountValidator + Avatar)
        check(AccountValidator.checkUsername("ab") != null, "username too short must fail");
        check(AccountValidator.checkUsername("abcdefghijklmnop") != null, "username longer than 15 must fail");
        check(AccountValidator.checkUsername("bad name!") != null, "username with symbols must fail");
        check(AccountValidator.checkUsername("Puzzle_Player1") == null, "valid username must pass");
        check(AccountValidator.checkPassword("short1", "x") != null, "password under 8 must fail");
        check(AccountValidator.checkPassword("onlyletters", "x") != null, "password without a number must fail");
        check(AccountValidator.checkPassword("12345678", "x") != null, "password without a letter must fail");
        check(AccountValidator.checkPassword("puzzle123", "puzzle123") != null, "password equal to username must fail");
        check(AccountValidator.checkPassword("puzzle123", "anabiya") == null, "valid password must pass");
        check(AccountValidator.strength("abc", "x") == 0 && AccountValidator.strength("puzzle123", "x") == 1
                && AccountValidator.strength("Puzzle1234", "x") == 2 && AccountValidator.strength("Puzzle!1234xyz", "x") == 3, "strength levels 0-3");
        check(AccountValidator.checkDisplayName("") == null && AccountValidator.checkDisplayName("Ana Biya") == null && AccountValidator.checkDisplayName("<script>") != null, "display name rules");
        check(AccountValidator.cleanDisplayName("  ", "anabiya").equals("anabiya"), "empty display name falls back to username");
        check(Avatar.fromId("owl") == Avatar.OWL, "avatar lookup");
        boolean rejected = false;
        try { Avatar.fromId("dragon"); } catch (IllegalArgumentException e) { rejected = true; }
        check(rejected, "unknown avatar must be rejected");
        check(AccountValidator.cleanFavorite("").equals("") && AccountValidator.cleanFavorite("jigsaw").equals("Jigsaw Puzzle"), "favourite game cleaning");
        // shop
        ShopService shop = new ShopService();
        u.addCoins(30);
        shop.purchase(u, "Magic Hand");
        check(u.getCoins() == 10 && u.getInventory().get("Magic Hand") == 1, "shop purchase");
        System.out.println(puzzles + " puzzles generated; failures: " + failures);
        if (failures > 0) System.exit(1);
    }

    static RewardPolicy rp2() { return new RewardPolicy(); }

    @SuppressWarnings("unchecked")
    static void validateCrossword(Game g, String d, int lv) {
        Map<String, Object> pz = g.buildPuzzle();
        List<String> layout = (List<String>) pz.get("layout");
        List<Map<String, Object>> across = (List<Map<String, Object>>) pz.get("across"), down = (List<Map<String, Object>>) pz.get("down");
        int want = new int[]{3, 5, 7, 9}[List.of("Easy", "Medium", "Hard", "Super Hard").indexOf(d)];
        String tag = "crossword " + d + " " + lv;
        check(across.size() + down.size() == want, tag + ": has " + (across.size() + down.size()) + " words, wanted " + want);
        int rows = layout.size(), cols = layout.get(0).length();
        // every run of 2+ open cells must be exactly one listed clue
        int runs = 0;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            if (layout.get(r).charAt(c) == '#') continue;
            if ((c == 0 || layout.get(r).charAt(c - 1) == '#') && c + 1 < cols && layout.get(r).charAt(c + 1) != '#') {
                int l = 0; while (c + l < cols && layout.get(r).charAt(c + l) != '#') l++;
                final int len = l;
                runs++; final int rr = r, cc = c;
                check(across.stream().anyMatch(m -> (int) m.get("r") == rr && (int) m.get("c") == cc && (int) m.get("len") == len), tag + ": stray across run at " + r + "," + c);
            }
            if ((r == 0 || layout.get(r - 1).charAt(c) == '#') && r + 1 < rows && layout.get(r + 1).charAt(c) != '#') {
                int l = 0; while (r + l < rows && layout.get(r + l).charAt(c) != '#') l++;
                final int len = l;
                runs++; final int rr = r, cc = c;
                check(down.stream().anyMatch(m -> (int) m.get("r") == rr && (int) m.get("c") == cc && (int) m.get("len") == len), tag + ": stray down run at " + r + "," + c);
            }
        }
        check(runs == want, tag + ": runs " + runs + " vs words " + want);
        // solve it with Power Bombs and confirm the checker agrees
        StringBuilder sb = new StringBuilder();
        char[][] grid = new char[rows][cols];
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) grid[r][c] = layout.get(r).charAt(c);
        for (int i = 0; i < want; i++) {
            StringJoiner j = new StringJoiner("|");
            for (char[] row : grid) j.add(new String(row));
            Map<String, Object> fx;
            try { fx = g.usePowerUp("Power Bomb", Map.of("grid", j.toString())); } catch (IllegalArgumentException e) { break; }
            for (Map<String, Object> cell : (List<Map<String, Object>>) fx.get("cells")) grid[(int) cell.get("r")][(int) cell.get("c")] = ((String) cell.get("ch")).charAt(0);
        }
        StringJoiner j = new StringJoiner("|");
        for (char[] row : grid) j.add(new String(row));
        check(g.check(Map.of("grid", j.toString())).won(), tag + ": not solvable via power bombs");
        check(!g.check(Map.of("grid", "")).won(), tag + ": empty grid must not win");
    }
}
