import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

public class ReviewServlet extends HttpServlet {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private ReviewDao reviewDao;

    @Override
    public void init() {
        reviewDao = (ReviewDao) getServletContext()
.getAttribute(AppContextListener.ATTR_REVIEW_DAO);
    }

    // GET /api/reviews/anime/1111111
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();
        Integer malId = parseAnimePath(path);
        if (malId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        int page = parsePositiveInt(req.getParameter("page"), 1);
        int size = parsePositiveInt(req.getParameter("size"), DEFAULT_PAGE_SIZE);

        // viewer peut être anonyme (route publique)
        HttpSession s = req.getSession(false);
        int viewerId = 0;
        if (s != null && s.getAttribute(AuthFilter.SESSION_USER_ID) != null) {
            viewerId = (Integer) s.getAttribute(AuthFilter.SESSION_USER_ID);
        }

        List<Review> reviews = reviewDao.findByAnime(malId, viewerId, page, size);
        JsonUtil.writeJson(resp, reviews);
    }

    // POST /api/reviews/anime/1111111      -> créer un avis
    // POST /api/reviews/42/likes           -> liker
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();

        Integer likeTargetId = parseLikesPath(path);
        if (likeTargetId != null) {
            int userId = currentUserId(req);
            reviewDao.like(likeTargetId, userId);
            JsonUtil.writeJson(resp, reviewDao.findById(likeTargetId, userId).orElse(null));
            return;
        }

        Integer malId = parseAnimePath(path);
        if (malId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        ReviewReq body = JsonUtil.readJson(req, ReviewReq.class);

        if (body.rating < 1 || body.rating > 10) {
            JsonUtil.error(resp, 400, "Note entre 1 et 10");
            return;
        }
        if (body.comment == null) {
            JsonUtil.error(resp, 400, "Commentaire requis");
            return;
        }
        if (body.comment.length() > 500) {
            JsonUtil.error(resp, 400, "Commentaire trop long");
            return;
        }

        int userId = currentUserId(req);
        int reviewId = reviewDao.insert(userId, malId, body.rating, body.comment);

        resp.setStatus(201);
        JsonUtil.writeJson(resp, reviewDao.findById(reviewId, userId).orElse(null));
    }

    // PUT /api/reviews/42
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Integer reviewId = parseReviewPath(req.getPathInfo());
        if (reviewId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }

        ReviewReq body = JsonUtil.readJson(req, ReviewReq.class);

        if (body.rating < 1 || body.rating > 10) {
            JsonUtil.error(resp, 400, "Note entre 1 et 10");
            return;
        }
        if (body.comment == null) {
            JsonUtil.error(resp, 400, "Commentaire requis");
            return;
        }
        if (body.comment.length() > 500) {
            JsonUtil.error(resp, 400, "Commentaire trop long");
            return;
        }

        int userId = currentUserId(req);
        boolean ok = reviewDao.update(reviewId, userId, body.rating, body.comment);
        if (!ok) {
            JsonUtil.error(resp, 404, "Avis introuvable ou pas le vôtre");
            return;
        }
        JsonUtil.writeJson(resp, reviewDao.findById(reviewId, userId).orElse(null));
    }

    // DELETE /api/reviews/42         -> supprimer son avis
    // DELETE /api/reviews/42/likes   -> unlike
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String path = req.getPathInfo();

        Integer likeTargetId = parseLikesPath(path);
        if (likeTargetId != null) {
            int userId = currentUserId(req);
            reviewDao.unlike(likeTargetId, userId);
            resp.setStatus(204);
            return;
        }

        Integer reviewId = parseReviewPath(path);
        if (reviewId == null) {
            JsonUtil.error(resp, 404, "Route introuvable");
            return;
        }
        int userId = currentUserId(req);
        boolean removed = reviewDao.delete(reviewId, userId);
        if (!removed) {
            JsonUtil.error(resp, 404, "Avis introuvable ou pas le vôtre");
            return;
        }
        resp.setStatus(204);
    }

    private Integer parseAnimePath(String path) {
        if (path == null || !path.startsWith("/anime/")) return null;
        return parseInt(path.substring("/anime/".length()));
    }

    private Integer parseReviewPath(String path) {
        if (path == null || path.length() < 2 || !path.startsWith("/")) return null;
        String tail = path.substring(1);
        if (tail.contains("/")) return null;
        return parseInt(tail);
    }

    private Integer parseLikesPath(String path) {
        if (path == null || !path.endsWith("/likes")) return null;
        String middle = path.substring(1, path.length() - "/likes".length());
        return parseInt(middle);
    }

    private Integer parseInt(String s) {
        try {
            return Integer.parseInt(s);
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

    private int currentUserId(HttpServletRequest req) {
        return (Integer) req.getSession().getAttribute(AuthFilter.SESSION_USER_ID);
    }

    static class ReviewReq {
        public int rating;
        public String comment;
    }
}
