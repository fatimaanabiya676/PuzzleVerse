import java.io.*;
import java.nio.file.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.*;
import java.util.Base64;
public class UserManager {
    private final Map<String,User> users=new HashMap<>();
    private final Map<String,String> sessions=new HashMap<>();
    private final Path file=Path.of("data","users.db");
    public UserManager(){load();}
    // PBKDF2 uses a unique random salt and deliberately expensive derivation.
    private String hash(String password) throws Exception {
        byte[] salt = new byte[16];
        SecureRandom.getInstanceStrong().nextBytes(salt);
        int iterations = 120_000;
        byte[] derived = derive(password, salt, iterations);
        return "PBKDF2$" + iterations + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(derived);
    }
    private byte[] derive(String password, byte[] salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    private boolean verify(String password, String stored) throws Exception {
        // Accept legacy SHA-256 records so existing demo accounts remain usable.
        if (!stored.startsWith("PBKDF2$")) {
            byte[] old = MessageDigest.getInstance("SHA-256").digest(password.getBytes("UTF-8"));
            return MessageDigest.isEqual(old, Base64.getDecoder().decode(stored));
        }
        String[] parts = stored.split("\\$");
        int rounds = Integer.parseInt(parts[1]);
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);
        return MessageDigest.isEqual(derive(password, salt, rounds), expected);
    }
    public static final int WELCOME_COINS = 5;
    /** Creates an account. Every rule is checked here in Java (AccountValidator), not in the browser. */
    public synchronized String register(String name,String pass,String confirm,String display,String avatarId,String favorite)throws Exception{
        String error=AccountValidator.checkUsername(name);
        if(error!=null)throw new IllegalArgumentException(error);
        name=AccountValidator.cleanUsername(name);
        error=AccountValidator.checkPassword(pass,name);
        if(error!=null)throw new IllegalArgumentException(error);
        if(!pass.equals(confirm))throw new IllegalArgumentException("Passwords do not match.");
        error=AccountValidator.checkDisplayName(display);
        if(error!=null)throw new IllegalArgumentException(error);
        if(users.containsKey(name))throw new IllegalArgumentException("Username already exists.");
        Avatar avatar=(avatarId==null||avatarId.isBlank())?Avatar.FOX:Avatar.fromId(avatarId);
        User u=new User(name,hash(pass));
        u.setProfile(AccountValidator.cleanDisplayName(display,name),avatar,AccountValidator.cleanFavorite(favorite));
        u.addCoins(WELCOME_COINS);
        users.put(name,u);save();return login(name,pass);
    }
    public synchronized boolean isUsernameFree(String name){return !users.containsKey(AccountValidator.cleanUsername(name));}
    public synchronized String login(String name,String pass)throws Exception{
        User u=users.get(name.trim().toLowerCase());
        if(u==null||!verify(pass,u.getPasswordHash()))throw new IllegalArgumentException("Incorrect username or password.");
        String token=UUID.randomUUID().toString();sessions.put(token,u.getUsername());return token;
    }
    public synchronized void logout(String token){sessions.remove(token);}
    public synchronized User get(String token){String n=sessions.get(token);return n==null?null:users.get(n);}
    public synchronized void save(){
        try{Files.createDirectories(file.getParent());try(BufferedWriter w=Files.newBufferedWriter(file)){
            for(User u:users.values()){
                w.write(enc(u.getUsername())+"|"+u.getPasswordHash()+"|"+u.getCoins()+"|"+enc(String.join(",",u.getCleared()))+"|"+enc(map(u.getInventory()))+"|"+enc(map(u.getScores()))+"|"+enc(u.getDisplayName())+"|"+u.getAvatar().name()+"|"+enc(u.getFavoriteGame()));w.newLine();
            }
        }}catch(Exception e){System.err.println("Could not save users: "+e.getMessage());}
    }
    private String map(Map<String,? extends Object> m){StringJoiner j=new StringJoiner(",");m.forEach((k,v)->j.add(k+":"+v));return j.toString();}
    private String enc(String s){return Base64.getEncoder().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private void load(){
        try{if(!Files.exists(file))return;for(String line:Files.readAllLines(file)){
            String[] p=line.split("\\|",-1);if(p.length<6)continue;
            User u=new User(dec(p[0]),p[1]);u.addCoins(Integer.parseInt(p[2]));
            String cl=dec(p[3]);if(!cl.isBlank())u.getCleared().addAll(Arrays.asList(cl.split(",")));
            readMap(dec(p[4]),u.getInventory());readMap(dec(p[5]),u.getScores());
            if(p.length>=9)u.setProfile(dec(p[6]),Avatar.fromId(p[7]),dec(p[8]));   // old accounts keep the default profile
            users.put(u.getUsername(),u);
        }}catch(Exception e){System.err.println("Could not load users: "+e.getMessage());}
    }
    private String dec(String s){return new String(Base64.getDecoder().decode(s),java.nio.charset.StandardCharsets.UTF_8);}
    private void readMap(String s,Map<String,Integer> m){if(s.isBlank())return;for(String x:s.split(",")){String[] a=x.split(":");if(a.length==2)try{m.put(a[0],Integer.parseInt(a[1]));}catch(Exception ignored){}}}
}
