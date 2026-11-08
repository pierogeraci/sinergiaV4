import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Method;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.time.Instant;
import org.codehaus.janino.SimpleCompiler;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;

class ValidaDateProgettoRuleTest {
    public static void main(String[] args) throws Exception {
        SimpleCompiler compiler = new SimpleCompiler();
        compiler.cook(Files.readString(Path.of("sinergia-wiki/esempi-regole/ValidaDateProgetto.java")));
        Object rule = compiler.getClassLoader().loadClass("ValidaDateProgetto").getDeclaredConstructor().newInstance();
        Method run = rule.getClass().getMethod("run", Map.class);
        check(rule, run, "2026-10-04", "2026-10-05", 0);
        check(rule, run, "2026-10-04", "2026-10-04", 1);
        check(rule, run, "2026-10-05", "2026-10-04", 1);
        check(rule, run, null, "2026-10-04", 0);
        check(rule, run, "2026-10-04", null, 0);
        check(rule, run, null, null, 0);
        check(rule, run, "  ", "2026-10-04", 0);
        check(rule, run, "2026-10-04T00:00:00.000Z", "2026-10-05T00:00:00.000Z", 0);
        check(rule, run, "2026-10-04T00:00:00.000Z", "2026-10-04T00:00:00.000Z", 1);
        check(rule, run, "2026-10-04T10:00:00+02:00", "2026-10-04T09:00:00Z", 0);
        check(rule, run, "2026-02-30", "2026-03-01", 1);
        check(rule, run, "bad-date", "2026-10-05", 1);
        check(rule, run, Date.from(Instant.parse("2026-10-04T00:00:00Z")),
              Date.from(Instant.parse("2026-10-05T00:00:00Z")), 0);
        System.out.println("Janino compilation and 13 validation cases: OK");
    }

    private static void check(Object rule, Method run, Object start, Object end, int expected) throws Exception {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("dataInizio", start);
        data.put("dataFine", end);
        ItemDTO dto = new ItemDTO();
        dto.setData(data);
        Item item = new Item(dto);
        List<?> messages = (List<?>) run.invoke(rule, Map.of("itemList", List.of(item)));
        if (messages.size() != expected) {
            throw new AssertionError("Unexpected result: " + start + " / " + end + ": " + messages);
        }
        for (Object message : messages) {
            if (!(message instanceof String) || ((String) message).trim().isEmpty()) {
                throw new AssertionError("Invalid validation response");
            }
        }
    }
}