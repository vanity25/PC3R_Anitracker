import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class ReviewDao {

    private final ConcurrentHashMap<Integer, Review> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, Set<Integer>> likesByReview = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final UserDao userDao;

    public ReviewDao(UserDao userDao) {
        this.userDao = userDao;
    }

    public List<Review> findByAnime(int malId, int viewerId, int page, int size) {
        List<Review> all = new ArrayList<>();

        for (Review r : byId.values()) {
               if (r.malId == malId) all.add(snapshot(r, viewerId));
        }
        all.sort(Comparator.comparing((Review r) -> r.createdAt).reversed());
        int from = Math.min((page - 1) *size, all.size());
        int to = Math.min(from + size, all.size());
        return all.subList(from, to);
    }

    public Optional<Review> findById(int reviewId, int viewerId) {
        Review r = byId.get(reviewId);
        return r == null ? Optional.empty() : Optional.of(snapshot(r, viewerId));
    }

    public int insert(int userId, int malId, int rating, String comment) {
        int id = nextId.getAndIncrement();
        Review r = new Review();
        r.id = id;
        r.userId = userId;
        r.malId = malId;
        r.rating = rating;
        r.comment = comment;
        r.createdAt = LocalDateTime.now();
        r.updatedAt = LocalDateTime.now();
        byId.put(id, r);
        return id;
    }

    public boolean update(int reviewId, int userId, int rating, String comment) {
        Review r = byId.get(reviewId);
        if (r == null || r.userId != userId) return false;
        r.rating = rating;
        r.comment = comment;
        r.updatedAt = LocalDateTime.now();
        return true;
    }

    public boolean delete(int reviewId, int userId) {
        Review r = byId.get(reviewId);
        if (r == null || r.userId != userId) return false;
        byId.remove(reviewId);
        likesByReview.remove(reviewId);
        return true;
    }

    public boolean like(int reviewId, int userId) {
        if (!byId.containsKey(reviewId)) return false;
        Set<Integer> set = likesByReview.get(reviewId);
        if (set == null) {
            set = new HashSet<>();
            likesByReview.put(reviewId, set);
        }
        return set.add(userId);
    }

    public boolean unlike(int reviewId, int userId) {
        Set<Integer> set = likesByReview.get(reviewId);
        return set != null && set.remove(userId);
    }

    public double[] userStats(int userId) {
        int count = 0;
        long sum = 0;
        for (Review r : byId.values()) {
            if (r.userId == userId) {
                count++;
                sum += r.rating;
            }
        }
        return new double[] { count, count == 0 ? 0.0 : (double) sum / count };
    }

    // copie de l'avis avec username, nb de likes, et flag likedByMe
    private Review snapshot(Review src, int viewerId) {
        Review r = new Review();
        r.id = src.id;
        r.userId = src.userId;
        r.malId = src.malId;
        r.rating = src.rating;
        r.comment = src.comment;
        r.createdAt = src.createdAt;
        r.updatedAt = src.updatedAt;
        User u = userDao.findById(src.userId).orElse(null);
        r.username = u == null ? null : u.username;
        Set<Integer> set = likesByReview.get(src.id);
        r.likes = set == null ? 0 : set.size();
        r.likedByMe = set != null && set.contains(viewerId);
        return r;
    }
}
