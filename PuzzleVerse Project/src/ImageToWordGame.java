import java.util.*;

/**
 * Image to Word: a big picture is shown and the player names it.
 * Easy/Medium = pick the word from a list. Hard/Super Hard = type the word yourself.
 */
public final class ImageToWordGame extends Game {
    private final PictureBank.Item target;
    private final boolean typing;
    private final ChoiceSet choices;
    private final Set<Integer> revealed = new TreeSet<>();

    public ImageToWordGame(String difficulty, int level) {
        super("Image to Word", "All", difficulty, level);
        List<PictureBank.Item> all = new ArrayList<>(PictureBank.items());
        Collections.shuffle(all, new Random(difficulty.hashCode() * 131L + 5));
        this.target = all.get((level - 1) % all.size());
        this.typing = diffIndex() >= 2;
        if (typing) {
            this.choices = null;
        } else {
            int count = diffIndex() == 0 ? 4 : 6;
            List<PictureBank.Item> options = PictureBank.distractors(target, count - 1, diffIndex() > 0, random(1));
            options.add(target);
            Collections.shuffle(options, random(2));
            List<String> labels = new ArrayList<>();
            for (PictureBank.Item i : options) labels.add(i.word());
            this.choices = new ChoiceSet(labels, options.indexOf(target));
        }
    }

    @Override public String getKind() { return typing ? "type" : "choice"; }
    @Override public String getInstruction() { return typing ? "Look at the picture and type its name." : "Look at the picture and choose its name."; }
    @Override public boolean endsOnWrong() { return true; }
    @Override public String getCorrectAnswerText() { return target.word(); }
    @Override public String getExplanation() { return target.emoji() + " is called " + target.word() + "."; }

    private String pattern() {
        StringJoiner j = new StringJoiner(" ");
        for (int i = 0; i < target.word().length(); i++) j.add(revealed.contains(i) ? String.valueOf(target.word().charAt(i)).toUpperCase() : "_");
        return j.toString();
    }

    @Override public Map<String, Object> buildPuzzle() {
        Map<String, Object> m = Json.map("prompt", "What is this picture?", "picture", target.emoji());
        if (typing) m.put("pattern", pattern());
        else { m.put("optionStyle", "text"); m.put("options", choices.payload()); }
        return m;
    }

    @Override public Outcome check(Map<String, String> in) {
        boolean ok;
        if (typing) {
            String typed = normalize(in.getOrDefault("answer", ""));
            if (typed.isEmpty()) throw new IllegalArgumentException("Type your answer first.");
            ok = typed.equals(normalize(target.word()));
        } else ok = choices.isCorrect(in.getOrDefault("answer", ""));
        return new Outcome(ok, ok ? "Correct word!" : "That is not the right word.", ok ? 1 : 0, 1);
    }

    private void revealLetters(int count) {
        List<Integer> hidden = new ArrayList<>();
        for (int i = 0; i < target.word().length(); i++) if (!revealed.contains(i)) hidden.add(i);
        // keep at least one letter hidden so the player still has to think
        int allowed = Math.min(count, hidden.size() - 1);
        if (allowed < 1) throw new IllegalArgumentException("Almost every letter is already shown.");
        Collections.shuffle(hidden, powerUpRandom());
        revealed.addAll(hidden.subList(0, allowed));
    }

    @Override protected Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        String word = target.word();
        switch (item) {
            case "Hint Bulb":
                return Json.map("effect", "hint", "text", "The word starts with \"" + word.charAt(0) + "\" and has " + word.length() + " letters.");
            case "Magic Hand":
                if (typing) { revealLetters(1); return Json.map("effect", "pattern", "pattern", pattern(), "text", "Magic Hand revealed a letter."); }
                return Json.map("effect", "remove", "ids", choices.removeWrong(1, powerUpRandom()), "text", "Magic Hand removed one wrong word.");
            case "Power Bomb":
                if (typing) { revealLetters(Math.max(2, word.length() / 2)); return Json.map("effect", "pattern", "pattern", pattern(), "text", "Power Bomb revealed several letters."); }
                return Json.map("effect", "remove", "ids", choices.removeWrong(3, powerUpRandom()), "text", "Power Bomb cleared wrong words.");
            default:
                throw new IllegalArgumentException("Unknown power-up.");
        }
    }
}
