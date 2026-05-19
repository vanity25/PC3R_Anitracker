import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class JikanScheduler {

    private static final long CATALOG_PERIOD_S = 3600;
    private static final long DISCOVERY_PERIOD_S = 60;
    private static final int TOP_PAGES = 4;

    private final AnimeDao animeDao;
    private final JikanClient jikan;
    private final ScheduledExecutorService exec = Executors.newScheduledThreadPool(2);

    public JikanScheduler(AnimeDao animeDao, JikanClient jikan) {
        this.animeDao = animeDao;
        this.jikan = jikan;
    }

    public void start() {
        exec.scheduleAtFixedRate(this::refreshCatalog, 0, CATALOG_PERIOD_S, TimeUnit.SECONDS);
        exec.scheduleAtFixedRate(this::refreshDiscovery, 30, DISCOVERY_PERIOD_S, TimeUnit.SECONDS);
    }

    public void stop() {
        exec.shutdownNow();
    }

    private void refreshCatalog() {
        try {
            for (int page = 1; page <= TOP_PAGES; page++) {
                List<Anime> top = jikan.fetchTop(page);
                for (Anime a : top) animeDao.upsert(a);
            }
            List<Anime> seasonal = jikan.fetchSeasonal();
            for (Anime a : seasonal) animeDao.upsert(a);
        } catch (Exception e) {
            // si on laisse remonter, scheduleAtFixedRate annule la tâche
            e.printStackTrace();
        }
    }

    private void refreshDiscovery() {
        try {
            Anime a = jikan.fetchRandom();
            if (a != null) animeDao.upsert(a);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
