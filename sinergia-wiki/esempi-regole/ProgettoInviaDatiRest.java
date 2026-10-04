import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URL;
import java.net.HttpURLConnection;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;

public class ProgettoInviaDatiRest {
    public Object run(Map parameters) throws Exception {
        if (parameters == null) {
            throw new IllegalArgumentException("Parametri della regola mancanti.");
        }
        Object mode = parameters.get("soloTest");
        if (mode != null && !(mode instanceof Boolean)) {
            throw new IllegalArgumentException("soloTest deve essere un booleano.");
        }
        boolean soloTest = Boolean.TRUE.equals(mode);
        Item item = null;
        SinergiaSDK sdk = null;

        if (!soloTest) {
            Object rawItems = parameters.get("itemList");
            if (!(rawItems instanceof List)) {
                throw new IllegalArgumentException("itemList mancante.");
            }
            List items = (List) rawItems;
            if (items.size() != 1 || !(items.get(0) instanceof Item)) {
                throw new IllegalArgumentException("L'azione richiede un solo progetto.");
            }
            item = (Item) items.get(0);
            if (item.getId() == null) {
                throw new IllegalStateException("Salva prima il progetto, poi esegui questa azione.");
            }
            if (item.getItemDTO() == null || item.getItemDTO().getData() == null) {
                throw new IllegalStateException("Dati del progetto mancanti.");
            }
            Object rawSdk = parameters.get("sinergiaSDK");
            if (!(rawSdk instanceof SinergiaSDK)) {
                throw new IllegalStateException("sinergiaSDK non disponibile nel contesto.");
            }
            sdk = (SinergiaSDK) rawSdk;
        }

        // Solo dati fittizi: nessun dato del progetto viene inviato all'esterno.
        Map payload = new LinkedHashMap();
        payload.put("tipo", "prova-integrazione-REST");
        payload.put("oggetto", "Comunicazione dimostrativa");
        payload.put("testo", "Messaggio fittizio. Nessuna email reale viene inviata.");
        ObjectMapper mapper = new ObjectMapper();
        byte[] body = mapper.writeValueAsBytes(payload);
        HttpURLConnection connection =
            (HttpURLConnection) new URL("https://httpbin.org/post").openConnection();
        JsonNode json;
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(15000);
            connection.setInstanceFollowRedirects(false);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setFixedLengthStreamingMode(body.length);
            OutputStream output = connection.getOutputStream();
            try {
                output.write(body);
            } finally {
                output.close();
            }
            int status = connection.getResponseCode();
            if (status != 200) {
                throw new IllegalStateException("Invio REST: risposta HTTP " + status);
            }
            InputStream input = connection.getInputStream();
            try {
                json = mapper.readTree(input);
            } finally {
                input.close();
            }
        } finally {
            connection.disconnect();
        }
        if (json == null || !json.path("json").equals(mapper.readTree(body))) {
            throw new IllegalStateException("Il servizio non ha restituito i dati inviati.");
        }
        String esito = "Invio REST di prova riuscito (HTTP 200); nessuna email inviata.";
        if (!soloTest) {
            item.getItemDTO().getData().put("esitoInvioRest", esito);
            sdk.saveItem(item);
        }
        Map result = new LinkedHashMap();
        result.put("esitoInvioRest", esito);
        result.put("soloTest", Boolean.valueOf(soloTest));
        return result;
    }
}