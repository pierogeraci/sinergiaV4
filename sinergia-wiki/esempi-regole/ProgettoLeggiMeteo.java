import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URL;
import java.net.HttpURLConnection;
import java.io.InputStream;
import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;

public class ProgettoLeggiMeteo {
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

        String endpoint =
            "https://api.open-meteo.com/v1/forecast"
            + "?latitude=41.9&longitude=12.5"
            + "&current=temperature_2m&timezone=Europe%2FRome";
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        JsonNode json;
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(15000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/json");
            int status = connection.getResponseCode();
            if (status != 200) {
                throw new IllegalStateException("Servizio meteo: risposta HTTP " + status);
            }
            InputStream input = connection.getInputStream();
            try {
                json = new ObjectMapper().readTree(input);
            } finally {
                input.close();
            }
        } finally {
            connection.disconnect();
        }
        if (json == null) {
            throw new IllegalStateException("Risposta meteo vuota.");
        }
        JsonNode temperature = json.path("current").path("temperature_2m");
        if (!temperature.isNumber()
            || !"°C".equals(json.path("current_units").path("temperature_2m").asText())) {
            throw new IllegalStateException("Risposta meteo priva della temperatura in gradi Celsius.");
        }
        Double value = Double.valueOf(temperature.asDouble());
        if (!Double.isFinite(value.doubleValue())) {
            throw new IllegalStateException("Temperatura non valida.");
        }

        if (!soloTest) {
            item.getItemDTO().getData().put("temperaturaEsterna", value);
            sdk.saveItem(item);
        }
        Map result = new LinkedHashMap();
        result.put("temperaturaEsterna", value);
        result.put("localita", "Roma");
        result.put("soloTest", Boolean.valueOf(soloTest));
        return result;
    }
}