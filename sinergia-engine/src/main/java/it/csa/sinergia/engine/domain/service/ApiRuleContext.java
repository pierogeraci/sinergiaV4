package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.IntakeRejectedException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Contesto di una singola esecuzione di regola con uso API: identità verificata dalla chiave di
 * integrazione (tenant, utente, profilo, ruolo, gruppo), file caricato in multipart e file scelto
 * come risposta.
 *
 * <p>Non è esposto alla regola: la regola riceve {@code sinergiaSDK} (interfaccia
 * {@link it.csa.sinergia.engine.application.outputport.SinergiaSDK}) vincolato a questo contesto
 * e filtrato da un'allow-list. Non esiste un parametro con cui la regola possa indicare un'altra
 * identità: ogni operazione usa quella ricevuta alla costruzione. Le operazioni passano dal
 * servizio di acquisizione, che applica Policy/ACE, campi scrivibili e contenuti aggiungibili del
 * profilo di servizio.</p>
 */
public final class ApiRuleContext {

    /** File ricevuto in multipart dalla richiesta corrente. */
    public record UploadedFile(String fileId, String fileName, byte[] content) {}

    private final ExternalIntakeService intake;
    private final String tenantId;
    private final Map<String, Object> userInfo;
    private final Map<String, String> caller;
    private final UploadedFile upload;
    private final long maxDownloadBytes;
    private ExternalIntakeService.DownloadedFile response;

    public ApiRuleContext(ExternalIntakeService intake, String tenantId, Map<String, Object> userInfo,
                          Map<String, String> caller, UploadedFile upload, long maxDownloadBytes) {
        this.intake = intake;
        this.tenantId = tenantId;
        this.userInfo = Collections.unmodifiableMap(new LinkedHashMap<>(userInfo));
        this.caller = Collections.unmodifiableMap(new LinkedHashMap<>(caller));
        this.upload = upload;
        this.maxDownloadBytes = maxDownloadBytes;
    }

    public Map<String, String> getCaller() {
        return caller;
    }

    public Map<String, Object> createItem(String entityName, String keyProperty, Map<String, Object> fields) {
        return intake.create(entityName, keyProperty, fields, tenantId, copyUserInfo());
    }

    public Map<String, Object> attachFile(String fileId, String entityName, String keyProperty, String keyValue,
                                          String contentName, String sizeProperty, String hashProperty,
                                          String hashAlgorithmProperty, String titleProperty) {
        UploadedFile file = requireUpload(fileId);
        return intake.attachFile(entityName, keyProperty, keyValue, contentName, titleProperty,
                new ExternalIntakeService.FileExpectation(sizeProperty, hashProperty, hashAlgorithmProperty),
                file.fileName(), file.content(), tenantId, copyUserInfo());
    }

    public Map<String, Object> readItem(String entityName, String keyProperty, String keyValue, String contentName) {
        return intake.read(entityName, keyProperty, keyValue, contentName, tenantId, copyUserInfo());
    }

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

    public String getUploadedFileName(String fileId) {
        return requireUpload(fileId).fileName();
    }

    public long getUploadedFileSize(String fileId) {
        return requireUpload(fileId).content().length;
    }

    /** File scelto con {@link #downloadFile}, oppure null. Letto dall'engine a fine esecuzione. */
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
