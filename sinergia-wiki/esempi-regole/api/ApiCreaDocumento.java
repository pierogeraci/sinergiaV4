import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.SinergiaApiSDK;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Regola API "ApiCreaDocumento": equivalente di POST /sinergia-client-api/v1/documents/.
 *
 * Chiamata: POST /sinergia-api/v1/api/rules/ApiCreaDocumento, header X-API-Key,
 * corpo JSON = metadati del documento (stesse chiavi del servizio client-api, con id_documento).
 *
 * Crea il Documento con il Salva standard e i permessi del profilo di servizio della chiave:
 * le chiavi non scrivibili sono scartate e restituite in discardedKeys, un id_documento già
 * presente risponde 409. Esito 201 CREATED oppure 201 CREATED_WITHOUT_WORKFLOW.
 */
public class ApiCreaDocumento {

    private static final String ENTITY = "document";
    private static final String KEY = "id_documento";

    public Object run(Map parameters) {
        SinergiaApiSDK api = (SinergiaApiSDK) parameters.get("sinergiaApi");
        Logger logger = (Logger) parameters.get("logger");
        Map input = (Map) parameters.get("input");

        Object id = input == null ? null : input.get(KEY);
        if (!(id instanceof String) || ((String) id).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "DOCUMENT_ID_REQUIRED");
        }

        Map created = api.createItem(ENTITY, KEY, input);
        logger.info("ApiCreaDocumento: documento " + id + " creato da " + api.getCaller().get("username"));

        Map result = new HashMap();
        result.put("status", 201);
        result.put("code", created.get("outcome"));
        result.put("data", created);
        return result;
    }
}
