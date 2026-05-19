import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

public class WatchlistServlet extends HttpServlet {

    private static final List<String> VALID_STATUSES = Arrays.asList(
            WatchlistEntry.PLAN_TO_WATCH,
            WatchlistEntry.WATCHING,
            WatchlistEntry.COMPLETED,
            WatchlistEntry.DROPPED);

    private static final int DEFAULT_PAGE_SIZE = 25;

    private WatchlistDao watchlistDao;

    @Override
    public void init() {
        watchlistDao = (WatchlistDao) getServletContext()
                .getAttribute(AppContextListener.ATTR_WATCHLIST_DAO);
    }

    // GET /api/watchlist
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();
        if (path != null && !path.equals("/") && !path.isEmpty()) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        int userId = currentUserId(req);

        String status = req.getParameter("status");
        if (status != null && !VALID_STATUSES.contains(status)) {
            JsonUtil.error(resp, 400, "Statut invalide");
            return;
        }
        int page = parsePositiveInt(req.getParameter("page"), 1);
        int size = parsePositiveInt(req.getParameter("size"), DEFAULT_PAGE_SIZE);

        JsonUtil.writeJson(resp, watchlistDao.findByUser(userId, status, page, size));
    }

    // PUT /api/watchlist/1111111
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Integer malId = parseMalIdFromPath(req.getPathInfo());
        if (malId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        StatusReq body = JsonUtil.readJson(req, StatusReq.class);
        if (!VALID_STATUSES.contains(body.status)) {
            JsonUtil.error(resp, 400, "Statut invalide");
            return;
        }

        int userId = currentUserId(req);
        watchlistDao.upsert(userId, malId, body.status);
        JsonUtil.writeJson(resp, "ok");
    }

    // DELETE /api/watchlist/1111111
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Integer malId = parseMalIdFromPath(req.getPathInfo());
        if (malId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        int userId = currentUserId(req);
        boolean removed = watchlistDao.delete(userId, malId);

        if (!removed) {
            JsonUtil.error(resp, 404, "Pas dans votre watchlist");
            return;
        }
        resp.setStatus(204);
    }

    private int currentUserId(HttpServletRequest req) {
        return (Integer) req.getSession().getAttribute(AuthFilter.SESSION_USER_ID);
    }

    private Integer parseMalIdFromPath(String path) {
        if (path == null || path.length() < 2 || !path.startsWith("/")) return null;
        try {
            return Integer.parseInt(path.substring(1));
        } catch (NumberFormatException e) {
            return null;
        }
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

    static class StatusReq {
        public String status;
    }
}
