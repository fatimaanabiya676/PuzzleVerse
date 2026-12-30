import java.util.*;

/**
 * Crossword: Java builds a real interlocking grid from the word bank, numbers it, writes Across/Down
 * clues and checks every word the player types. Words are never sent to the browser.
 */
public final class CrosswordGame extends Game {
    private static final int SIZE = 15;

    private record Entry(String word, String clue, int r, int c, boolean across) { }

    private final List<Entry> entries = new ArrayList<>();
    private final Map<Entry, Integer> numbers = new HashMap<>();
    private char[][] solution;
    private boolean[][] given;
    private int rows, cols;

    public CrosswordGame(String difficulty, int level) {
        super("Crossword", "All", difficulty, level);
        int want = new int[]{3, 5, 7, 9}[diffIndex()];
        int maxLen = diffIndex() == 0 ? 6 : 10;
        List<String[]> bank = new ArrayList<>();
        for (String[] e : WordBank.entries()) if (e[0].length() <= maxLen) bank.add(e);
        Collections.shuffle(bank, random(2));
        buildGrid(bank, want, random(3));
        numberAndCrop();
    }

    // ---------- generator ----------
    private void buildGrid(List<String[]> bank, int want, Random rng) {
        char[][] g = new char[SIZE][SIZE];
        boolean[][][] used = new boolean[2][SIZE][SIZE];   // [0] across, [1] down
        List<Entry> placed = new ArrayList<>();
        for (String[] e : bank) {
            if (placed.size() >= want) break;
            String w = e[0];
            if (placed.isEmpty()) {
                int c = (SIZE - w.length()) / 2;
                put(g, used, placed, w, e[1], SIZE / 2, c, true);
                continue;
            }
            List<int[]> options = new ArrayList<>();
            for (Entry p : placed) {
                for (int i = 0; i < w.length(); i++) for (int j = 0; j < p.word().length(); j++) {
                    if (w.charAt(i) != p.word().charAt(j)) continue;
                    if (p.across()) options.add(new int[]{p.r() - i, p.c() + j, 0});   // new word goes down
                    else options.add(new int[]{p.r() + j, p.c() - i, 1});               // new word goes across
                }
            }
            Collections.shuffle(options, rng);
            for (int[] o : options) {
                boolean across = o[2] == 1;
                if (canPlace(g, used, w, o[0], o[1], across)) { put(g, used, placed, w, e[1], o[0], o[1], across); break; }
            }
        }
        entries.addAll(placed);
        solution = g;
    }

    private static boolean inside(int r, int c) { return r >= 0 && c >= 0 && r < SIZE && c < SIZE; }

    private boolean canPlace(char[][] g, boolean[][][] used, String w, int r, int c, boolean across) {
        int dr = across ? 0 : 1, dc = across ? 1 : 0, len = w.length();
        if (!inside(r, c) || !inside(r + dr * (len - 1), c + dc * (len - 1))) return false;
        if (inside(r - dr, c - dc) && g[r - dr][c - dc] != 0) return false;
        if (inside(r + dr * len, c + dc * len) && g[r + dr * len][c + dc * len] != 0) return false;
        int crossings = 0;
        for (int i = 0; i < len; i++) {
            int rr = r + dr * i, cc = c + dc * i;
            if (g[rr][cc] != 0) {
                if (g[rr][cc] != w.charAt(i) || used[across ? 0 : 1][rr][cc]) return false;
                crossings++;
            } else {
                // a brand-new letter must not touch other letters sideways
                if (inside(rr - dc, cc - dr) && g[rr - dc][cc - dr] != 0) return false;
                if (inside(rr + dc, cc + dr) && g[rr + dc][cc + dr] != 0) return false;
            }
        }
        return crossings > 0;
    }

    private void put(char[][] g, boolean[][][] used, List<Entry> placed, String w, String clue, int r, int c, boolean across) {
        for (int i = 0; i < w.length(); i++) {
            int rr = across ? r : r + i, cc = across ? c + i : c;
            g[rr][cc] = w.charAt(i);
            used[across ? 0 : 1][rr][cc] = true;
        }
        placed.add(new Entry(w, clue, r, c, across));
    }

    /** Crops empty borders, numbers the clues in reading order and decides the pre-filled letters. */
    private void numberAndCrop() {
        int minR = SIZE, minC = SIZE, maxR = 0, maxC = 0;
        for (int r = 0; r < SIZE; r++) for (int c = 0; c < SIZE; c++) if (solution[r][c] != 0) {
            minR = Math.min(minR, r); maxR = Math.max(maxR, r); minC = Math.min(minC, c); maxC = Math.max(maxC, c);
        }
        rows = maxR - minR + 1;
        cols = maxC - minC + 1;
        char[][] cropped = new char[rows][cols];
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) cropped[r][c] = solution[r + minR][c + minC];
        solution = cropped;
        List<Entry> shifted = new ArrayList<>();
        for (Entry e : entries) shifted.add(new Entry(e.word(), e.clue(), e.r() - minR, e.c() - minC, e.across()));
        entries.clear();
        entries.addAll(shifted);

        TreeSet<Integer> starts = new TreeSet<>();
        for (Entry e : entries) starts.add(e.r() * 100 + e.c());
        Map<Integer, Integer> numberAt = new HashMap<>();
        int n = 1;
        for (int s : starts) numberAt.put(s, n++);
        for (Entry e : entries) numbers.put(e, numberAt.get(e.r() * 100 + e.c()));

        given = new boolean[rows][cols];
        if (diffIndex() == 0) for (Entry e : entries) given[e.r()][e.c()] = true;   // Easy: first letters are free
    }

    // ---------- reading the player's grid ----------
    private char[][] parse(Map<String, String> in) {
        char[][] g = new char[rows][cols];
        String[] lines = in.getOrDefault("grid", "").split("\\|", -1);
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            char ch = (r < lines.length && c < lines[r].length()) ? Character.toUpperCase(lines[r].charAt(c)) : '.';
            g[r][c] = Character.isLetter(ch) ? ch : '.';
        }
        return g;
    }

    private boolean solved(Entry e, char[][] g) {
        for (int i = 0; i < e.word().length(); i++) {
            int r = e.across() ? e.r() : e.r() + i, c = e.across() ? e.c() + i : e.c();
            if (g[r][c] != e.word().charAt(i)) return false;
        }
        return true;
    }

    private String id(Entry e) { return (e.across() ? "A" : "D") + numbers.get(e); }
    private String label(Entry e) { return numbers.get(e) + (e.across() ? " Across" : " Down"); }

    @Override public String getKind() { return "crossword"; }
    @Override public String getInstruction() { return "Type the answers into the grid. Correct words lock in automatically."; }
    @Override public String getCorrectAnswerText() { return "all " + entries.size() + " words"; }
    @Override public String getExplanation() { return "Every Across and Down word is correct."; }

    @Override public Map<String, Object> buildPuzzle() {
        List<String> layout = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            StringBuilder b = new StringBuilder();
            for (int c = 0; c < cols; c++) b.append(solution[r][c] == 0 ? '#' : given[r][c] ? solution[r][c] : '.');
            layout.add(b.toString());
        }
        List<Map<String, Object>> across = new ArrayList<>(), down = new ArrayList<>();
        List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt(e -> numbers.get(e)));
        for (Entry e : sorted) {
            Map<String, Object> m = Json.map("n", numbers.get(e), "clue", e.clue() + " (" + e.word().length() + ")", "len", e.word().length(), "r", e.r(), "c", e.c());
            (e.across() ? across : down).add(m);
        }
        return Json.map("prompt", "Complete the crossword", "rows", rows, "cols", cols, "layout", layout, "across", across, "down", down);
    }

    @Override public Outcome check(Map<String, String> in) {
        char[][] g = parse(in);
        int right = 0;
        for (Entry e : entries) if (solved(e, g)) right++;
        boolean ok = right == entries.size();
        return new Outcome(ok, ok ? "Crossword complete!" : right + " of " + entries.size() + " words are correct.", right, entries.size());
    }

    /** Called while typing: tells the browser which complete words are already right. */
    @Override public Map<String, Object> progress(Map<String, String> in) {
        char[][] g = parse(in);
        List<String> done = new ArrayList<>();
        for (Entry e : entries) if (solved(e, g)) done.add(id(e));
        return Json.map("solved", done, "allSolved", done.size() == entries.size());
    }

    private List<Entry> unsolved(char[][] g) {
        List<Entry> list = new ArrayList<>();
        for (Entry e : entries) if (!solved(e, g)) list.add(e);
        if (list.isEmpty()) throw new IllegalArgumentException("Every word is already solved.");
        return list;
    }

    private List<int[]> wrongCells(Entry e, char[][] g) {
        List<int[]> cells = new ArrayList<>();
        for (int i = 0; i < e.word().length(); i++) {
            int r = e.across() ? e.r() : e.r() + i, c = e.across() ? e.c() + i : e.c();
            if (g[r][c] != e.word().charAt(i)) cells.add(new int[]{r, c});
        }
        return cells;
    }

    private Map<String, Object> cell(int[] rc) { return Json.map("r", rc[0], "c", rc[1], "ch", String.valueOf(solution[rc[0]][rc[1]])); }

    @Override protected Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        char[][] g = parse(in);
        List<Entry> open = unsolved(g);
        Random rng = powerUpRandom();
        switch (item) {
            case "Hint Bulb": {
                Entry e = open.get(0);
                return Json.map("effect", "hint", "text", "Clue " + label(e) + " starts with \"" + e.word().charAt(0) + "\" and has " + e.word().length() + " letters.");
            }
            case "Magic Hand": {
                Entry e = open.get(rng.nextInt(open.size()));
                List<int[]> cells = wrongCells(e, g);
                return Json.map("effect", "reveal", "cells", List.of(cell(cells.get(rng.nextInt(cells.size())))), "text", "Magic Hand revealed one letter.");
            }
            case "Power Bomb": {
                Entry e = open.get(rng.nextInt(open.size()));
                List<Map<String, Object>> cells = new ArrayList<>();
                for (int[] rc : wrongCells(e, g)) cells.add(cell(rc));
                return Json.map("effect", "reveal", "cells", cells, "text", "Power Bomb filled in " + label(e) + ".");
            }
            default:
                throw new IllegalArgumentException("Unknown power-up.");
        }
    }
}
