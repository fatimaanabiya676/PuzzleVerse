import java.util.*;

/**
 * ABSTRACTION  - every game exposes the same contract and hides its own rules.
 * INHERITANCE  - QuizGame, WordToImageGame, ImageToWordGame, JigsawGame and CrosswordGame extend this class.
 * POLYMORPHISM - GameServer only talks to a Game reference; each subclass overrides the methods below
 *                (buildPuzzle, check, specialPowerUp ...), so the same call behaves differently per game.
 */
public abstract class Game {
    /** Result of checking an answer. */
    public record Outcome(boolean won, String feedback, int correctParts, int totalParts) { }

    private final String name;
    private final String category;
    private final String difficulty;
    private final int level;
    private final long seed;
    private int attemptsLeft = 1;
    private int mistakes = 0;
    private int powerUpsUsed = 0;
    private int bonusSeconds = 0;

    protected Game(String name, String category, String difficulty, int level) {
        this.name = name;
        this.category = category;
        this.difficulty = difficulty;
        this.level = level;
        // Same game + difficulty + level always gives the same puzzle (stable levels).
        this.seed = (name + "|" + category + "|" + difficulty).hashCode() * 1000003L + level * 7919L;
    }

    public final String getName() { return name; }
    public final String getCategory() { return category; }
    public final String getDifficulty() { return difficulty; }
    public final int getLevel() { return level; }
    public final int getAttemptsLeft() { return attemptsLeft; }
    public final int getMistakes() { return mistakes; }
    public final int getPowerUpsUsed() { return powerUpsUsed; }
    public final int getBonusSeconds() { return bonusSeconds; }

    protected final Random random(int salt) { return new Random(seed * 31 + salt); }
    protected final Random powerUpRandom() { return random(100 + powerUpsUsed); }

    /** 0 = Easy, 1 = Medium, 2 = Hard, 3 = Super Hard. */
    protected final int diffIndex() {
        return switch (difficulty) {
            case "Easy" -> 0;
            case "Medium" -> 1;
            case "Hard" -> 2;
            default -> 3;
        };
    }

    protected static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    // ----- contract every game must fulfil (abstraction) -----
    /** Tells the browser which screen to draw: choice, type, jigsaw or crossword. */
    public abstract String getKind();
    public abstract String getInstruction();
    /** Public puzzle data. Must never contain the answer. */
    public abstract Map<String, Object> buildPuzzle();
    public abstract Outcome check(Map<String, String> in);
    public abstract String getCorrectAnswerText();
    protected abstract Map<String, Object> specialPowerUp(String item, Map<String, String> in);

    // ----- optional behaviour with sensible defaults -----
    public String getExplanation() { return ""; }
    /** True for single-answer games: a wrong answer costs an attempt. */
    public boolean endsOnWrong() { return false; }
    /** Live check used by Crossword (which words are already right). */
    public Map<String, Object> progress(Map<String, String> in) { return new LinkedHashMap<>(); }
    /** Live move for games that need Java to answer every click (Memory Matrix). Other games do not use it. */
    public Map<String, Object> act(Map<String, String> in) { throw new IllegalArgumentException("This game has no live moves."); }
    /** Points removed from the score. Each game may override this with its own rule. */
    public int scorePenalty() { return mistakes * 20 + powerUpsUsed * 10; }

    /** Returns true if the player may try again after a wrong answer. */
    public final boolean registerMistake() {
        mistakes++;
        if (!endsOnWrong()) return true;
        attemptsLeft--;
        return attemptsLeft > 0;
    }

    /** Power-ups: Extra Life is shared, the other three behave differently in every game. */
    public final Map<String, Object> usePowerUp(String item, Map<String, String> in) {
        Map<String, Object> result;
        if ("Extra Life".equals(item)) {
            if (endsOnWrong()) {
                attemptsLeft++;
                result = Json.map("effect", "life", "attempts", attemptsLeft, "text", "Extra Life: you now have " + attemptsLeft + " attempts.");
            } else {
                bonusSeconds += 15;
                result = Json.map("effect", "time", "seconds", 15, "text", "Extra Life: +15 seconds added to the timer.");
            }
        } else {
            result = specialPowerUp(item, in);
        }
        powerUpsUsed++;
        return result;
    }
}
