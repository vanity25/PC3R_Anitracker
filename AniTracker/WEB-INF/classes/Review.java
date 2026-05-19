import java.time.LocalDateTime;

public class Review {

    public int id;
    public int userId;
    public String username;
    public int malId;
    public int rating;
    public String comment;
    public int likes;
    public boolean likedByMe;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;

    public Review() {}
}
