import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

public class TestRunnerInviaDocumentoPush {
    public Object run(Map parameters) throws Exception {
        try { return doRun(parameters); } catch (Throwable t) {
            Throwable c = t; StringBuilder sb = new StringBuilder();
            while (c != null) { sb.append(c.getClass().getName()).append(": ").append(c.getMessage()).append(" | "); c = c.getCause(); }
            Map err = new HashMap(); err.put("errore", sb.toString()); return err; }
    }

    private Object doRun(Map parameters) throws Exception {
        SinergiaSDK sdk = (SinergiaSDK) parameters.get("sinergiaSDK");
        String itemId = (String) parameters.get("itemId");
        Item item = sdk.getItemById(itemId, "documentInstances", parameters);
        if (Boolean.TRUE.equals(parameters.get("stripAssets"))) {
            item.getItemDTO().getData().remove("sinergiaFileAsset");
        }
        List items = new ArrayList();
        items.add(item);
        Map p = new HashMap();
        p.put("itemList", items);
        p.put("tenantId", parameters.get("tenantId"));
        p.put("sinergiaSDK", sdk);
        // Logger dedicato: scrive nel log dell'engine e in piu' cattura le righe per restituirle.
        ch.qos.logback.classic.Logger lg = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger("collaudo.InviaDocumentoPush");
        lg.setLevel(Level.INFO);
        ListAppender capture = new ListAppender();
        capture.start();
        lg.addAppender(capture);
        p.put("logger", lg);
        Map out = new HashMap();
        try {
            out.put("risultato", sdk.executeRule("InviaDocumentoPushTest", p));
        } catch (Throwable t) {
            out.put("errore", String.valueOf(t.getCause() != null ? t.getCause() : t));
        } finally {
            lg.detachAppender(capture);
        }
        List righe = new ArrayList();
        for (int i = 0; i < capture.list.size(); i++) {
            ILoggingEvent ev = (ILoggingEvent) capture.list.get(i);
            righe.add(ev.getLevel() + " " + ev.getFormattedMessage());
        }
        out.put("log", righe);
        return out;
    }
}
