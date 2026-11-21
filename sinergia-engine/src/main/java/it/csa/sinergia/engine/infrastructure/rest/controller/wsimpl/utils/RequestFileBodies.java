package it.csa.sinergia.engine.infrastructure.rest.controller.wsimpl.utils;

import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.io.InputStream;

/**
 * Lettura in memoria del corpo binario di una richiesta di caricamento file.
 *
 * Con Content-Length noto alloca un solo array della dimensione esatta: InputStream.readNBytes(int)
 * accumula blocchi e poi li ricopia, quindi raddoppia per qualche istante la memoria di ogni file
 * e con più caricamenti grandi in parallelo l'heap dell'engine si esaurisce.
 */
public final class RequestFileBodies {

    private RequestFileBodies() {
    }

    /** Restituisce il contenuto, 413 FILE_TOO_LARGE oltre maxBytes, 400 INCOMPLETE_FILE se il corpo è più corto. */
    public static byte[] read(HttpServletRequest request, long maxBytes) throws IOException {
        long declared = request.getContentLengthLong();
        if (declared > maxBytes) throw new IntakeRejectedException(413, "FILE_TOO_LARGE");
        try (InputStream input = request.getInputStream()) {
            if (declared < 0) {
                // Corpo a lunghezza ignota (chunked): lettura limitata, con la copia finale.
                byte[] content = input.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, maxBytes + 1));
                if (content.length > maxBytes) throw new IntakeRejectedException(413, "FILE_TOO_LARGE");
                return content;
            }
            byte[] content = new byte[(int) declared];
            int read = input.readNBytes(content, 0, content.length);
            if (read < content.length) throw new IntakeRejectedException(400, "INCOMPLETE_FILE");
            return content;
        }
    }
}
