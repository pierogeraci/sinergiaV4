package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SDK delle regole con uso API, creato per una sola richiesta di sinergia-api e legato all'identità
 * verificata dalla chiave di integrazione (tenant, utente, profilo, ruolo, gruppo).
 *
 * <p>Non esiste un parametro con cui la regola possa indicare un'altra identità: ogni operazione usa
 * quella ricevuta alla costruzione. Le operazioni sono quelle del servizio di acquisizione già
 * collaudato, che applica Policy/ACE, campi scrivibili e contenuti aggiungibili del profilo: una
 * regola scritta male non può superare i permessi del profilo di servizio. Le altre funzioni
 * dell'SDK generico (ricerche senza ACE, cancellazioni, segnali, mail…) non sono raggiungibili.</p>
 *
 * <p>I file non transitano nei parametri della regola: il file caricato in multipart è identificato
 * dal suo {@code fileId}; il file da restituire si sceglie con {@link #downloadFile}.</p>
 */
public final class SinergiaApiSDK {

    /** File ricevuto in multipart dalla richiesta corrente. */
    public record UploadedFile(String fileId, String fileName, byte[] content) {}

    private final ExternalIntakeService intake;
    private final String tenantId;
    private final Map<String, Object> userInfo;
    private final Map<String, String> caller;
    private final UploadedFile upload;
    private final long maxDownloadBytes;
    private ExternalIntakeService.DownloadedFile response;

    public SinergiaApiSDK(ExternalIntakeService intake, String tenantId, Map<String, Object> userInfo,
                          Map<String, String> caller, UploadedFile upload, long maxDownloadBytes) {
        this.intake = intake;
        this.tenantId = tenantId;
        this.userInfo = Collections.unmodifiableMap(new LinkedHashMap<>(userInfo));
        this.caller = Collections.unmodifiableMap(new LinkedHashMap<>(caller));
        this.upload = upload;
        this.maxDownloadBytes = maxDownloadBytes;
    }

    /** Identità del chiamante (tenant, username, profilo): solo lettura. */
    public Map<String, String> getCaller() {
        return caller;
    }

    /**
     * Crea un item con la bozza e il Salva standard del Client. {@code fields}: chiavi = nomi delle
     * proprietà dell'entità; le chiavi sconosciute vengono scartate e restituite in
     * {@code discardedKeys}. Duplicati della chiave esterna {@code keyProperty} = 409.
     */
    public Map<String, Object> createItem(String entityName, String keyProperty, Map<String, Object> fields) {
        return intake.create(entityName, keyProperty, fields, tenantId, copyUserInfo());
    }

    /**
     * Aggiunge al contenuto {@code contentName} dell'item il file caricato con questa richiesta.
     * Dimensione e impronta del file devono coincidere con le proprietà dell'item indicate.
     *
     * @param fileId id ricevuto nel parametro {@code fileId} della regola
     * @param titleProperty proprietà facoltativa usata come titolo dell'allegato (null = nessuna)
     */
    public Map<String, Object> attachFile(String fileId, String entityName, String keyProperty, String keyValue,
                                          String contentName, String sizeProperty, String hashProperty,
                                          String hashAlgorithmProperty, String titleProperty) {
        UploadedFile file = requireUpload(fileId);
        return intake.attachFile(entityName, keyProperty, keyValue, contentName, titleProperty,
                new ExternalIntakeService.FileExpectation(sizeProperty, hashProperty, hashAlgorithmProperty),
                file.fileName(), file.content(), tenantId, copyUserInfo());
    }

    /** Metadati visibili al profilo e allegati del contenuto. Item non visibile = 404. */
    public Map<String, Object> readItem(String entityName, String keyProperty, String keyValue, String contentName) {
        return intake.read(entityName, keyProperty, keyValue, contentName, tenantId, copyUserInfo());
    }

    /**
     * Sceglie come risposta della chiamata l'ultima versione dell'allegato {@code assetId}: se la
     * regola termina con uno stato 2xx, sinergia-api restituisce il file binario invece del JSON.
     *
     * @return nome e dimensione del file
     */
    public Map<String, Object> downloadFile(String entityName, String keyProperty, String keyValue,
                                            String contentName, String assetId) {
        ExternalIntakeService.DownloadedFile file = intake.download(entityName, keyProperty, keyValue, contentName,
                assetId, maxDownloadBytes, tenantId, copyUserInfo());
        response = file;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fileName", file.fileName());
        result.put("size", file.content().length);
        return result;
    }

    /** Nome originale del file caricato con questa richiesta. */
    public String getUploadedFileName(String fileId) {
        return requireUpload(fileId).fileName();
    }

    /** Dimensione in byte del file caricato con questa richiesta. */
    public long getUploadedFileSize(String fileId) {
        return requireUpload(fileId).content().length;
    }

    /** File scelto con {@link #downloadFile}, oppure null. Uso interno dell'engine. */
    public ExternalIntakeService.DownloadedFile responseFile() {
        return response;
    }

    private UploadedFile requireUpload(String fileId) {
        if (upload == null || fileId == null || !upload.fileId().equals(fileId)) {
            throw new IntakeRejectedException(400, "FILE_REQUIRED");
        }
        return upload;
    }

    /** Il servizio di acquisizione riceve sempre una copia: nessuna modifica torna nell'identità. */
    private Map<String, Object> copyUserInfo() {
        return new LinkedHashMap<>(userInfo);
    }
}
