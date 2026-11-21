import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * Regola con uso API: servizio REST invocabile da un sistema esterno con
 * POST /sinergia-api/v1/api/rules/{nome della regola} e una chiave di integrazione
 * a cui la regola è stata concessa.
 *
 * TODO: rinominare la classe con lo stesso nome della regola.
 *
 * Parametri ricevuti:
 *   input       oggetto JSON inviato dal chiamante (dati non fidati)
 *   fileId      id del file caricato in multipart (solo se presente)
 *   sinergiaSDK SDK legato all'identità della chiave: applica Policy/ACE del profilo di servizio.
 *               Nell'uso API sono attivi solo getCaller, createItem, attachFile, readItem,
 *               downloadFile, getUploadedFileName, getUploadedFileSize; gli altri metodi
 *               rispondono 500 SDK_METHOD_NOT_AVAILABLE_IN_API.
 *   logger
 *
 * Esito: mappa {status, code, data}. status = stato HTTP (200-599), code = codice stabile
 * in maiuscolo (es. "CREATED"), data = oggetto facoltativo restituito al chiamante.
 * Un'eccezione it.csa.sinergia.engine.domain.exception.IntakeRejectedException non catturata diventa lo stato e il codice della risposta.
 */
public class MyApiRule {

    public Object run(Map parameters) {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
        Logger logger = (Logger) parameters.get("logger");
        logger.info("Regola API MyApiRule chiamata da " + sdk.getCaller().get("username"));
        Map input = (Map) parameters.get("input");

        // TODO: esempio, lettura di un documento per chiave esterna
        // Map documento = sdk.readItem("Documento", "id_documento", (String) input.get("id"), "documentoAsset");

        Map data = new HashMap();
        data.put("caller", sdk.getCaller().get("username"));

        Map result = new HashMap();
        result.put("status", 200);
        result.put("code", "OK");
        result.put("data", data);
        return result;
    }
}
