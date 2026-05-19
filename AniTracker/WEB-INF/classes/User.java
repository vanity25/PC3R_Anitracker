import java.time.LocalDateTime;

public class User {

    public int id;
    public String username;
    public String email;
    public String password;
    public LocalDateTime createdAt;

    public User() {}

    public User(int id, String username, String email,
                String password, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
    }
}
