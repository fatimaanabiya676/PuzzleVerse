import java.util.*;

/**
 * Memory Matrix: Java hides every card. The browser flips ONE card at a time by asking Java (act()),
 * and Java answers with that card's picture. So the layout can never be read from the page.
 * Java also decides: matches, moves, the flip-back delay, power-ups and the score penalty.
 */
public final class MemoryGame extends Game {
    private final int rows, cols, pairs, flipBackMs;
    private final String[] cards;          // the secret picture on every card
    private final boolean[] matched;
    private int firstCard = -1, moves = 0, mismatches = 0, pairsFound = 0;
    private long lockedUntil = 0;          // server clock: cards cannot be flipped while two wrong cards are still showing

    public MemoryGame(String difficulty, int level) {
        super("Memory Matrix", "All", difficulty, level);
        int d = diffIndex();
        this.rows = new int[]{3, 4, 4, 5}[d];
        this.cols = new int[]{4, 4, 5, 6}[d];
        this.pairs = rows * cols / 2;
        // Higher levels flip wrong cards back faster, so you have less time to memorise them.
        this.flipBackMs = Math.max(350, new int[]{1100, 900, 700, 550}[d] - (level - 1) * 6);
        List<PictureBank.Item> all = new ArrayList<>(PictureBank.items());
        Collections.shuffle(all, random(5));
        List<String> deck = new ArrayList<>();
        for (int i = 0; i < pairs; i++) { deck.add(all.get(i).emoji()); deck.add(all.get(i).emoji()); }
        Collections.shuffle(deck, random(6));
        this.cards = deck.toArray(new String[0]);
        this.matched = new boolean[cards.length];
    }

    @Override public String getKind() { return "memory"; }
    @Override public String getInstruction() { return "Flip two cards at a time and match all " + pairs + " pairs before the timer ends."; }
    @Override public String getCorrectAnswerText() { return "all " + pairs + " pairs matched"; }
    @Override public String getExplanation() { return "You matched all " + pairs + " pairs in " + moves + " moves."; }

    /** Memory has no "wrong answer": the penalty comes from wrong flips and power-ups. */
    @Override public int scorePenalty() { return mismatches * 5 + getPowerUpsUsed() * 10; }

    @Override public Map<String, Object> buildPuzzle() {
        // Only the size and speed are sent. The pictures stay secret inside Java.
        return Json.map("prompt", "Match all the pairs", "rows", rows, "cols", cols, "pairs", pairs, "flipBackMs", flipBackMs, "back", "🧠");
    }

    /** One flip. Called by the browser through /api/act with card=<index>. */
    @Override public synchronized Map<String, Object> act(Map<String, String> in) {
        int i;
        try { i = Integer.parseInt(in.getOrDefault("card", "").trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Pick a card first."); }
        if (i < 0 || i >= cards.length) throw new IllegalArgumentException("That card does not exist.");
        if (matched[i]) throw new IllegalArgumentException("That card is already matched.");
        if (i == firstCard) throw new IllegalArgumentException("That card is already face up.");
        if (System.currentTimeMillis() < lockedUntil) throw new IllegalArgumentException("Wait for the cards to flip back.");

        if (firstCard < 0) {                                  // first card of a pair
            firstCard = i;
            return Json.map("state", "first", "card", i, "symbol", cards[i]);
        }
        int a = firstCard;                                    // second card of a pair
        firstCard = -1;
        moves++;
        boolean same = cards[a].equals(cards[i]);
        if (same) { matched[a] = true; matched[i] = true; pairsFound++; }
        else { mismatches++; lockedUntil = System.currentTimeMillis() + flipBackMs - 150; }
        return Json.map("state", "second", "a", a, "b", i, "symbolA", cards[a], "symbolB", cards[i], "match", same,
                "moves", moves, "pairsFound", pairsFound, "done", pairsFound == pairs, "flipBackMs", flipBackMs);
    }

    @Override public synchronized Outcome check(Map<String, String> in) {
        boolean ok = pairsFound == pairs;
        return new Outcome(ok, ok ? "All pairs matched!" : pairsFound + " of " + pairs + " pairs matched so far.", pairsFound, pairs);
    }

    /** Hint Bulb = Peek (shows every hidden card for a moment). Magic Hand = 1 pair, Power Bomb = 2 pairs matched for you. */
    @Override protected synchronized Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        switch (item) {
            case "Hint Bulb": {
                List<Map<String, Object>> hidden = new ArrayList<>();
                for (int i = 0; i < cards.length; i++) if (!matched[i]) hidden.add(Json.map("i", i, "symbol", cards[i]));
                if (hidden.isEmpty()) throw new IllegalArgumentException("Every pair is already matched.");
                return Json.map("effect", "peek", "ms", 1200 + pairs * 100, "cards", hidden, "text", "Hint Bulb shows all hidden cards for a moment.");
            }
            case "Magic Hand": return matchPairs(1, "Magic Hand matched one pair for you.");
            case "Power Bomb": return matchPairs(2, "Power Bomb matched two pairs for you.");
            default: throw new IllegalArgumentException("Unknown power-up.");
        }
    }

    private Map<String, Object> matchPairs(int count, String text) {
        Map<String, List<Integer>> bySymbol = new LinkedHashMap<>();
        for (int i = 0; i < cards.length; i++) if (!matched[i]) bySymbol.computeIfAbsent(cards[i], k -> new ArrayList<>()).add(i);
        List<String> open = new ArrayList<>(bySymbol.keySet());
        if (open.isEmpty()) throw new IllegalArgumentException("Every pair is already matched.");
        Collections.shuffle(open, powerUpRandom());
        boolean resetFirst = firstCard >= 0;                  // a half-flipped card goes back face down
        firstCard = -1;
        List<Map<String, Object>> done = new ArrayList<>();
        for (String symbol : open.subList(0, Math.min(count, open.size()))) {
            List<Integer> two = bySymbol.get(symbol);
            matched[two.get(0)] = true; matched[two.get(1)] = true; pairsFound++;
            done.add(Json.map("a", two.get(0), "b", two.get(1), "symbol", symbol));
        }
        return Json.map("effect", "match", "pairs", done, "pairsFound", pairsFound, "done", pairsFound == pairs, "resetFirst", resetFirst, "text", text);
    }
}
