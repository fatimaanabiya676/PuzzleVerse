import java.util.List;

/** Factory: maps a game name sent by the browser to the right subclass (polymorphism in action). */
public final class GameFactory {
    public static final List<String> QUIZ_CATEGORIES = List.of("English", "Mathematics", "IQ & Logic", "General Knowledge");

    private GameFactory() { }

    /** Accepts ids like "jigsaw" or names like "Jigsaw Puzzle" and returns one official name. */
    public static String canonical(String type) {
        if (type == null) throw new IllegalArgumentException("Choose a game type.");
        return switch (type.toLowerCase().replaceAll("[^a-z]", "")) {
            case "quiz" -> "Quiz";
            case "wordtoimage" -> "Word to Image";
            case "imagetoword" -> "Image to Word";
            case "jigsaw", "jigsawpuzzle" -> "Jigsaw Puzzle";
            case "crossword" -> "Crossword";
            case "memory", "memorymatrix" -> "Memory Matrix";
            default -> throw new IllegalArgumentException("Unknown game type: " + type);
        };
    }

    /** Only Quiz has categories; every other game uses "All". */
    public static String categoryFor(String canonicalType, String category) {
        if (!canonicalType.equals("Quiz")) return "All";
        if (!QUIZ_CATEGORIES.contains(category)) throw new IllegalArgumentException("Choose a quiz category.");
        return category;
    }

    public static Game create(String type, String category, String difficulty, int level, QuestionBank bank) {
        return switch (canonical(type)) {
            case "Quiz" -> new QuizGame(category, difficulty, level, bank);
            case "Word to Image" -> new WordToImageGame(difficulty, level);
            case "Image to Word" -> new ImageToWordGame(difficulty, level);
            case "Jigsaw Puzzle" -> new JigsawGame(difficulty, level);
            case "Memory Matrix" -> new MemoryGame(difficulty, level);
            default -> new CrosswordGame(difficulty, level);
        };
    }
}
