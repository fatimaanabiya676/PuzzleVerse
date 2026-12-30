import java.util.*;

/** Encapsulates level progression rules so the HTTP layer does not decide game rules. */
public final class ProgressService {
    private static final int FIRST_LEVEL = 1;
    private static final int LAST_LEVEL = 50;

    public int getNextUnlocked(User user, String gameKey) {
        int next = FIRST_LEVEL;
        while (next <= LAST_LEVEL && user.getCleared().contains(gameKey + "|" + next)) next++;
        return Math.min(next, LAST_LEVEL);
    }

    public boolean canStart(User user, String gameKey, int level) {
        if (level < FIRST_LEVEL || level > LAST_LEVEL) return false;
        return level == FIRST_LEVEL || user.getCleared().contains(gameKey + "|" + (level - 1));
    }

    public boolean markClearedOnce(User user, String gameKey, int level) {
        if (!canStart(user, gameKey, level)) throw new IllegalArgumentException("Clear the previous level first.");
        return user.getCleared().add(gameKey + "|" + level);
    }

    public List<Integer> getClearedLevels(User user, String gameKey) {
        List<Integer> result = new ArrayList<>();
        for (int level = FIRST_LEVEL; level <= LAST_LEVEL; level++) {
            if (user.getCleared().contains(gameKey + "|" + level)) result.add(level);
        }
        return Collections.unmodifiableList(result);
    }

    /** How many levels of one game (all categories and difficulties) the user has cleared. */
    public int countCleared(User user, String gameName) {
        int n = 0;
        for (String k : user.getCleared()) if (k.startsWith(gameName + "|")) n++;
        return n;
    }

    public int getTotalLevels() { return LAST_LEVEL; }
}
