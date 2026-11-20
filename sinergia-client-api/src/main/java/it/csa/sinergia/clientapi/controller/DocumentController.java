package it.csa.sinergia.clientapi.controller;

import it.csa.sinergia.clientapi.config.ClientApiProperties;
import it.csa.sinergia.clientapi.engine.EngineIntakeClient;
import it.csa.sinergia.clientapi.security.ApiAccessFailure;
import it.csa.sinergia.clientapi.security.CallerIdentity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Contratto esterno:
 * <ul>
 *   <li>{@code POST /v1/documents/} — JSON con chiavi uguali ai nomi delle proprietà del documento;
 *   le altre chiavi vengono scartate e riportate nell'esito. Se l'identificativo esiste già: 409.
 *   Il documento viene salvato e il workflow avviato; se l'avvio fallisce il documento resta e
 *   l'esito è {@code CREATED_WITHOUT_WORKFLOW}.</li>
 *   <li>{@code POST /v1/documents/file/} — multipart con {@code id_documento} e {@code file}; il
 *   file deve corrispondere a dimensione e impronta registrate sul documento.</li>
 * </ul>
 */
@RestController
public class DocumentController {

    public static final String DOCUMENT_ID_PART = "id_documento";
    public static final String FILE_PART = "file";

    private final EngineIntakeClient engine;
    private final ClientApiProperties.Limits limits;

    public DocumentController(EngineIntakeClient engine, ClientApiProperties properties) {
        this.engine = engine;
        this.limits = properties.getLimits();
    }

    @PostMapping(value = {"/v1/documents/", "/v1/documents"}, consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> create(@RequestAttribute(CallerIdentity.ATTRIBUTE) CallerIdentity identity,
                                                      @RequestBody Object payload) {
        if (!(payload instanceof Map)) throw new ApiAccessFailure(400, "JSON_OBJECT_REQUIRED");
        @SuppressWarnings("unchecked")
        Map<String, Object> document = (Map<String, Object>) payload;
        return engine.createDocument(identity, document);
    }

    @PostMapping(value = {"/v1/documents/file/", "/v1/documents/file"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> attach(@RequestAttribute(CallerIdentity.ATTRIBUTE) CallerIdentity identity,
                                                      MultipartHttpServletRequest request) throws IOException {
        String[] ids = request.getParameterValues(DOCUMENT_ID_PART);
        if (ids == null || ids.length != 1 || ids[0] == null || ids[0].isBlank())
            throw new ApiAccessFailure(400, "DOCUMENT_ID_REQUIRED");
        List<MultipartFile> files = request.getFiles(FILE_PART);
        if (files.size() != 1) throw new ApiAccessFailure(400, "SINGLE_FILE_REQUIRED");
        if (request.getMultiFileMap().size() != 1) throw new ApiAccessFailure(400, "UNEXPECTED_FILE_PART");
        MultipartFile file = files.get(0);
        if (file.isEmpty()) throw new ApiAccessFailure(400, "EMPTY_FILE");
        if (file.getSize() > limits.getFileBytes()) throw new ApiAccessFailure(413, "FILE_TOO_LARGE");
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) throw new ApiAccessFailure(400, "FILE_NAME_REQUIRED");
        return engine.attachFile(identity, ids[0].trim(), fileName, file.getBytes());
    }
}
