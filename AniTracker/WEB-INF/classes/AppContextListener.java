import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

public class AppContextListener implements ServletContextListener {

    public static final String ATTR_USER_DAO      = "userDao";
    public static final String ATTR_ANIME_DAO     = "animeDao";
    public static final String ATTR_WATCHLIST_DAO = "watchlistDao";
    public static final String ATTR_REVIEW_DAO    = "reviewDao";
    public static final String ATTR_JIKAN_CLIENT  = "jikanClient";

    private JikanScheduler scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();

        UserDao userDao = new UserDao();
        AnimeDao animeDao = new AnimeDao();
        WatchlistDao watchlistDao = new WatchlistDao(animeDao);
        ReviewDao reviewDao = new ReviewDao(userDao);
        JikanClient jikan = new JikanClient();

        ctx.setAttribute(ATTR_USER_DAO, userDao);
        ctx.setAttribute(ATTR_ANIME_DAO, animeDao);
        ctx.setAttribute(ATTR_WATCHLIST_DAO, watchlistDao);
        ctx.setAttribute(ATTR_REVIEW_DAO, reviewDao);
        ctx.setAttribute(ATTR_JIKAN_CLIENT, jikan);

        scheduler = new JikanScheduler(animeDao, jikan);
        scheduler.start();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) {
            scheduler.stop();
        }
    }
}
