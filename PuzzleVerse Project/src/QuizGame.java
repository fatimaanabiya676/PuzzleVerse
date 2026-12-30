import java.util.*;

/** Quiz: a text question with shuffled multiple-choice answers (4 categories). */
public final class QuizGame extends Game {
    private final Question question;
    private final ChoiceSet choices;

    public QuizGame(String category, String difficulty, int level, QuestionBank bank) {
        super("Quiz", category, difficulty, level);
        this.question = bank.get(category, difficulty, level);
        List<String> options = new ArrayList<>(new LinkedHashSet<>(Arrays.asList(question.getOptions().split("\\|"))));
        Collections.shuffle(options, random(1));
        this.choices = new ChoiceSet(options, options.indexOf(question.getAnswer()));
    }

    @Override public String getKind() { return "choice"; }
    @Override public String getInstruction() { return "Choose the best answer before the timer ends."; }
    @Override public boolean endsOnWrong() { return true; }
    @Override public String getExplanation() { return question.getExplanation(); }
    @Override public String getCorrectAnswerText() { return question.getAnswer(); }

    @Override public Map<String, Object> buildPuzzle() {
        return Json.map("prompt", question.getPrompt(), "optionStyle", "text", "options", choices.payload());
    }

    @Override public Outcome check(Map<String, String> in) {
        boolean ok = choices.isCorrect(in.getOrDefault("answer", ""));
        return new Outcome(ok, ok ? "Correct!" : "That is not the right answer.", ok ? 1 : 0, 1);
    }

    @Override protected Map<String, Object> specialPowerUp(String item, Map<String, String> in) {
        String answer = question.getAnswer();
        return switch (item) {
            case "Hint Bulb" -> Json.map("effect", "hint", "text", "The correct answer has " + answer.length()
                    + " characters and starts with \"" + answer.charAt(0) + "\".");
            case "Magic Hand" -> Json.map("effect", "remove", "ids", choices.removeWrong(1, powerUpRandom()), "text", "Magic Hand removed one wrong answer.");
            case "Power Bomb" -> Json.map("effect", "remove", "ids", choices.removeWrong(2, powerUpRandom()), "text", "Power Bomb cleared two wrong answers.");
            default -> throw new IllegalArgumentException("Unknown power-up.");
        };
    }
}
