package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.application.inputport.FileUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.mime.MediaType;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;

@RequiredArgsConstructor
@Slf4j
public class FileService implements FileUseCase {

    private final MongoDbFileManagementAdapter mongoDbFileManagementAdapter;


    private final SearchCriteriaMapper searchCriteria2QueryMapper;

    @Value("${file.content-types}")
    private String contentTypes;

    private static final Tika TIKA_INSTANCE = new Tika();

    /**
     * Carica un file su GridFS eseguendo un'analisi del content type e generando, se previsto, la thumbnail.
     *
     * @param fileModel modello contenente stream, metadati e tenantId
     * @return          mappa con metadati di upload e risorse salvate
     * @throws IllegalArgumentException se fileModel o il suo contenuto sono null
     * @throws TechnicalException       in caso di errori di IO o generazione thumbnail
     * @throws ResourceNotFoundBusinessException se il file appena salvato non è recuperabile
     */
    @Override
    public LinkedHashMap<String, Object>  uploadFile(FileModel fileModel) {
        if (fileModel==null) {
            throw new IllegalArgumentException(FILE_MODEL_NULL_ERROR_CODE);
        }
        if (fileModel.getContent()==null) {
            throw new IllegalArgumentException(FILE_CONTENT_NULL_ERROR_CODE);
        }

        byte[] contentBytes = null;
        try {
            // readAllBytes di un ByteArrayInputStream fa una sola copia esatta; IOUtils la raddoppiava.
            contentBytes = fileModel.getContent().readAllBytes();
        } catch (IOException e) {
            throw new TechnicalException("Failed generate file content" , FAILED_GENERATE_FILE_CONTENT_ERROR_CODE, new Exception("Failed generate File Content"));
        }
        InputStream inputStreamForAnalyze = new ByteArrayInputStream(contentBytes);
        InputStream inputStreamForSave = new ByteArrayInputStream(contentBytes);
        InputStream inputStreamForThumbnail= new ByteArrayInputStream(contentBytes);

        FullAnalysisResult result = analyzeWithContentType(inputStreamForAnalyze,fileModel.getFileName());

        fileModel.setContent(inputStreamForSave);

        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        LinkedHashMap<String, Object> upload = new LinkedHashMap<>();

//        if (fileModel.getVersionNumber()==null)
//            fileModel.setVersionNumber("1.0");
        fileModel.setContentType(result.getContentType());
        fileModel.setMimeType(result.getMimeType());
        //fileModel.setContentType(Files.probeContentType(Path.of(file.getPath())));

        ObjectId id = mongoDbFileManagementAdapter.saveFile(fileModel, fileModel.getTenantId());
        Optional<GridFsResource> savedFile = mongoDbFileManagementAdapter.getFileById(id, fileModel.getTenantId());
        if(savedFile.isEmpty()){
            throw new ResourceNotFoundBusinessException("FILE with ID " + id + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }

        GridFsResource file = savedFile.get();

        if(List.of(contentTypes.split(",")).contains(fileModel.getContentType())) {
            try {
                mongoDbFileManagementAdapter.generateAndSaveThumbnail(id.toString(), inputStreamForThumbnail, file.getContentType(),file.getContentType(),fileModel.getTenantId());
            } catch (IOException e) {
                throw new TechnicalException("Failed generateThumbnail" , FAILED_GENERATE_THUMBNAIL_ERROR_CODE, new Exception("Failed generateThumbnail"));
            }
        }

        String idHex = id.toHexString();
        upload.put(SIZE, file.getGridFSFile().getLength());
        upload.put(MIME_TYPE, file.getGridFSFile().getMetadata().get(MIME_TYPE));
        upload.put(CONTENT_TYPE, file.getContentType());
        upload.put(NAME, file.getFilename());
        upload.put(TEMP_FILE, file.getContent());
        upload.put(ID, idHex);
        response.put(UPLOAD, upload);

        LinkedHashMap<String, Object> resources = new LinkedHashMap<>();
        resources.put("structuredJcrUUID", null);
        resources.put(PROPERTY_FILE_EXTENSION, "." + fileModel.getFileType());
        resources.put(PROPERTY_RESOURCES_MIMETYPE, file.getGridFSFile().getMetadata().get(MIME_TYPE));
        resources.put(PROPERTY_FILE_SIZE, file.getGridFSFile().getLength());
        resources.put(PROPERTY_FILE_SIZE_USER_FRIENDLY, file.getGridFSFile().getLength());
        resources.put(PROPERTY_ORIGINAL_FILE_NAME, file.getFilename());
        resources.put(ID, idHex);
        resources.put(VERSION, file.getGridFSFile().getMetadata().get(VERSION));

        response.put(RESOURCES, resources);
        return response;
    }

    /**
     * Scarica un file da GridFS dato entityId e versione. Se la versione è vuota, prende la versione massima.
     *
     * @param entityId id logico dell'item a cui è associato il file
     * @param version  versione del file da scaricare; se null/vuota viene usata la più recente
     * @param tenantId identificativo del tenant
     * @return         DTO con nome file, estensione e contenuto binario
     * @throws IllegalArgumentException           se entityId è nullo/vuoto
     * @throws ResourceNotFoundBusinessException  se il file richiesto non esiste
     * @throws TechnicalException                 in caso di errori IO durante la lettura del contenuto
     */
    @Override
    public FileDTO downloadFile(String entityId, String version, String tenantId) {
        if (StringUtils.isBlank(entityId)) {
            throw new IllegalArgumentException(ENTITY_INVALID_ID_ERROR_CODE);
        }
        GridFsResource file= null;

        if(StringUtils.isBlank(version)){
            Optional<GridFsResource> fileResult = mongoDbFileManagementAdapter.getMaxVersionFileByItemId(entityId, tenantId);
            // Fallback: if no file found by metadata.itemId, try direct lookup by GridFS _id.
            // This handles embedded assets where jcrUUID == GridFS _id hex (no itemId in metadata).
            if ((fileResult == null || fileResult.isEmpty()) && ObjectId.isValid(entityId)) {
                try {
                    fileResult = mongoDbFileManagementAdapter.getFileById(new ObjectId(entityId), tenantId);
                } catch (Exception ignored) {
                    // Not a valid ObjectId or file not found — will throw below
                }
            }
            if(fileResult ==null || fileResult.isEmpty()){
                throw new ResourceNotFoundBusinessException("FILE with itemId " + entityId + " and versionNumber " + version+ " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
            }
            file= fileResult.get();
        }
        else {
            SearchFilter filterItemId = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, entityId);
            SearchFilter filterVersionNumber = new SearchFilter("metadata."+VERSION, SearchOperationType.EQ, SearchLogicalCondition.AND, version);
            SearchCriteria searchCriteria = new SearchCriteria();
            searchCriteria.setFilters(List.of(filterItemId, filterVersionNumber));

            Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);

            List<GridFsResource> resultList = mongoDbFileManagementAdapter.getFiles(query, tenantId);
            if(resultList ==null || resultList.isEmpty()){
                // Fallback per asset embedded legacy: metadata.itemId non è valorizzato con l'id
                // dell'asset (il jcrUUID coincide con l'id GridFS del file). La versione richiesta
                // viene restituita solo se coincide con quella del file, per non servire un
                // contenuto diverso da quello selezionato dall'utente.
                GridFsResource legacyFile = findLegacyFileByVersion(entityId, version, tenantId);
                if (legacyFile == null) {
                    throw new ResourceNotFoundBusinessException("FILE with itemId " + entityId + " and versionNumber " + version+ " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
                }
                file = legacyFile;
            } else {
                file= resultList.get(0);
            }
        }

        try {
            return new FileDTO(file.getFilename(), (String) file.getGridFSFile().getMetadata().get("fileType"), file.getContentAsByteArray());
        } catch (IOException e) {
            throw new TechnicalException("Failed read file content" , FAILED_READ_FILE_CONTENT_ERROR_CODE, new Exception("Failed read File Content"));
        }
    }

    /**
     * Recupera un asset embedded legacy a partire dal suo id GridFS, verificando che la versione
     * memorizzata coincida con quella richiesta: gli asset creati dalle versioni precedenti non
     * hanno metadata.itemId valorizzato, quindi la ricerca per itemId + versione non li trova.
     *
     * @param entityId id dell'asset (per gli asset legacy coincide con l'id GridFS)
     * @param version  versione richiesta dal chiamante
     * @param tenantId identificativo del tenant
     * @return la risorsa GridFS se esiste e la versione coincide, altrimenti null
     */
    private GridFsResource findLegacyFileByVersion(String entityId, String version, String tenantId) {
        if (!ObjectId.isValid(entityId)) {
            return null;
        }

        Optional<GridFsResource> legacyFile;
        try {
            legacyFile = mongoDbFileManagementAdapter.getFileById(new ObjectId(entityId), tenantId);
        } catch (Exception e) {
            log.debug("downloadFile: fallback legacy non ha trovato file per ID={}: {}", entityId, e.getMessage());
            return null;
        }

        if (legacyFile == null || legacyFile.isEmpty()) {
            return null;
        }

        GridFsResource resource = legacyFile.get();
        Object storedVersion = resource.getGridFSFile().getMetadata() == null
                ? null
                : resource.getGridFSFile().getMetadata().get(VERSION);

        // versione assente = file pre-versionamento: è l'unico contenuto disponibile
        if (storedVersion == null || version.equals(String.valueOf(storedVersion))) {
            return resource;
        }

        return null;
    }

    /**
     * Scarica più file associati agli item indicati, comprimendoli in un archivio ZIP in memoria.
     * Se presente, viene scelta la versione più recente per ciascun item.
     *
     * @param entityIds lista di id item separati da virgola
     * @param tenantId  identificativo del tenant
     * @return          DTO contenente il nome dello zip e il payload binario
     * @throws IllegalArgumentException           se entityIds è vuoto
     * @throws ResourceNotFoundBusinessException  se nessun file è reperibile per gli id indicati
     * @throws TechnicalException                 in caso di errori nella generazione dello ZIP
     */
    @Override
    public FileDTO downloadMultiFile(String entityIds, String tenantId) {
        if (StringUtils.isBlank(entityIds)) {
            throw new IllegalArgumentException(ENTITY_INVALID_ID_ERROR_CODE);
        }
        List <String>idList = List.of(entityIds.split(","));
//        SearchFilter filterItemId = new SearchFilter("metadata.itemId", SearchOperationType.EQ, SearchLogicalCondition.AND, idList);
//        SearchCriteria searchCriteria = new SearchCriteria();
//        searchCriteria.setFilters(List.of(filterItemId));
//
//        Query query = searchCriteria2QueryMapper.domainObj2OutputObject(searchCriteria);
//
//        List<GridFsResource> result = mongoDbFileManagementAdapter.getFiles(query, tenantId);
//        if(result ==null || result.isEmpty()){
//            throw new ResourceNotFoundBusinessException("FILES with itemIdS " + entityIds + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
//        }
        List<GridFsResource> result = new ArrayList<>();
        for(String id : idList){
            Optional<GridFsResource> maxVersionFile = mongoDbFileManagementAdapter.getMaxVersionFileByItemId(id, tenantId);
            if(maxVersionFile.isPresent())
                result.add(maxVersionFile.get());
        }
        if(result.isEmpty())
            throw new ResourceNotFoundBusinessException("FILE with itemId " + entityIds +  " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        String zipFileName = entityIds+"file.zip";
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (GridFsResource resource : result) {
                String filename = resource.getFilename();
                byte[] data = resource.getInputStream().readAllBytes();

                ZipEntry entry = new ZipEntry(filename);
                zos.putNextEntry(entry);
                zos.write(data);
                zos.closeEntry();
            }
        } catch (IOException e) {
            throw new TechnicalException("Failed generate zip file" , FAILED_GENERATE_ZIP_FILE_ERROR_CODE, new Exception("Failed generate Zip File"));
        }

//        try (OutputStream fos = new FileOutputStream("outputZipPath");
//             ZipOutputStream zos = new ZipOutputStream(fos)) {
//
//            for (GridFsResource resource : result) {
//                String filename = resource.getFilename();
//                ZipEntry zipEntry = new ZipEntry(filename);
//                zos.putNextEntry(zipEntry);
//                // Scrivi i contenuti del file nel ZIP
//                resource.getInputStream().transferTo(zos);
//                zos.closeEntry();
//            }
//
//        } catch (IOException e) {
//            e.printStackTrace();
//        }

        return new FileDTO(zipFileName, "zip", baos.toByteArray());
    }

    //codice per recuperare la lunghezza a partire dall'inputStream e risettare nel fileModel l'inputStream dopo averlo usato
//    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
//    byte[] data = new byte[8192];
//    int nRead;
//    long totalBytes = 0;
//        try {
//        InputStream content = fileModel.getContent();
//
//        while ((nRead = content.read(data, 0, data.length)) != -1) {
//            buffer.write(data, 0, nRead);
//            totalBytes += nRead;
//        }
//
//        buffer.flush();
//    } catch (IOException e){
//        ;
//    }
//    ByteArrayInputStream inputStream = new ByteArrayInputStream(buffer.toByteArray());
//        fileModel.setContent(inputStream);

    public static class FullAnalysisResult {
        private final String mimeType;
        private final String contentType;
        private final long fileSize;
        private final String charset;

        public FullAnalysisResult(String mimeType, String contentType,
                                  long fileSize, String charset) {
            this.mimeType = mimeType;
            this.contentType = contentType;
            this.fileSize = fileSize;
            this.charset = charset;
        }

        // Getters
        public String getMimeType() { return mimeType; }
        public String getContentType() { return contentType; }
        public long getFileSize() { return fileSize; }
        public String getCharset() { return charset; }
    }

    public static FullAnalysisResult analyzeWithContentType(InputStream stream,
                                                            String filenameHint) {
        //byte[] data = Base64.getDecoder().decode(base64String);
        Metadata metadata = new Metadata();
        if (filenameHint != null) {
            metadata.set("resourceName", filenameHint);
        }

        try  {
            // Estrae il content type completo (incluso charset se presente)
            String contentType = TIKA_INSTANCE.detect(stream, metadata);

            // Estrae il MIME type base (senza parametri aggiuntivi)
            String mimeType = MediaType.parse(contentType).getType();

            // Estrae il charset se presente
            String charset = MediaType.parse(contentType).getParameters().get("charset");

            return new FullAnalysisResult(
                    mimeType,
                    contentType,
                    //calculateFileSize(base64String),
                    0L,
                    charset
            );
        } catch (Exception e) {
            throw new RuntimeException("Analisi fallita", e);
        }
    }

    private static long calculateFileSize(String base64Str) {
        int padding = base64Str.endsWith("==") ? 2 :
                base64Str.endsWith("=") ? 1 : 0;
        return (base64Str.length() * 3L / 4) - padding;
    }


}
