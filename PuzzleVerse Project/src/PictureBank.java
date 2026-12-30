import java.util.*;

/** Java-owned picture library. Each picture is an emoji, so the game works offline with no image files. */
public final class PictureBank {
    public record Item(String word, String emoji, String group) { }

    private static final List<Item> ITEMS = new ArrayList<>();

    private static void add(String group, String... pairs) {
        for (String p : pairs) {
            String[] x = p.split(":");
            ITEMS.add(new Item(x[0], x[1], group));
        }
    }

    static {
        add("Animals", "Dog:🐶", "Cat:🐱", "Mouse:🐭", "Rabbit:🐰", "Fox:🦊", "Bear:🐻", "Panda:🐼", "Koala:🐨", "Tiger:🐯",
                "Lion:🦁", "Cow:🐮", "Pig:🐷", "Frog:🐸", "Monkey:🐵", "Chicken:🐔", "Penguin:🐧", "Duck:🦆", "Owl:🦉",
                "Turtle:🐢", "Snake:🐍", "Octopus:🐙", "Dolphin:🐬", "Whale:🐳", "Butterfly:🦋", "Bee:🐝", "Elephant:🐘",
                "Giraffe:🦒", "Horse:🐴");
        add("Food", "Apple:🍎", "Banana:🍌", "Grapes:🍇", "Watermelon:🍉", "Orange:🍊", "Strawberry:🍓", "Pineapple:🍍",
                "Cherries:🍒", "Carrot:🥕", "Corn:🌽", "Tomato:🍅", "Broccoli:🥦", "Pizza:🍕", "Burger:🍔", "Fries:🍟",
                "Donut:🍩", "Cookie:🍪", "Cake:🎂", "Chocolate:🍫");
        add("Transport", "Car:🚗", "Bus:🚌", "Bicycle:🚲", "Airplane:✈️", "Rocket:🚀", "Ship:🚢", "Train:🚂", "Helicopter:🚁");
        add("Nature", "Sun:🌞", "Moon:🌙", "Star:⭐", "Cloud:☁️", "Rainbow:🌈", "Fire:🔥", "Tree:🌳", "Rose:🌹", "Cactus:🌵", "Snowman:⛄");
        add("Objects", "Books:📚", "Football:⚽", "Guitar:🎸", "Key:🔑", "Bell:🔔", "Lightbulb:💡", "Watch:⌚", "Camera:📷",
                "Umbrella:☂️", "Crown:👑", "Balloon:🎈", "House:🏠", "Clock:⏰", "Lock:🔒", "Gift:🎁");
    }

    private PictureBank() { }

    public static List<Item> items() { return Collections.unmodifiableList(ITEMS); }

    /** Picks wrong choices. On harder levels the wrong choices come from the same group, so they look similar. */
    public static List<Item> distractors(Item target, int count, boolean similarFirst, Random rng) {
        List<Item> same = new ArrayList<>(), other = new ArrayList<>();
        for (Item i : ITEMS) {
            if (i.word().equals(target.word())) continue;
            if (i.group().equals(target.group())) same.add(i); else other.add(i);
        }
        Collections.shuffle(same, rng);
        Collections.shuffle(other, rng);
        List<Item> pool = new ArrayList<>();
        if (similarFirst) { pool.addAll(same); pool.addAll(other); }
        else { pool.addAll(other); pool.addAll(same); }
        return new ArrayList<>(pool.subList(0, count));
    }
}
