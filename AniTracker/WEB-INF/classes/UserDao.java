import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// stockage en mémoire des comptes
public class UserDao {

    // ConcurrentHashMap parce qu'on a plusieurs threads (pour servlets)
    //les user data stocke ici, pas dans un database
    private final ConcurrentHashMap<Integer, User> byId = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);

    public Optional<User> findByEmail(String email) {
        if (email == null) return Optional.empty();
        for (User u : byId.values()) {
            // emails non sensibles à la casse
            if (email.equalsIgnoreCase(u.email)) return Optional.of(u);
        }
        return Optional.empty();
    }

    public Optional<User> findById(int id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Optional<User> findByUsername(String username) {
        if (username == null) return Optional.empty();
        for (User u : byId.values()) {
            if (username.equals(u.username)) return Optional.of(u);
        }
        return Optional.empty();
    }

    public int insert(String username, String email, String password) {
        int id = nextId.getAndIncrement();
        User u = new User(id, username, email, password, LocalDateTime.now());
        byId.put(id, u);
        return id;
    }

    public void updateProfile(int id, String username, String email) {
        User u = byId.get(id);
        if (u != null) {
            u.username = username;
            u.email = email;
        }
    }
}
