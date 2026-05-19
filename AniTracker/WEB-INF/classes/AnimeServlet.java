import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public class AnimeServlet extends HttpServlet {

    private static final int PAGE_SIZE = 25;

    private AnimeDao animeDao;
    private JikanClient jikan;

    @Override
    public void init() {
        animeDao = (AnimeDao) getServletContext().getAttribute(AppContextListener.ATTR_ANIME_DAO);
        jikan    = (JikanClient) getServletContext().getAttribute(AppContextListener.ATTR_JIKAN_CLIENT);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();
        if (path == null) path = "/";

        switch (path) {
            case "/":
            case "/seasonal":  handleSeasonal(resp); return;
            case "/top":       handleTop(req, resp); return;
            case "/search":    handleSearch(req, resp); return;
            case "/discovery": handleDiscovery(resp); return;
            default:
                handleDetail(path, resp);
        }
    }

    private void handleSeasonal(HttpServletResponse resp) throws IOException {
        String season = currentSeasonKey();
        JsonUtil.writeJson(resp, animeDao.findBySeason(season));
    }

    private void handleTop(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        int page = parsePositiveInt(req.getParameter("page"), 1);
        JsonUtil.writeJson(resp, animeDao.findTop(page, PAGE_SIZE));
    }

    private void handleSearch(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String q = req.getParameter("q");
        if (q == null || q.trim().isEmpty()) {
            JsonUtil.error(resp, HttpServletResponse.SC_BAD_REQUEST, "Paramètre 'q' requis");
            return;
        }
        int page = parsePositiveInt(req.getParameter("page"), 1);

        try {
            List<Anime> results = jikan.search(q, page);
            for (Anime a : results) animeDao.upsert(a);
            JsonUtil.writeJson(resp, results);
        } catch (IOException e) {
            // fallback sur le cache si Jikan ne répond pas
            JsonUtil.writeJson(resp, animeDao.search(q, page, PAGE_SIZE));
        }
    }

    private void handleDiscovery(HttpServletResponse resp) throws IOException {
        List<Anime> all = new ArrayList<>(animeDao.findTop(1, Integer.MAX_VALUE));

        if (all.isEmpty()) {
            // cache vide au démarrage, on va chercher chez Jikan
            try {
                Anime fresh = jikan.fetchRandom();
                if (fresh != null) animeDao.upsert(fresh);
                JsonUtil.writeJson(resp, fresh);
            } catch (IOException e) {
                JsonUtil.error(resp, 500, "Aucun animé disponible pour le moment");
            }
            return;
        }

        Anime pick = all.get(new Random().nextInt(all.size()));
        JsonUtil.writeJson(resp, pick);
    }

    private void handleDetail(String path, HttpServletResponse resp) throws IOException {
        String idStr = path.startsWith("/") ? path.substring(1) : path;
        int malId;
        try {
            malId = Integer.parseInt(idStr);
        } catch (NumberFormatException e) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }
        //on a fresh cache, on utilise directement
        Optional<Anime> cached = animeDao.findById(malId);
        if (cached.isPresent() && AnimeDao.isFresh(cached.get())) {
            JsonUtil.writeJson(resp, cached.get());
            return;
        }

        try {
            //new cache
            Anime fresh = jikan.fetchById(malId);
            if (fresh == null) {
                JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Animé introuvable");
                return;
            }
            animeDao.upsert(fresh);
            JsonUtil.writeJson(resp, fresh);
        } catch (IOException e) {
            if (cached.isPresent()) {
                JsonUtil.writeJson(resp, cached.get());
            } else {
                JsonUtil.error(resp, 500, "Service de catalogue indisponible");
            }
        }
    }

    private String currentSeasonKey() {
        LocalDate now = LocalDate.now();
        int m = now.getMonthValue();
        String season;
        if (m >= 1 && m <= 3)       season = "winter";
        else if (m >= 4 && m <= 6)  season = "spring";
        else if (m >= 7 && m <= 9)  season = "summer";
        else                        season = "fall";
        return season + "_" + now.getYear();
    }

    private int parsePositiveInt(String raw, int def) {
        if (raw == null) return def;
        try {
            int v = Integer.parseInt(raw);
            return v > 0 ? v : def;
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
