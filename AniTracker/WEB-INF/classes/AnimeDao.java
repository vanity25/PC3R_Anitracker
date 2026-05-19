import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// cache mémoire des animés (rempli par JikanScheduler)
public class AnimeDao {

    private final ConcurrentHashMap<Integer, Anime> byMalId = new ConcurrentHashMap<>();

    // les animés sans score (à venir) sont mis en bas
    private static final Comparator<Anime> BY_SCORE_DESC =
            Comparator.comparing((Anime a) -> a.score == null ? 0f : a.score).reversed();

    public Optional<Anime> findById(int malId) {
        return Optional.ofNullable(byMalId.get(malId));
    }

    public List<Anime> findTop(int page, int size) {
        List<Anime> filtered = new ArrayList<>();
        for (Anime a : byMalId.values()) {
            if (a.score != null) filtered.add(a);
        }
        filtered.sort(BY_SCORE_DESC);

        // separer les pages
        int from = (page - 1) * size;
        if (from >= filtered.size()) return new ArrayList<>();
        int to = Math.min(from + size, filtered.size());
        return filtered.subList(from, to);
    }

    public List<Anime> findBySeason(String season) {
        if (season == null) return new ArrayList<>();
        return byMalId.values().stream()
                .filter(a -> season.equals(a.season))
                .sorted(BY_SCORE_DESC)
                .collect(Collectors.toList());
    }

    public List<Anime> search(String query, int page, int size) {
        if (query == null || query.isEmpty()) return new ArrayList<>();
        String q = query.toLowerCase();

        List<Anime> matches = new ArrayList<>();
        for (Anime a : byMalId.values()) {
            if (a.title != null && a.title.toLowerCase().contains(q)) {
                matches.add(a);
            }
        }
        matches.sort(BY_SCORE_DESC);

        int from = (page - 1) * size;
        if (from >= matches.size()) return new ArrayList<>();
        int to = Math.min(from + size, matches.size());
        return matches.subList(from, to);
    }

    public void upsert(Anime a) {
        a.cachedAt = LocalDateTime.now();
        // garde les genres existants si la nouvelle version n'en a pas
        Anime existing = byMalId.get(a.malId);
        if (existing != null
                && existing.genres != null && !existing.genres.isEmpty()
                && (a.genres == null || a.genres.isEmpty())) {
            a.genres = existing.genres;
        }
        byMalId.put(a.malId, a);
    }

    public void replaceGenres(int malId, List<String> genreNames) {
        Anime a = byMalId.get(malId);
        if (a != null) {
            a.genres = new ArrayList<>(genreNames);
        }
    }

    // cache valable 24h
    public static boolean isFresh(Anime a) {
        return a != null && a.cachedAt != null
                && a.cachedAt.isAfter(LocalDateTime.now().minusHours(24));
    }
}
