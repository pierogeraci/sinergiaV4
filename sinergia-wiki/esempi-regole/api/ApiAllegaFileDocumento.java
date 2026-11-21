import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.SinergiaApiSDK;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Regola API "ApiAllegaFileDocumento": equivalente di POST /sinergia-client-api/v1/documents/file/.
 *
 * Chiamata multipart: POST /sinergia-api/v1/api/rules/ApiAllegaFileDocumento, header X-API-Key,
 * parte "file" = il file, parte "parameters" = {"id_documento": "..."}.
 *
 * Il file non arriva nei parametri della regola: la regola riceve solo fileId. L'engine verifica
 * che dimensione e impronta coincidano con dimensione_byte / hash / hash_algoritmo del documento
 * (valori mancanti o diversi = 422, stesso file già allegato = 409) e lo aggiunge al contenuto AssetDocument con i permessi
 * del profilo di servizio. Esito 201 FILE_ATTACHED con assetId.
 */
public class ApiAllegaFileDocumento {

    public Object run(Map parameters) {
        SinergiaApiSDK api = (SinergiaApiSDK) parameters.get("sinergiaApi");
        Logger logger = (Logger) parameters.get("logger");
        Map input = (Map) parameters.get("input");
        String fileId = (String) parameters.get("fileId");

        if (fileId == null) {
            throw new IntakeRejectedException(400, "FILE_REQUIRED");
        }
        Object id = input == null ? null : input.get("id_documento");
        if (!(id instanceof String) || ((String) id).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "DOCUMENT_ID_REQUIRED");
        }

        Map attached = api.attachFile(fileId, "document", "id_documento", ((String) id).trim(),
                "AssetDocument", "dimensione_byte", "hash", "hash_algoritmo", "titolo");
        logger.info("ApiAllegaFileDocumento: " + api.getUploadedFileName(fileId) + " ("
                + api.getUploadedFileSize(fileId) + " byte) allegato al documento " + id);

        Map result = new HashMap();
        result.put("status", 201);
        result.put("code", attached.get("outcome"));
        result.put("data", attached);
        return result;
    }
}
