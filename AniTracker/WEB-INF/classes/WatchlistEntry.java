import java.time.LocalDateTime;

public class WatchlistEntry {

    public static final String PLAN_TO_WATCH = "PLAN_TO_WATCH";
    public static final String WATCHING      = "WATCHING";
    public static final String COMPLETED     = "COMPLETED";
    public static final String DROPPED       = "DROPPED";

    public int id;
    public int userId;
    public int malId;
    public String status;
    public LocalDateTime addedAt;
    public LocalDateTime updatedAt;

    public String animeTitle;
    public String animeImageUrl;

    public WatchlistEntry() {}
}
