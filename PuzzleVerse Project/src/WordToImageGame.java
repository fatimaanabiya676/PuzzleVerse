import java.util.*;

/** Word to Image: a word is shown, the player taps the matching picture among several. */
public final class WordToImageGame extends Game {
    private final PictureBank.Item target;
    private final ChoiceSet choices;

    public WordToImageGame(String difficulty, int level) {
        super("Word to Image", "All", difficulty, level);
        List<PictureBank.Item> all = new ArrayList<>(PictureBank.items());
        Collections.shuffle(all, new Random(difficulty.hashCode() * 131L + 3));   // each difficulty has its own order
        this.target = all.get((level - 1) % all.size());
        int count = new int[]{4, 6, 6, 8}[diffIndex()];
        List<PictureBank.Item> options = PictureBank.distractors(target, count - 1, diffIndex() > 0, random(1));
        options.add(target);
        Collections.shuffle(options, random(2));
        List<String> labels = new ArrayList<>();
        for (PictureBank.Item i : options) labels.add(i.emoji());
        this.choices = new ChoiceSet(labels, options.indexOf(target));
    }

    @Override public String getKind() { return "choice"; }
    @Override public String getInstruction() { return "Read the word, then tap the picture that matches it."; }
    @Override public boolean endsOnWrong() { return true; }
    @Override public String getCorrectAnswerText() { return target.word() + " " + target.emoji(); }
    @Override public String getExplanation() { return target.word() + " is shown by " + target.emoji() + " (group: " + target.group() + ")."; }

    @Override public Map<String, Object> buildPuzzle() {
        return Json.map("prompt", "Which picture matches this word?", "word", target.word().toUpperCase(),
                "optionStyle", "emoji", "options", choices.payload());
    }

    @Override public Outcome check(Map<String, String> in) {
        boolean ok = choices.isCorrect(in.getOrDefault("answer", ""));
        return new Outcome(ok, ok ? "Correct picture!" : "That picture does not match the word.", ok ? 1 : 0, 1);
    }

    @Override protected Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        return switch (item) {
            case "Hint Bulb" -> Json.map("effect", "hint", "text", "Think about the group \"" + target.group()
                    + "\". The word starts with \"" + target.word().charAt(0) + "\".");
            case "Magic Hand" -> Json.map("effect", "remove", "ids", choices.removeWrong(1, powerUpRandom()), "text", "Magic Hand removed one wrong picture.");
            case "Power Bomb" -> Json.map("effect", "remove", "ids", choices.removeWrong(3, powerUpRandom()), "text", "Power Bomb cleared wrong pictures.");
            default -> throw new IllegalArgumentException("Unknown power-up.");
        };
    }
}
