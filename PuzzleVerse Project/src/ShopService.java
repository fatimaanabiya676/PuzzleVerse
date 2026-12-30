import java.util.*;

/** Business rules for the in-game shop. All coin changes happen on the Java server. */
public final class ShopService {
    private final Map<String, Integer> prices;
    public ShopService() {
        Map<String, Integer> catalog = new LinkedHashMap<>();
        catalog.put("Hint Bulb", 10);
        catalog.put("Extra Life", 15);
        catalog.put("Magic Hand", 20);
        catalog.put("Power Bomb", 25);
        prices = Collections.unmodifiableMap(catalog);
    }
    public Map<String, Integer> getCatalog() { return prices; }
    public int getPrice(String item) {
        Integer price = prices.get(item);
        if (price == null) throw new IllegalArgumentException("Unknown shop item.");
        return price;
    }
    public void purchase(User user, String item) {
        int price = getPrice(item);
        if (!user.spendCoins(price)) throw new IllegalArgumentException("Not enough coins.");
        user.addItem(item);
    }
    public boolean consume(User user, String item) { return user.useItem(item); }
}
