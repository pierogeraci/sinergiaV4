import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.SinergiaApiSDK;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Regola API "ApiScaricaFileDocumento": equivalente di
 * GET /sinergia-client-api/v1/documents/file/?id_documento=&id_file=.
 *
 * Chiamata: POST /sinergia-api/v1/api/rules/ApiScaricaFileDocumento, header X-API-Key,
 * corpo JSON {"id_documento": "...", "id_file": "..."}.
 *
 * Con esito 2xx sinergia-api risponde con il file binario (ultima versione dell'allegato),
 * Content-Disposition con il nome originale. L'allegato deve appartenere al contenuto
 * AssetDocument del documento ed essere visibile al profilo; altrimenti 404.
 */
public class ApiScaricaFileDocumento {

    public Object run(Map parameters) {
        SinergiaApiSDK api = (SinergiaApiSDK) parameters.get("sinergiaApi");
        Logger logger = (Logger) parameters.get("logger");
        Map input = (Map) parameters.get("input");

        Object id = input == null ? null : input.get("id_documento");
        Object fileId = input == null ? null : input.get("id_file");
        if (!(id instanceof String) || ((String) id).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "DOCUMENT_ID_REQUIRED");
        }
        if (!(fileId instanceof String) || ((String) fileId).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "FILE_ID_REQUIRED");
        }

        Map file = api.downloadFile("document", "id_documento", ((String) id).trim(), "AssetDocument",
                ((String) fileId).trim());
        logger.info("ApiScaricaFileDocumento: " + file.get("fileName") + " del documento " + id);

        Map result = new HashMap();
        result.put("status", 200);
        result.put("code", "FILE");
        result.put("data", file);
        return result;
    }
}
