package it.csa.sinergia.clientapi.security;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** Errori stabili del confine: mai risposte, token o stack trace di altri servizi. */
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
        // I codici sono costanti di questo modulo, non testo proveniente da altri server.
        response.getWriter().write("{\"message\":\"" + code + "\",\"data\":null}");
    }
}
