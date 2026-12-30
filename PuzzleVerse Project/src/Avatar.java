import java.util.*;

/** The avatars a player can choose at sign-up. An enum means nobody can send an avatar that does not exist. */
public enum Avatar {
    FOX("🦊"), OWL("🦉"), ROBOT("🤖"), PANDA("🐼"), CAT("🐱"), LION("🦁"), RABBIT("🐰"), DOLPHIN("🐬");

    private final String emoji;

    Avatar(String emoji) { this.emoji = emoji; }

    public String getEmoji() { return emoji; }

    /** Turns text such as "owl" into Avatar.OWL, or throws if it is not a real avatar. */
    public static Avatar fromId(String id) {
        try { return valueOf(id.trim().toUpperCase()); }
        catch (Exception e) { throw new IllegalArgumentException("Please choose one of the avatars."); }
    }

    /** List sent to the browser so the avatar picker is drawn from Java's data. */
    public static List<Map<String, Object>> payload() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Avatar a : values()) list.add(Json.map("id", a.name(), "emoji", a.emoji));
        return list;
    }
}
