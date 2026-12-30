import java.util.*;
public class User {
    private final String username;
    private final String passwordHash;
    private int coins;
    private String displayName;
    private Avatar avatar = Avatar.FOX;
    private String favoriteGame = "";
    private final Set<String> cleared = new HashSet<>();
    private final Map<String,Integer> scores = new HashMap<>();
    private final Map<String,Integer> inventory = new HashMap<>();
    public User(String username, String passwordHash) {
        this.username=username; this.passwordHash=passwordHash; this.coins=0; this.displayName=username;
    }
    public String getUsername(){return username;}
    public String getPasswordHash(){return passwordHash;}
    public int getCoins(){return coins;}
    public String getDisplayName(){return displayName;}
    public Avatar getAvatar(){return avatar;}
    public String getFavoriteGame(){return favoriteGame;}
    public void setProfile(String displayName, Avatar avatar, String favoriteGame){this.displayName=displayName;this.avatar=avatar;this.favoriteGame=favoriteGame;}
    public Set<String> getCleared(){return cleared;}
    public Map<String,Integer> getScores(){return scores;}
    public Map<String,Integer> getInventory(){return inventory;}
    public int getTotalScore(){int t=0;for(int v:scores.values())t+=v;return t;}
    public void addCoins(int n){coins+=n;}
    public boolean spendCoins(int n){if(coins<n)return false; coins-=n;return true;}
    public void addItem(String item){inventory.put(item,inventory.getOrDefault(item,0)+1);}
    public boolean useItem(String item){int n=inventory.getOrDefault(item,0);if(n<1)return false;inventory.put(item,n-1);return true;}
}
