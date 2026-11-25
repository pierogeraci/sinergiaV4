import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Regola di azione "InviaDocumentoPush": invia il documento corrente (metadati + file allegato)
 * al servizio esterno di conservazione, in due passi:
 *   1. POST  {base}/api/login            -> token
 *   2. PUT   {base}/api/v2/pushDocument  -> multipart: "data" (JSON) + "listaFiles" (file)
 *
 * Configurazione: URL, utente, password, specificaContratto e codiceProduttore sono costanti
 * in testa alla classe (valori dell'esempio del servizio).
 *
 * Metadati: le proprieta' valorizzate dell'entita' "document" sono tradotte nelle chiavi del
 * servizio tramite la tabella "mapping" nel codice; impronta, algoritmo, nome e formato del file
 * sono completati dal file allegato se mancano. Il file e' l'unico allegato del documento (contenuto asset).
 */
public class InviaDocumentoPush {

    // Dati del servizio di conservazione, valorizzati come nell'esempio.
    private static final String BASE_URL = "http://192.168.9.199:9301";
    private static final String USERNAME = "ws@mimit";
    private static final String PASSWORD = "123456789";
    private static final String SPECIFICA_CONTRATTO = "TRT_MIT_001_001";
    private static final String CODICE_PRODUTTORE = "TRT_MIT";

    private static final int TIMEOUT_CONNECT = 10000;
    private static final int TIMEOUT_READ = 60000;

    private Logger logger;
    private String logId = "-";

    /** Ogni riga di log e' prefissata con [InviaDocumentoPush <itemId>] per poterla filtrare. */
    private void log(String message) {
        if (logger != null) {
            logger.info("[InviaDocumentoPush " + logId + "] " + message);
        }
    }

    private void logError(String message) {
        if (logger != null) {
            logger.error("[InviaDocumentoPush " + logId + "] " + message);
        }
    }

    public Object run(Map parameters) throws Exception {
        if (parameters != null && parameters.get("logger") instanceof Logger) {
            logger = (Logger) parameters.get("logger");
        }
        try {
            return execute(parameters);
        } catch (Exception ex) {
            logError("ERRORE: " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            // L'errore non viene rilanciato: l'engine non risponde 500 e il Client non si blocca.
            // L'utente vede il messaggio (stesso formato dell'esito positivo) e il dettaglio e' nel log.
            String testo = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            Map messaggio = new LinkedHashMap();
            messaggio.put("it", "Invio al servizio di conservazione non riuscito: " + testo);
            messaggio.put("en", "Submission to the preservation service failed: " + testo);
            Map errore = new LinkedHashMap();
            errore.put("esito", "Errore");
            errore.put("errore", testo);
            errore.put("messageMultilingual", messaggio);
            errore.put("messageType", "error");
            return errore;
        }
    }

    /** Messaggio leggibile dalla risposta di errore del servizio (resultDescription e errorCause). */
    private String describeFailure(String body) {
        try {
            JsonNode resp = new ObjectMapper().readTree(body);
            String d = resp.path("resultDescription").asText("");
            String c = resp.path("responseList").path(0).path("errorCause").asText("");
            if (c.length() > 0 && d.length() > 0) {
                return d + " - " + c;
            }
            if (c.length() > 0 || d.length() > 0) {
                return c.length() > 0 ? c : d;
            }
        } catch (Exception ignore) {
            // corpo non JSON: si usa il testo grezzo
        }
        return abbreviate(body);
    }

    private Object execute(Map parameters) throws Exception {
        if (parameters == null) {
            throw new IllegalArgumentException("Parametri della regola mancanti.");
        }
        Object rawItems = parameters.get("itemList");
        if (!(rawItems instanceof List) || ((List) rawItems).size() != 1
                || !(((List) rawItems).get(0) instanceof Item)) {
            throw new IllegalArgumentException("L'azione richiede un solo documento.");
        }
        Item item = (Item) ((List) rawItems).get(0);
        Object rawSdk = parameters.get("sinergiaSDK");
        if (!(rawSdk instanceof SinergiaSDK)) {
            throw new IllegalStateException("sinergiaSDK non disponibile nel contesto.");
        }
        SinergiaSDK sdk = (SinergiaSDK) rawSdk;
        if (item.getId() == null) {
            throw new IllegalStateException("Salva prima il documento, poi esegui questa azione.");
        }

        String base = BASE_URL;
        String username = USERNAME;
        String password = PASSWORD;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }

        logId = item.getId().toHexString();
        log("Avvio invio al servizio " + base);

        Map data = item.getItemDTO().getData();
        String entityName = item.getItemDTO().getEntityName();
        if ((entityName == null || entityName.length() == 0) && data != null) {
            entityName = text(data.get("entityName"));
        }
        // Gli item di un'entita' stanno nella collection <entita'>Instances.
        String collectionName = entityName.endsWith("Instances") ? entityName : entityName + "Instances";
        Map asset = findSingleAsset(data);
        if (asset == null) {
            // L'item dell'azione puo' non portare gli asset: ricarico il documento persistito.
            log("File non presente nei dati dell'azione: ricarico il documento da " + collectionName);
            Item stored = sdk.getItemById(item.getId().toHexString(), collectionName, parameters);
            if (stored != null && stored.getItemDTO() != null) {
                data = stored.getItemDTO().getData();
                asset = findSingleAsset(data);
            }
        }
        if (asset == null) {
            throw new IllegalStateException("Il documento non ha nessun file allegato.");
        }

        Object fileId = asset.get("jcrUUID") != null ? asset.get("jcrUUID") : asset.get("itemId");
        Map resources = asset.get("resources") instanceof Map ? (Map) asset.get("resources") : new LinkedHashMap();
        byte[] content = sdk.getFileContent(String.valueOf(fileId), "", parameters);
        if (content == null || content.length == 0) {
            throw new IllegalStateException("Il file allegato e' vuoto.");
        }

        String extension = text(resources.get("fileExtension"));
        if (extension.startsWith(".")) {
            extension = extension.substring(1);
        }
        String fileName = text(resources.get("originalFilename"));
        if (fileName.length() == 0) {
            fileName = "documento" + (extension.length() > 0 ? "." + extension : "");
        }
        if (extension.length() == 0 && fileName.lastIndexOf('.') > 0) {
            extension = fileName.substring(fileName.lastIndexOf('.') + 1);
        }
        // Il mimeType salvato puo' essere incompleto (es. "application"): in quel caso lo
        // ricavo dall'estensione.
        String contentType = text(resources.get("mimeType"));
        if (contentType.indexOf('/') < 0) {
            contentType = mimeOf(extension);
        }
        String hash = hex(MessageDigest.getInstance("SHA-256").digest(content));
        log("File allegato: id=" + fileId + ", nome=" + fileName + ", byte=" + content.length
                + ", contentType=" + contentType + ", sha256=" + hash);

        // Metadati dal documento: proprieta' dell'entita' "document" -> chiavi del servizio.
        // Solo le proprieta' valorizzate vengono inviate; per cambiare la corrispondenza basta
        // modificare questa tabella (chiave documento, chiave servizio).
        String[][] mapping = new String[][] {
            {"id_documento", "Document.IdDoc.Identificativo"},
            {"tipo_documento", "Document.TipologiaDocumentale"},
            {"nome_file", "Document.NomeDelDocumento"},
            {"protocollo_tipo", "Document.DatiDiRegistrazione.TipologiaDiFlusso"},
            {"protocollo_data_documento", "Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.DataRegistrazioneDocumento"},
            {"protocollo_timbro", "Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.NumeroRegistrazioneDocumento"},
            {"protocollo_oggetto", "Document.ChiaveDescrittiva.Oggetto"},
            {"intestatario_cognome", "Document.Soggetti.Ruolo.Assegnatario.AS.Cognome"},
            {"intestatario_nome", "Document.Soggetti.Ruolo.Assegnatario.AS.Nome"},
            {"intestatario_codice_fiscale", "Document.Soggetti.Ruolo.Assegnatario.AS.CodiceFiscale"},
            {"intestatario_email", "Document.Soggetti.Ruolo.Assegnatario.AS.IndirizziDigitaliDiRiferimento"},
            {"firmato", "Document.Verifica.FirmatoDigitalmente"},
            {"id_pratica", "Document.Agg.TipoAgg.IdAggregazione"},
            {"procedura", "Document.Procedura"},
            {"nome_processo", "Document.Processo"}
        };
        Map meta = new LinkedHashMap();
        for (int i = 0; i < mapping.length; i++) {
            Object v = data.get(mapping[i][0]);
            if (v instanceof String || v instanceof Number || v instanceof Boolean) {
                String sv = String.valueOf(v).trim();
                if (sv.length() > 0) {
                    meta.put(mapping[i][1], sv);
                }
            }
        }
        if (meta.containsKey("Document.Agg.TipoAgg.IdAggregazione")) {
            meta.put("Document.Agg.TipoAgg.TipoAggregazione", "Fascicolo");
        }
        // Proprieta' gia' nel formato del servizio (Document.*): inoltrate cosi' come sono.
        Iterator it = data.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry e = (Map.Entry) it.next();
            String key = String.valueOf(e.getKey());
            Object v = e.getValue();
            if (key.startsWith("Document.") && v != null
                    && (v instanceof String || v instanceof Number || v instanceof Boolean)
                    && String.valueOf(v).length() > 0) {
                meta.put(key, String.valueOf(v));
            }
        }
        String documentId = text(meta.get("Document.IdDoc.Identificativo"));
        if (documentId.length() == 0) {
            documentId = UUID.randomUUID().toString();
        }
        putIfAbsent(meta, "Document.IdDoc.Identificativo", documentId);
        putIfAbsent(meta, "Document.IdDoc.ImprontaCrittograficaDelDocumento.Impronta",
                Base64.getEncoder().encodeToString(hash.getBytes(StandardCharsets.UTF_8)));
        putIfAbsent(meta, "Document.IdDoc.ImprontaCrittograficaDelDocumento.Algoritmo", "SHA-256");
        putIfAbsent(meta, "Document.NomeDelDocumento", fileName);
        putIfAbsent(meta, "Document.IdentificativoDelFormato.Formato", extension);

        // Campi obbligatori dello schema del servizio (TRT_MIT_001_001): se il documento non li
        // valorizza si usa il default. L'ordine e' quello dell'esempio del servizio, perche'
        // lo schema XML li valida in sequenza. Per cambiare un default basta modificare questa
        // tabella (chiave servizio, valore predefinito).
        String oggi = new SimpleDateFormat("dd/MM/yyyy").format(new Date());
        String[][] obbligatori = new String[][] {
            {"Document.IdDoc.ImprontaCrittograficaDelDocumento.Impronta", text(meta.get("Document.IdDoc.ImprontaCrittograficaDelDocumento.Impronta"))},
            {"Document.IdDoc.ImprontaCrittograficaDelDocumento.Algoritmo", "SHA-256"},
            {"Document.IdDoc.Identificativo", documentId},
            {"Document.ModalitaDiFormazione", "c"},
            {"Document.TipologiaDocumentale", "N.D."},
            {"Document.DatiDiRegistrazione.TipologiaDiFlusso", "I"},
            {"Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.TipoRegistro", "Repertorio_Registro"},
            {"Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.DataRegistrazioneDocumento", oggi},
            {"Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.NumeroRegistrazioneDocumento", documentId},
            {"Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.CodiceRegistro", "m_svec"},
            {"Document.Soggetti.Ruolo.Assegnatario.TipoRuolo", "Assegnatario"},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.Cognome", "N.D."},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.Nome", "N.D."},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.CodiceFiscale", "N.D."},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.DenominazioneOrganizzazione", "MIMIT"},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.DenominazioneUfficio", "N.D."},
            {"Document.Soggetti.Ruolo.Assegnatario.AS.IndirizziDigitaliDiRiferimento", "N.D."},
            {"Document.Soggetti.Ruolo.SoggettoCheEffettuaLaRegistrazione.TipoRuolo", "Soggetto Che Effettua La Registrazione"},
            {"Document.Soggetti.Ruolo.SoggettoCheEffettuaLaRegistrazione.PG.DenominazioneOrganizzazione", "MIMIT"},
            {"Document.ChiaveDescrittiva.Oggetto", fileName},
            {"Document.Allegati.NumeroAllegati", "0"},
            {"Document.Classificazione.IndiceDiClassificazione", "N.D."},
            {"Document.Classificazione.Descrizione", "N.D."},
            {"Document.Riservato", "false"},
            {"Document.IdentificativoDelFormato.Formato", extension},
            {"Document.IdentificativoDelFormato.ProdottoSoftware.NomeProdotto", "Sinergi@"},
            {"Document.IdentificativoDelFormato.ProdottoSoftware.VersioneProdotto", "1"},
            {"Document.IdentificativoDelFormato.ProdottoSoftware.Produttore", "CSA"},
            {"Document.Verifica.FirmatoDigitalmente", "false"},
            {"Document.Verifica.SigillatoElettronicamente", "false"},
            {"Document.Verifica.MarcaturaTemporale", "false"},
            {"Document.Verifica.ConformitaCopieImmagineSuSupportoInformatico", "false"},
            {"Document.Agg.TipoAgg.TipoAggregazione", "Fascicolo"},
            {"Document.Agg.TipoAgg.IdAggregazione", "N.D."},
            {"Document.NomeDelDocumento", fileName},
            {"Document.VersioneDelDocumento", "1.0"},
            {"Document.Procedura", "N.D."},
            {"Document.Processo", "N.D."}
        };
        Map ordinati = new LinkedHashMap();
        for (int i = 0; i < obbligatori.length; i++) {
            String k = obbligatori[i][0];
            String v = text(meta.get(k));
            ordinati.put(k, v.length() > 0 ? v : obbligatori[i][1]);
        }
        // I campi booleani dello schema accettano solo true/false: "si", "no", "1", "0"... vengono ricondotti.
        String[] booleani = new String[] {
            "Document.Riservato",
            "Document.Verifica.FirmatoDigitalmente",
            "Document.Verifica.SigillatoElettronicamente",
            "Document.Verifica.MarcaturaTemporale",
            "Document.Verifica.ConformitaCopieImmagineSuSupportoInformatico"
        };
        for (int i = 0; i < booleani.length; i++) {
            String b = text(ordinati.get(booleani[i])).toLowerCase();
            boolean vero = b.equals("true") || b.equals("si") || b.equals("sì") || b.equals("s")
                    || b.equals("yes") || b.equals("y") || b.equals("1") || b.equals("vero");
            ordinati.put(booleani[i], vero ? "true" : "false");
        }

        // La data di registrazione deve essere solo una data (come nell'esempio: dd/MM/yyyy):
        // un valore con ora o fuso (es. 2026-11-24T17:48:27+01:00) viene ridotto alla sola data.
        String chiaveData = "Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.DataRegistrazioneDocumento";
        String dataReg = text(ordinati.get(chiaveData));
        if (dataReg.length() >= 10 && dataReg.charAt(4) == '-' && dataReg.charAt(7) == '-') {
            dataReg = dataReg.substring(8, 10) + "/" + dataReg.substring(5, 7) + "/" + dataReg.substring(0, 4);
        } else if (dataReg.length() > 10 && dataReg.charAt(2) == '/' && dataReg.charAt(5) == '/') {
            dataReg = dataReg.substring(0, 10);
        }
        ordinati.put(chiaveData, dataReg);

        // TipologiaDiFlusso ammette solo E (entrata), U (uscita), I (interno): altri valori
        // del documento vengono ricondotti a uno di questi, altrimenti si usa I.
        String flusso = text(ordinati.get("Document.DatiDiRegistrazione.TipologiaDiFlusso")).toUpperCase();
        if (flusso.equals("E") || flusso.equals("R") || flusso.startsWith("ENTR") || flusso.startsWith("RIC")) {
            flusso = "E";
        } else if (flusso.equals("U") || flusso.equals("P") || flusso.startsWith("USC") || flusso.startsWith("PART")) {
            flusso = "U";
        } else {
            flusso = "I";
        }
        ordinati.put("Document.DatiDiRegistrazione.TipologiaDiFlusso", flusso);
        // Eventuali altri metadati del documento, dopo quelli obbligatori.
        Iterator extra = meta.entrySet().iterator();
        while (extra.hasNext()) {
            Map.Entry x = (Map.Entry) extra.next();
            if (!ordinati.containsKey(x.getKey())) {
                ordinati.put(x.getKey(), x.getValue());
            }
        }
        meta = ordinati;

        String specifica = SPECIFICA_CONTRATTO;
        String produttore = CODICE_PRODUTTORE;
        String group = pick(null, data.get("documentGroup"));

        Map docFile = new LinkedHashMap();
        docFile.put("documentId", documentId);
        docFile.put("fileExtension", extension);
        docFile.put("contentType", contentType);
        docFile.put("fileName", fileName);
        docFile.put("hash", hash);
        docFile.put("specificaContratto", specifica);
        docFile.put("listaMetadati", meta);
        List docFiles = new ArrayList();
        docFiles.add(docFile);

        Map payload = new LinkedHashMap();
        payload.put("creationDate", new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date()));
        payload.put("documentGroup", group.length() > 0 ? group : "Document");
        payload.put("specificaContratto", specifica);
        payload.put("codiceProduttore", produttore);
        payload.put("documentFiles", docFiles);

        ObjectMapper mapper = new ObjectMapper();

        byte[] dataJson = mapper.writeValueAsBytes(payload);
        log("Metadati inviati (" + meta.size() + "), JSON data: " + new String(dataJson, StandardCharsets.UTF_8));

        // Passo 1: login.
        Map credentials = new LinkedHashMap();
        credentials.put("username", username);
        credentials.put("password", password);
        log("Login: POST " + base + "/api/login utente=" + username);
        Map login = call("POST", base + "/api/login", "application/json",
                mapper.writeValueAsBytes(credentials), null);
        String loginBody = (String) login.get("body");
        if (status(login) < 200 || status(login) > 299) {
            throw new IllegalStateException("login non riuscito, HTTP " + status(login)
                    + " - " + describeFailure(loginBody));
        }
        String token = extractToken(mapper, loginBody);
        // Il token non va mai nei log per intero.
        String maskedToken = token.length() > 6 ? token.substring(0, 6) + "***" : "***";
        log("Login: risposta HTTP " + status(login) + " " + abbreviate(loginBody.replace(token, maskedToken)));

        // Passo 2: pushDocument (multipart).
        String boundary = "----sinergia" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        part(out, boundary, "data", null, "application/json; charset=UTF-8", dataJson);
        part(out, boundary, "listaFiles", fileName, contentType, content);
        out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        log("pushDocument: PUT " + base + "/api/v2/pushDocument (multipart " + out.size()
                + " byte, file " + fileName + ")");
        Map push = call("PUT", base + "/api/v2/pushDocument", "multipart/form-data; boundary=" + boundary,
                out.toByteArray(), "Bearer " + token);
        String pushBody = (String) push.get("body");
        log("pushDocument: risposta HTTP " + status(push) + " " + abbreviate(pushBody));
        if (status(push) < 200 || status(push) > 299) {
            throw new IllegalStateException("HTTP " + status(push) + " - " + describeFailure(pushBody));
        }
        log("Invio completato");

        Map result = new LinkedHashMap();
        result.put("esito", "Documento inviato (HTTP " + status(push) + ")");
        result.put("documentId", documentId);
        result.put("fileName", fileName);
        result.put("hash", hash);
        result.put("httpStatus", Integer.valueOf(status(push)));
        result.put("rispostaServizio", pushBody);

        // Messaggio per l'utente: stato del pacchetto (pdvStatus) e stato del documento (status).
        String pdvStatus = "";
        String docStatus = "";
        try {
            JsonNode resp = mapper.readTree(pushBody);
            pdvStatus = resp.path("pdvStatus").asText("");
            docStatus = resp.path("responseList").path(0).path("status").asText("");
        } catch (Exception ex) {
            logError("Risposta del servizio non leggibile per il messaggio: " + ex.getMessage());
        }
        String testo = pdvStatus.length() > 0 ? pdvStatus : "Inviato";
        if (docStatus.length() > 0 && !docStatus.equals(pdvStatus)) {
            testo = testo + " - " + docStatus;
        }
        Map messaggio = new LinkedHashMap();
        messaggio.put("it", "Conservazione: " + testo);
        messaggio.put("en", "Preservation: " + testo);
        result.put("messageMultilingual", messaggio);
        result.put("messageType", "done");
        return result;
    }

    private Map call(String method, String url, String contentType, byte[] body, String authorization)
            throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        Map r = new LinkedHashMap();
        int status;
        String respBody = "";
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(TIMEOUT_CONNECT);
            c.setReadTimeout(TIMEOUT_READ);
            c.setInstanceFollowRedirects(false);
            c.setDoOutput(true);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Content-Type", contentType);
            if (authorization != null) {
                c.setRequestProperty("Authorization", authorization);
            }
            // Streaming solo per corpi grandi (il file): evita una copia in memoria, ma in quella
            // modalita' Java non restituisce il corpo delle risposte 401.
            if (body.length > 65536) {
                c.setFixedLengthStreamingMode(body.length);
            }
            OutputStream o = c.getOutputStream();
            try {
                o.write(body);
            } finally {
                o.close();
            }
            status = c.getResponseCode();
            r.put("status", Integer.valueOf(status));
            InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
            if (in != null) {
                try {
                    ByteArrayOutputStream buf = new ByteArrayOutputStream();
                    byte[] chunk = new byte[8192];
                    int n;
                    while ((n = in.read(chunk)) > 0) {
                        buf.write(chunk, 0, n);
                    }
                    respBody = new String(buf.toByteArray(), StandardCharsets.UTF_8);
                } finally {
                    in.close();
                }
            }
        } finally {
            c.disconnect();
        }
        if (respBody.length() == 0 && status >= 400) {
            respBody = "(corpo della risposta non disponibile)";
        }
        r.put("body", respBody);
        return r;
    }

    private int status(Map r) {
        return ((Integer) r.get("status")).intValue();
    }

    private void part(ByteArrayOutputStream out, String boundary, String name, String filename,
            String contentType, byte[] content) throws Exception {
        String head = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\""
                + (filename != null ? "; filename=\"" + filename.replace("\"", "_").replace("\r", "").replace("\n", "") + "\"" : "")
                + "\r\nContent-Type: " + contentType + "\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.UTF_8));
        out.write(content);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private String extractToken(ObjectMapper mapper, String body) throws Exception {
        String[] names = new String[] {"token", "accessToken", "access_token", "jwt", "bearerToken", "id_token"};
        JsonNode root = mapper.readTree(body);
        if (root != null) {
            for (int i = 0; i < names.length; i++) {
                JsonNode n = root.path(names[i]);
                if (n.isTextual() && n.asText().length() > 0) {
                    return n.asText();
                }
                n = root.path("data").path(names[i]);
                if (n.isTextual() && n.asText().length() > 0) {
                    return n.asText();
                }
            }
            if (root.isTextual() && root.asText().length() > 0) {
                return root.asText();
            }
        }
        throw new IllegalStateException("Il login non ha restituito un token riconoscibile.");
    }

    /** Unico allegato del documento: zero o piu' di uno non sono ammessi (nessuna scelta implicita). */
    private Map findSingleAsset(Map data) {
        Object fa = data == null ? null : data.get("sinergiaFileAsset");
        if (!(fa instanceof Map)) {
            return null;
        }
        List found = new ArrayList();
        Iterator groups = ((Map) fa).values().iterator();
        while (groups.hasNext()) {
            Object g = groups.next();
            if (!(g instanceof Map) || !(((Map) g).get("assetList") instanceof List)) {
                continue;
            }
            Iterator rows = ((List) ((Map) g).get("assetList")).iterator();
            while (rows.hasNext()) {
                Object row = rows.next();
                if (row instanceof Map && ((Map) row).get("resources") instanceof Map
                        && (((Map) row).get("jcrUUID") != null || ((Map) row).get("itemId") != null)) {
                    found.add(row);
                }
            }
        }
        if (found.size() > 1) {
            throw new IllegalStateException("Il documento ha " + found.size()
                    + " file allegati: l'invio ne richiede uno solo.");
        }
        return found.isEmpty() ? null : (Map) found.get(0);
    }

    private String mimeOf(String extension) {
        String e = extension.toLowerCase();
        if (e.equals("pdf")) return "application/pdf";
        if (e.equals("xml")) return "application/xml";
        if (e.equals("json")) return "application/json";
        if (e.equals("txt")) return "text/plain";
        if (e.equals("png")) return "image/png";
        if (e.equals("jpg") || e.equals("jpeg")) return "image/jpeg";
        if (e.equals("tif") || e.equals("tiff")) return "image/tiff";
        if (e.equals("p7m")) return "application/pkcs7-mime";
        if (e.equals("doc")) return "application/msword";
        if (e.equals("docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (e.equals("xls")) return "application/vnd.ms-excel";
        if (e.equals("xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (e.equals("eml")) return "message/rfc822";
        return "application/octet-stream";
    }

    private void putIfAbsent(Map m, String key, String value) {
        if (!m.containsKey(key) && value != null && value.length() > 0) {
            m.put(key, value);
        }
    }

    private String required(String name) {
        String v = System.getenv(name);
        if (v == null || v.trim().length() == 0) {
            throw new IllegalStateException("Configurazione mancante: variabile d'ambiente " + name);
        }
        return v.trim();
    }

    private String pick(String first, Object second) {
        if (first != null && first.trim().length() > 0) {
            return first.trim();
        }
        return text(second);
    }

    private String text(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xff;
            sb.append("0123456789abcdef".charAt(v >> 4)).append("0123456789abcdef".charAt(v & 15));
        }
        return sb.toString();
    }

    private String abbreviate(String s) {
        return s == null ? "" : (s.length() > 4000 ? s.substring(0, 4000) + "..." : s);
    }
}
