/** Central Java policy for timers, coin rewards, scores and difficulty validation. */
public final class RewardPolicy {
    public String checkDifficulty(String difficulty) {
        timeLimitSeconds(difficulty);   // throws if unknown
        return difficulty;
    }

    public int timeLimitSeconds(String difficulty) {
        return switch (difficulty) {
            case "Easy" -> 30;
            case "Medium" -> 45;
            case "Hard" -> 60;
            case "Super Hard" -> 90;
            default -> throw new IllegalArgumentException("Unknown difficulty.");
        };
    }

    public int coinsFor(String difficulty) {
        return switch (difficulty) {
            case "Easy" -> 2;
            case "Medium" -> 3;
            case "Hard" -> 5;
            case "Super Hard" -> 8; // Provisional default - change here if your teacher wants another value.
            default -> throw new IllegalArgumentException("Unknown difficulty.");
        };
    }

    /** Milliseconds left on the server's own clock (can be negative). Extra Life may add bonus seconds. */
    public long millisLeft(long startedAt, String difficulty, int bonusSeconds) {
        return (timeLimitSeconds(difficulty) + bonusSeconds) * 1000L - (System.currentTimeMillis() - startedAt);
    }

    /** Score = base points + time bonus - penalty (each game decides its own penalty). */
    public int score(String difficulty, long secondsLeft, int penalty) {
        int base = switch (difficulty) { case "Easy" -> 100; case "Medium" -> 150; case "Hard" -> 200; default -> 300; };
        int perSecond = switch (difficulty) { case "Easy" -> 2; case "Medium" -> 3; case "Hard" -> 4; default -> 5; };
        return Math.max(10, base + (int) secondsLeft * perSecond - penalty);
    }
}
