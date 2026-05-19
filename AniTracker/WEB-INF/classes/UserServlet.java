import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;

public class UserServlet extends HttpServlet {

    private UserDao userDao;

    @Override
    public void init() {
        userDao = (UserDao) getServletContext().getAttribute(AppContextListener.ATTR_USER_DAO);
    }

    // POST /api/users  — inscription
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (req.getPathInfo() != null && !req.getPathInfo().equals("/")) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }

        RegisterReq body = JsonUtil.readJson(req, RegisterReq.class);
        if (userDao.findByEmail(body.email).isPresent()) {
            JsonUtil.error(resp, 400, "Email déjà utilisé");
            return;
        }
        if (userDao.findByUsername(body.username).isPresent()) {
            JsonUtil.error(resp, 400, "Pseudo déjà pris");
            return;
        }

        int id = userDao.insert(body.username, body.email, body.password);

        HttpSession session = req.getSession(true);
        session.setAttribute(AuthFilter.SESSION_USER_ID, id);

        User created = userDao.findById(id).get();
        resp.setStatus(HttpServletResponse.SC_CREATED);
        JsonUtil.writeJson(resp, created);
    }

    // GET /api/users/me
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (!"/me".equals(req.getPathInfo())) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "?");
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

    // PUT /api/users/me
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        if (!"/me".equals(req.getPathInfo())) {
            JsonUtil.error(resp, HttpServletResponse.SC_NOT_FOUND, "Route introuvable");
            return;
        }

        int userId = (Integer) req.getSession().getAttribute(AuthFilter.SESSION_USER_ID);

        UpdateProfileReq body = JsonUtil.readJson(req, UpdateProfileReq.class);

        // un user peut garder son propre pseudo/email, donc on n'erreur que sur un autre compte
        Optional<User> byEmail = userDao.findByEmail(body.email);
        if (byEmail.isPresent() && byEmail.get().id != userId) {
            JsonUtil.error(resp, 400, "Email déjà utilisé");
            return;
        }
        Optional<User> byUsername = userDao.findByUsername(body.username);
        if (byUsername.isPresent() && byUsername.get().id != userId) {
            JsonUtil.error(resp, 400, "Pseudo déjà pris");
            return;
        }

        userDao.updateProfile(userId, body.username, body.email);
        JsonUtil.writeJson(resp, userDao.findById(userId).get());
    }

    static class RegisterReq {
        public String username;
        public String email;
        public String password;
    }

    static class UpdateProfileReq {
        public String username;
        public String email;
    }
}
