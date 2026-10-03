package it.csa.sinergia.api.security;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Stable boundary errors; never return a downstream response, token or stack trace. */
public class ApiAccessFailure extends RuntimeException {
    private final int status;

    public ApiAccessFailure(int status, String code) {
        super(code);
        this.status = status;
    }

    public int getStatus() { return status; }

    public static void write(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        if (status == 401) response.setHeader("WWW-Authenticate", "Bearer");
        // Codes are constants defined by this module, not text from upstream servers.
        response.getWriter().write("{\"message\":\"" + code + "\",\"data\":null}");
    }
}