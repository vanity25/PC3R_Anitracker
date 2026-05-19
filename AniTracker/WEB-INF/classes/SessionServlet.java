import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;

public class SessionServlet extends HttpServlet {

    private UserDao userDao;

    @Override
    public void init() {
        userDao = (UserDao) getServletContext().getAttribute(AppContextListener.ATTR_USER_DAO);
    }

    // POST /api/sessions  — login
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (req.getPathInfo() != null && !req.getPathInfo().equals("/")) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }

        LoginReq body;
        try {
            body = JsonUtil.readJson(req, LoginReq.class);
        } catch (Exception e) {
            JsonUtil.error(resp, HttpServletResponse.SC_BAD_REQUEST, "JSON invalide");
            return;
        }
        if (body == null || body.email == null || body.password == null) {
            JsonUtil.error(resp, HttpServletResponse.SC_BAD_REQUEST,
                    "Champs requis : email, password");
            return;
        }

        Optional<User> found = userDao.findByEmail(body.email);
        if (!found.isPresent() || !body.password.equals(found.get().password)) {
            JsonUtil.error(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    "Identifiants invalides");
            return;
        }

        HttpSession session = req.getSession();
        session.setAttribute(AuthFilter.SESSION_USER_ID, found.get().id);

        JsonUtil.writeJson(resp, found.get());
    }

    // GET /api/sessions/current  — qui suis-je ?
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (!"/current".equals(req.getPathInfo())) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }

        int userId = (Integer) req.getSession().getAttribute(AuthFilter.SESSION_USER_ID);
        Optional<User> me = userDao.findById(userId);
        if (!me.isPresent()) {
            JsonUtil.error(resp, HttpServletResponse.SC_UNAUTHORIZED,
                    "Session expirée, reconnectez-vous");
            return;
        }
        JsonUtil.writeJson(resp, me.get());
    }

    // DELETE /api/sessions/current  — logout
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (!"/current".equals(req.getPathInfo())) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }

        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    static class LoginReq {
        public String email;
        public String password;
    }
}
