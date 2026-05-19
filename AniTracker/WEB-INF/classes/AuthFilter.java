import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

public class AuthFilter implements Filter {

    public static final String SESSION_USER_ID = "userId";

    @Override
    public void init(FilterConfig cfg) {}

    @Override
    public void destroy() {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        String method = req.getMethod();

        if (isPublic(method, path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(SESSION_USER_ID) == null) {
            JsonUtil.error(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentification requise");
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isPublic(String method, String path) {
        if ("POST".equals(method) && path.equals("/api/users")) return true;
        if ("POST".equals(method) && path.equals("/api/sessions")) return true;
        if ("GET".equals(method) && path.startsWith("/api/anime")) return true;
        if ("GET".equals(method) && path.startsWith("/api/reviews/anime/")) return true;
        if ("GET".equals(method) && path.startsWith("/api/stats/user/")) return true;
        return false;
    }
}
