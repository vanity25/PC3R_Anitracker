import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class WatchlistDao {

    private final ConcurrentHashMap<Integer, WatchlistEntry> byId = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final AnimeDao animeDao;
    //meme instance animeDao, title et imageUrl
    public WatchlistDao(AnimeDao animeDao) {
        this.animeDao = animeDao;
    }

    public List<WatchlistEntry> findByUser(int userId, String statusFilter,
                                           int page, int size) {
        List<WatchlistEntry> all = new ArrayList<>();
        for (WatchlistEntry e : byId.values()) {
            if (e.userId != userId) continue;
            if (statusFilter != null && !statusFilter.equals(e.status)) continue;
            enrich(e);
            all.add(e);
        }
        all.sort(Comparator.comparing((WatchlistEntry e) -> e.updatedAt).reversed());
        int from = Math.min((page - 1) * size, all.size());
        int to = Math.min(from + size, all.size());
        return all.subList(from, to);
    }

    public boolean upsert(int userId, int malId, String status) {
        Optional<WatchlistEntry> existing = find(userId, malId);
        if (existing.isPresent()) {
            WatchlistEntry e = existing.get();
            e.status = status;
            e.updatedAt = LocalDateTime.now();
            return false;
        }
        int id = nextId.getAndIncrement();
        WatchlistEntry e = new WatchlistEntry();
        e.id = id;
        e.userId = userId;
        e.malId = malId;
        e.status = status;
        e.addedAt = LocalDateTime.now();
        e.updatedAt = LocalDateTime.now();
        byId.put(id, e);
        return true;
    }

    public boolean delete(int userId, int malId) {
        Optional<WatchlistEntry> existing = find(userId, malId);
        existing.ifPresent(e -> byId.remove(e.id));
        return existing.isPresent();
    }

    public int[] countsByStatus(int userId) {
        int[] counts = new int[4];
        for (WatchlistEntry e : byId.values()) {
            if (e.userId != userId) continue;
            switch (e.status) {
                case WatchlistEntry.PLAN_TO_WATCH: counts[0]++; break;
                case WatchlistEntry.WATCHING:  counts[1]++; break;
                case WatchlistEntry.COMPLETED:counts[2]++; break;
                
                case WatchlistEntry.DROPPED: counts[3]++; break;
               
            }
        }
        return counts;
    }

    private Optional<WatchlistEntry> find(int userId, int malId) {
        for (WatchlistEntry e : byId.values()) {
            if (e.userId == userId && e.malId == malId) return Optional.of(e);
        }
        return Optional.empty();
    }

    // remplit le titre et l'image depuis AnimeDao
    private void enrich(WatchlistEntry e) {
        animeDao.findById(e.malId).ifPresent(a -> {
            e.animeTitle = a.title;
            e.animeImageUrl = a.imageUrl;
        });
    }
}
