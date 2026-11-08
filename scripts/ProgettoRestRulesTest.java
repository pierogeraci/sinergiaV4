import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bson.types.ObjectId;
import org.codehaus.janino.SimpleCompiler;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;

class ProgettoRestRulesTest {
    static final String WEATHER = "{\"current\":{\"temperature_2m\":22.5},\"current_units\":{\"temperature_2m\":\"°C\"}}";
    static String response;
    static int status, writes, connections, cases;
    static byte[] sent;
    static boolean failSave;
    static Map<String, Object> rules = new HashMap<>();

    public static void main(String[] args) throws Exception {
        URL.setURLStreamHandlerFactory(protocol -> "https".equals(protocol) ? new URLStreamHandler() {
            protected URLConnection openConnection(URL url) {
                if (!List.of("api.open-meteo.com", "httpbin.org").contains(url.getHost())) {
                    throw new AssertionError("Unexpected host");
                }
                connections++;
                return new FakeConnection(url);
            }
        } : null);
        for (String name : List.of("ProgettoLeggiMeteo", "ProgettoInviaDatiRest")) {
            SimpleCompiler compiler = new SimpleCompiler();
            compiler.cook(Files.readString(Path.of("sinergia-wiki/esempi-regole/" + name + ".java")));
            rules.put(name, compiler.getClassLoader().loadClass(name).getDeclaredConstructor().newInstance());
        }
        check("ProgettoLeggiMeteo", true, false, false, true, WEATHER, 200, false, 0, 1);
        check("ProgettoLeggiMeteo", false, true, true, true, WEATHER, 200, false, 1, 1);
        check("ProgettoLeggiMeteo", false, false, true, true, WEATHER, 200, true, 0, 0);
        check("ProgettoLeggiMeteo", false, true, false, true, WEATHER, 200, true, 0, 0);
        check("ProgettoLeggiMeteo", false, true, true, false, WEATHER, 200, true, 0, 0);
        check("ProgettoLeggiMeteo", "true", false, false, true, WEATHER, 200, true, 0, 0);
        check("ProgettoLeggiMeteo", false, true, true, true, WEATHER, 503, true, 0, 1);
        check("ProgettoLeggiMeteo", false, true, true, true, "{}", 200, true, 0, 1);
        check("ProgettoLeggiMeteo", false, true, true, true, WEATHER.replace("°C", "°F"), 200, true, 0, 1);
        check("ProgettoLeggiMeteo", false, true, true, true, "not-json", 200, true, 0, 1);
        check("ProgettoLeggiMeteo", true, false, false, true, "", 200, true, 0, 1);
        check("ProgettoInviaDatiRest", true, false, false, true, "echo", 200, false, 0, 1);
        check("ProgettoInviaDatiRest", false, true, true, true, "echo", 200, false, 1, 1);
        check("ProgettoInviaDatiRest", false, true, false, true, "echo", 200, true, 0, 0);
        check("ProgettoInviaDatiRest", false, false, true, true, "echo", 200, true, 0, 0);
        check("ProgettoInviaDatiRest", false, true, true, false, "echo", 200, true, 0, 0);
        check("ProgettoInviaDatiRest", false, true, true, true, "{}", 200, true, 0, 1);
        check("ProgettoInviaDatiRest", false, true, true, true, "echo", 500, true, 0, 1);
        check("ProgettoInviaDatiRest", false, true, true, true, "bad-json", 200, true, 0, 1);
        failSave = true;
        check("ProgettoLeggiMeteo", false, true, true, true, WEATHER, 200, true, 1, 1);
        check("ProgettoInviaDatiRest", false, true, true, true, "echo", 200, true, 1, 1);
        System.out.println("Janino compilation and " + cases + " offline HTTP/SDK cases: OK");
    }

    static void check(String name, Object mode, boolean withItem, boolean withSdk, boolean persisted,
                      String body, int code, boolean error, int expectedWrites, int expectedConnections) throws Exception {
        response = body; status = code; writes = 0; connections = 0; sent = null;
        Map<String, Object> params = new HashMap<>();
        params.put("soloTest", mode);
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("privateField", "confidential-project-value");
        ItemDTO dto = new ItemDTO(); dto.setData(data);
        Item item = new Item(dto);
        if (persisted) item.setId(new ObjectId());
        if (withItem) params.put("itemList", List.of(item));
        if (withSdk) params.put("sinergiaSDK", java.lang.reflect.Proxy.newProxyInstance(
            SinergiaSDK.class.getClassLoader(), new Class<?>[]{SinergiaSDK.class}, (proxy, method, values) -> {
                if (!method.getName().equals("saveItem") || values[0] != item) {
                    throw new AssertionError("Unexpected SDK call");
                }
                writes++;
                if (failSave) throw new IllegalStateException("Write denied");
                return item;
            }));
        Object rule = rules.get(name);
        boolean failed = false;
        try {
            Map<?, ?> result = (Map<?, ?>) rule.getClass().getMethod("run", Map.class).invoke(rule, params);
            assert result.get("soloTest").equals(mode);
            if (name.equals("ProgettoLeggiMeteo")) assert result.get("temperaturaEsterna").equals(22.5);
            else assert result.get("esitoInvioRest").toString().contains("nessuna email");
        } catch (InvocationTargetException ex) {
            failed = true;
            assert ex.getCause() instanceof Exception : ex.getCause();
        }
        assert failed == error : name + " unexpected outcome";
        assert writes == expectedWrites : name + " unexpected persistence";
        assert connections == expectedConnections : name + " unexpected network activity";
        if (writes > 0) assert data.containsKey(name.equals("ProgettoLeggiMeteo") ? "temperaturaEsterna" : "esitoInvioRest");
        if (sent != null) {
            String json = new String(sent, StandardCharsets.UTF_8);
            assert !json.contains("confidential-project-value") && !json.contains("privateField");
            assert new ObjectMapper().readTree(sent).size() == 3;
        }
        cases++;
    }

    static class FakeConnection extends HttpURLConnection {
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        FakeConnection(URL url) { super(url); }
        public void disconnect() {}
        public boolean usingProxy() { return false; }
        public void connect() {}
        public OutputStream getOutputStream() {
            assert "POST".equals(getRequestMethod()) && getDoOutput();
            assert "application/json; charset=UTF-8".equals(getRequestProperty("Content-Type"));
            return output;
        }
        public int getResponseCode() {
            assert getConnectTimeout() == 8000 && getReadTimeout() == 15000;
            assert !getInstanceFollowRedirects();
            if (url.getHost().equals("api.open-meteo.com")) {
                assert "GET".equals(getRequestMethod());
                assert url.getQuery().contains("current=temperature_2m");
            }
            sent = output.size() == 0 ? null : output.toByteArray();
            return status;
        }
        public InputStream getInputStream() {
            String body = response.equals("echo")
                ? "{\"json\":" + output.toString(StandardCharsets.UTF_8) + "}" : response;
            return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        }
    }
}