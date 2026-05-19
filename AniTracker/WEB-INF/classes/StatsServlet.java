import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;

public class StatsServlet extends HttpServlet {

    private UserDao userDao;
    private WatchlistDao watchlistDao;
    private ReviewDao reviewDao;

    @Override
    public void init() {
        userDao = (UserDao) getServletContext().getAttribute(AppContextListener.ATTR_USER_DAO);
        watchlistDao = (WatchlistDao) getServletContext().getAttribute(AppContextListener.ATTR_WATCHLIST_DAO);
        reviewDao = (ReviewDao) getServletContext().getAttribute(AppContextListener.ATTR_REVIEW_DAO);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();
        if (path == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        if ("/me".equals(path)) {
            int userId = (Integer) req.getSession().getAttribute(AuthFilter.SESSION_USER_ID);
            Optional<User> me = userDao.findById(userId);
            if (!me.isPresent()) {
                JsonUtil.error(resp, 401, "Session expirée, reconnectez-vous");
                return;
            }
            JsonUtil.writeJson(resp, buildStats(me.get()));
            return;
        }

        if (path.startsWith("/user/")) {
            String username = path.substring(6);
            if (username.isEmpty() || username.contains("/")) {
                JsonUtil.error(resp, 404, "Route introuvable");
                return;
            }
            Optional<User> target = userDao.findByUsername(username);
            if (!target.isPresent()) {
                JsonUtil.error(resp, 404, "Utilisateur introuvable");
                return;
            }
            JsonUtil.writeJson(resp, buildStats(target.get()));
            return;
        }

        JsonUtil.error(resp, 404, "Route introuvable");
    }

    private StatsView buildStats(User u) {
        int[] counts = watchlistDao.countsByStatus(u.id);
        double[] reviewStats = reviewDao.userStats(u.id);

        StatsView s = new StatsView();
        s.username = u.username;
        s.planToWatch = counts[0];
        s.watching = counts[1];
        s.completed = counts[2];
        s.dropped = counts[3];
        s.totalEntries = counts[0] + counts[1] + counts[2] + counts[3];
        s.reviewCount = (int) reviewStats[0];
        s.averageRating = reviewStats[1];
        return s;
    }

    static class StatsView {
        public String username;
        public int planToWatch;
        public int watching;
        public int completed;
        public int dropped;
        public int totalEntries;
        public int reviewCount;
        public double averageRating;
    }
}
