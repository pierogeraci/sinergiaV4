import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;
import it.csa.sinergia.engine.domain.service.SinergiaApiSDK;

import java.util.HashMap;
import java.util.Map;

/**
 * Regola API "ApiLeggiDocumento": equivalente di GET /sinergia-client-api/v1/documents/?id_documento=.
 *
 * Chiamata: POST /sinergia-api/v1/api/rules/ApiLeggiDocumento, header X-API-Key,
 * corpo JSON {"id_documento": "..."}.
 *
 * Restituisce i soli metadati visibili al profilo di servizio e gli allegati del contenuto
 * AssetDocument (con il loro id, da usare in ApiScaricaFileDocumento). Un documento inesistente
 * o non visibile al profilo risponde 404 nello stesso modo.
 */
public class ApiLeggiDocumento {

    public Object run(Map parameters) {
        SinergiaApiSDK api = (SinergiaApiSDK) parameters.get("sinergiaApi");
        Map input = (Map) parameters.get("input");

        Object id = input == null ? null : input.get("id_documento");
        if (!(id instanceof String) || ((String) id).trim().isEmpty()) {
            throw new IntakeRejectedException(400, "DOCUMENT_ID_REQUIRED");
        }

        Map document = api.readItem("document", "id_documento", ((String) id).trim(), "AssetDocument");

        Map result = new HashMap();
        result.put("status", 200);
        result.put("code", "DOCUMENT");
        result.put("data", document);
        return result;
    }
}
