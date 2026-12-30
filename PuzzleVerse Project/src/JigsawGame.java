import java.util.*;

/**
 * Jigsaw: Java draws a picture, cuts it into rows x cols pieces, shuffles them and later checks
 * where the player dropped every piece. More pieces on harder difficulties.
 * Piece id N belongs in slot N.
 */
public final class JigsawGame extends Game {
    private final int rows, cols;
    private final String picture;
    private final List<Integer> tray = new ArrayList<>();

    public JigsawGame(String difficulty, int level) {
        super("Jigsaw Puzzle", "All", difficulty, level);
        int d = diffIndex();
        this.rows = new int[]{3, 3, 4, 5}[d];
        this.cols = new int[]{3, 4, 5, 6}[d];
        this.picture = PictureFactory.scene(random(7).nextLong());
        for (int i = 0; i < rows * cols; i++) tray.add(i);
        Random rng = random(8);
        do { Collections.shuffle(tray, rng); } while (isSolvedOrder());
    }

    private boolean isSolvedOrder() {
        for (int i = 0; i < tray.size(); i++) if (tray.get(i) != i) return false;
        return true;
    }

    @Override public String getKind() { return "jigsaw"; }
    @Override public String getInstruction() { return "Drag every piece onto the board (or tap a piece, then tap a slot) to rebuild the picture."; }
    @Override public String getCorrectAnswerText() { return "the completed picture"; }
    @Override public String getExplanation() { return "All " + rows * cols + " pieces are in the right place."; }

    @Override public Map<String, Object> buildPuzzle() {
        return Json.map("prompt", "Rebuild the picture", "rows", rows, "cols", cols, "svg", picture, "order", tray);
    }

    /** placement = "p0,p1,p2..." where position i holds the piece placed in slot i, or -1 if the slot is empty. */
    private int[] parse(Map<String, String> in) {
        int n = rows * cols;
        int[] slots = new int[n];
        Arrays.fill(slots, -1);
        String raw = in.getOrDefault("placement", "");
        if (raw.isBlank()) return slots;
        String[] parts = raw.split(",", -1);
        for (int i = 0; i < n && i < parts.length; i++) {
            try { slots[i] = Integer.parseInt(parts[i].trim()); } catch (NumberFormatException e) { slots[i] = -1; }
        }
        return slots;
    }

    @Override public Outcome check(Map<String, String> in) {
        int[] slots = parse(in);
        int right = 0;
        for (int i = 0; i < slots.length; i++) if (slots[i] == i) right++;
        boolean ok = right == slots.length;
        return new Outcome(ok, ok ? "Puzzle complete!" : right + " of " + slots.length + " pieces are in the right place. Keep adjusting!", right, slots.length);
    }

    @Override protected Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        if ("Hint Bulb".equals(item)) {
            return Json.map("effect", "preview", "ms", 3000, "text", "Hint Bulb shows the finished picture for 3 seconds.");
        }
        int[] slots = parse(in);
        List<Integer> wrong = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) if (slots[i] != i) wrong.add(i);
        if (wrong.isEmpty()) throw new IllegalArgumentException("Every piece is already in the right place.");
        Collections.shuffle(wrong, powerUpRandom());
        int count = "Magic Hand".equals(item) ? 1 : 3;
        if (!"Magic Hand".equals(item) && !"Power Bomb".equals(item)) throw new IllegalArgumentException("Unknown power-up.");
        List<Map<String, Object>> moves = new ArrayList<>();
        for (int s : wrong.subList(0, Math.min(count, wrong.size()))) moves.add(Json.map("piece", s, "slot", s));
        String text = "Magic Hand".equals(item) ? "Magic Hand placed one piece for you." : "Power Bomb placed " + moves.size() + " pieces for you.";
        return Json.map("effect", "place", "moves", moves, "text", text);
    }
}
