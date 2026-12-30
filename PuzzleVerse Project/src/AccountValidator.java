import java.util.*;

/**
 * All sign-up rules live in this one class (single responsibility).
 * The browser only SHOWS these results; Java makes the final decision, because browser code can be edited.
 */
public final class AccountValidator {
    public static final int MIN_USER = 3, MAX_USER = 15, MIN_PASS = 8, MAX_DISPLAY = 20;

    /** One line of the password checklist. */
    public record Rule(String text, boolean ok) { }

    private AccountValidator() { }

    public static String cleanUsername(String raw) { return raw == null ? "" : raw.trim().toLowerCase(); }

    /** Returns an error message, or null when the username is acceptable. */
    public static String checkUsername(String raw) {
        String name = cleanUsername(raw);
        if (name.length() < MIN_USER || name.length() > MAX_USER) return "Use " + MIN_USER + " to " + MAX_USER + " characters.";
        if (!name.matches("[a-z0-9_]+")) return "Only letters, numbers and underscore (_) are allowed.";
        return null;
    }

    public static List<Rule> passwordRules(String password, String username) {
        String p = password == null ? "" : password;
        List<Rule> rules = new ArrayList<>();
        rules.add(new Rule("At least " + MIN_PASS + " characters", p.length() >= MIN_PASS));
        rules.add(new Rule("Contains a letter", p.chars().anyMatch(Character::isLetter)));
        rules.add(new Rule("Contains a number", p.chars().anyMatch(Character::isDigit)));
        rules.add(new Rule("Different from your username", !p.isEmpty() && !p.equalsIgnoreCase(cleanUsername(username))));
        return rules;
    }

    /** Returns an error message, or null when every password rule is met. */
    public static String checkPassword(String password, String username) {
        for (Rule r : passwordRules(password, username)) if (!r.ok()) return "Password rule not met: " + r.text() + ".";
        return null;
    }

    /** 0 = too weak (rules not met), 1 = weak, 2 = medium, 3 = strong. */
    public static int strength(String password, String username) {
        if (checkPassword(password, username) != null) return 0;
        String p = password;
        int points = (p.length() >= 8 ? 1 : 0) + (p.length() >= 12 ? 1 : 0)
                + (p.chars().anyMatch(Character::isUpperCase) && p.chars().anyMatch(Character::isLowerCase) ? 1 : 0)
                + (p.chars().anyMatch(Character::isDigit) ? 1 : 0)
                + (p.chars().anyMatch(c -> !Character.isLetterOrDigit(c)) ? 1 : 0);
        return points >= 4 ? 3 : points == 3 ? 2 : 1;
    }

    public static String strengthLabel(int strength) {
        return switch (strength) { case 1 -> "Weak"; case 2 -> "Medium"; case 3 -> "Strong"; default -> "Too weak"; };
    }

    /** Display name is optional. Returns an error message, or null when it is fine (or empty). */
    public static String checkDisplayName(String raw) {
        String d = raw == null ? "" : raw.trim();
        if (d.isEmpty()) return null;
        if (d.length() > MAX_DISPLAY) return "Display name can have at most " + MAX_DISPLAY + " characters.";
        if (!d.matches("[\\p{L}0-9 _-]+")) return "Display name can use letters, numbers, spaces, _ and - only.";
        return null;
    }

    /** If the player left the display name empty, the username is used. */
    public static String cleanDisplayName(String raw, String username) {
        String d = raw == null ? "" : raw.trim();
        return d.isEmpty() ? username : d;
    }

    /** Favourite game is optional. Returns the official game name, or an empty text. */
    public static String cleanFavorite(String raw) {
        return raw == null || raw.isBlank() ? "" : GameFactory.canonical(raw);
    }
}
