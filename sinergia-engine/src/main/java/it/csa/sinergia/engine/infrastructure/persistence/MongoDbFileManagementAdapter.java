package it.csa.sinergia.engine.infrastructure.persistence;


import com.mongodb.MongoCommandException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.gridfs.GridFSBucket;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.gridfs.GridFSDownloadStream;
import com.mongodb.client.gridfs.GridFSFindIterable;
import com.mongodb.client.gridfs.model.GridFSFile;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.outputport.MongoDbFileManagementOutputPort;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.exception.TechnicalException;
import it.csa.sinergia.engine.domain.model.FileModel;
import it.csa.sinergia.engine.infrastructure.rest.data.response.search.SearchResults;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.*;
import static it.csa.sinergia.engine.infrastructure.persistence.ConstFileMetadataField.*;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MONGODB_CHUNKS_COLLECTION;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.MONGODB_FILE_COLLECTION;


@Slf4j
@Component
public class MongoDbFileManagementAdapter<T> implements MongoDbFileManagementOutputPort<T> {



    @Value("${file.width}")
    private int width;
    @Value("${file.height}")
    private int height;

    @Value("${file.dip}")
    private int dip;

    @Value("${file.content-types}")
    private String contentTypes;

    @Value("${file.outputFormat}")
    private String outputFormat;
    
    private final MongoClient mongoClient;

    // cache per DB già inizializzati (thread-safe)
    private final ConcurrentMap<String, Boolean> gridfsReady = new ConcurrentHashMap<>();

    public MongoDbFileManagementAdapter(MongoClient mongoClient) {
        this.mongoClient = mongoClient;
    }

    // ===== ENSURE =====
    private void ensureGridFSCollections(String dbName) {
        MongoDatabase db = mongoClient.getDatabase(dbName);

        Set<String> names = StreamSupport.stream(db.listCollectionNames().spliterator(), false)
                .collect(Collectors.toSet());

        if (!names.contains(MONGODB_FILE_COLLECTION)) {
            try {
                db.createCollection(MONGODB_FILE_COLLECTION);
            } catch (MongoCommandException e) {
                // se esiste già nel frattempo, ignora
                log.debug("createCollection(fs.files) ignored: {}", e.getMessage());
            }
            db.getCollection(MONGODB_FILE_COLLECTION)
                    .createIndex(Indexes.ascending("filename", "uploadDate"));
        }

        if (!names.contains(MONGODB_CHUNKS_COLLECTION)) {
            try {
                db.createCollection(MONGODB_CHUNKS_COLLECTION);
            } catch (MongoCommandException e) {
                log.debug("createCollection(fs.chunks) ignored: {}", e.getMessage());
            }
            db.getCollection(MONGODB_CHUNKS_COLLECTION)
                    .createIndex(
                            Indexes.compoundIndex(Indexes.ascending("files_id"), Indexes.ascending("n")),
                            new IndexOptions().unique(true)
                    );
        }
    }

    // Retry helper: se il server risponde con NamespaceNotFound (26),
    // forziamo ensure e riproviamo una sola volta.
    private <R> R withEnsureRetry(String dbName, Supplier<R> op) {
        ensureGridFSReady(dbName);
        try {
            return op.get();
        } catch (MongoCommandException e) {
            if (e.getErrorCode() == 26) { // NamespaceNotFound
                log.warn("NamespaceNotFound su {}: retry con ensure...", dbName);
                ensureGridFSCollections(dbName);
                return op.get(); // un solo retry
            }
            throw e;
        }
    }

    private void ensureGridFSReady(String dbName) {
        gridfsReady.computeIfAbsent(dbName, k -> {
            ensureGridFSCollections(dbName);
            return true;
        });
    }

    private MongoTemplate getMongoTemplate(String databaseName) {
        ensureGridFSReady(databaseName);
        return new MongoTemplate(mongoClient, databaseName);
    }

    private GridFsTemplate getGridFsTemplate(String databaseName) {
        ensureGridFSReady(databaseName);
        SimpleMongoClientDatabaseFactory factory = new SimpleMongoClientDatabaseFactory(mongoClient, databaseName);
        MongoTemplate mongoTemplate = new MongoTemplate(factory);
        return new GridFsTemplate(factory, mongoTemplate.getConverter());
    }

    @Override
    public ObjectId saveFile(FileModel fileModel, String databaseName) {

        if (StringUtils.isEmpty(databaseName)) {
        throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if(fileModel == null){
            throw new IllegalArgumentException(FILE_MODEL_NULL_ERROR_CODE);
        }
        if(fileModel.getContent() == null){
            throw new IllegalArgumentException(FILE_CONTENT_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fileModel.getFileName())) {
            throw new IllegalArgumentException(FILE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fileModel.getFileType())) {
            throw new IllegalArgumentException(FILE_TYPE_NULL_ERROR_CODE);
        }

        // Prepara i metadati con campi di audit e tipologia
        Document metadata = new Document();
        metadata.put(FILE_TYPE, fileModel.getFileType());
        metadata.put(CREATION_PROFILE, fileModel.getCreationProfile());
        metadata.put(CREATION_DATE, Date.from(Instant.now()));
        metadata.put(MODIFICATION_PROFILE, fileModel.getModificationProfile());
        metadata.put(MODIFICATION_DATE, Date.from(Instant.now()));
        metadata.put(DESCRIPTION, fileModel.getDescription());
//        metadata.put("pastProcessAssigners", fileModel.getPastProcessAssigners());
//        metadata.put("itemName", fileModel.getItemName());
        metadata.put(ITEM_ID, fileModel.getItemId());
        //metadata.put("increaseType", fileModel.getIncreaseType());
        metadata.put(VERSION, fileModel.getVersionNumber());
        metadata.put(MIME_TYPE, fileModel.getMimeType());
        metadata.put(END_DATE, null);  // endDate null indica file attivo

        //Object fileId = gridFsTemplate.store(fileModel.getContent(), fileModel.getFileName(), fileModel.getContentType(), metadata);

        Object fileId = withEnsureRetry(databaseName, () ->
                getGridFsTemplate(databaseName).store(
                        fileModel.getContent(),
                        fileModel.getFileName(),
                        fileModel.getContentType(),
                        metadata
                )
        );

        ObjectId objectId = (fileId instanceof ObjectId) ? (ObjectId) fileId : new ObjectId(fileId.toString());

        log.info("File saved successfully. ID: {} , nome: {} , database: {}", objectId, fileModel.getFileName(), databaseName);
        return objectId;


    }


    @Override
    public Optional<GridFsResource> getFileById(ObjectId id, String databaseName) {

        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Trova il file per ID, assicurandosi che non sia cancellato logicamente
        Query query = Query.query(Criteria.where("_id").is(id)
                .and("metadata.endDate").is(null));
        GridFSFile gridFile = gridFsTemplate.findOne(query);
        if (gridFile == null) {
            log.warn("Nessun file trovato con id: {} nel database: {}", id, databaseName);
            return Optional.empty();
        }

        // Ottiene un InputStream dal GridFSBucket sottostante
        GridFSBucket bucket = GridFSBuckets.create(mongoTemplate.getDb());
        GridFSDownloadStream downloadStream = bucket.openDownloadStream(gridFile.getObjectId());
        GridFsResource resource = new GridFsResource(gridFile, downloadStream);

        log.info("File con id: {} recuperato dal database: {}", id, databaseName);
        return Optional.of(resource);
    }

    @Override
    public Optional<GridFsResource> getMaxVersionFileByItemId(String itemId, String databaseName) {
        if (itemId == null || StringUtils.isEmpty(itemId)) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Trova i file per ItemID, assicurandosi che non sia cancellato logicamente
        Query query = Query.query(Criteria.where("metadata.itemId").is(itemId)
                .and("metadata.endDate").is(null));
        GridFSFindIterable gridFiles = gridFsTemplate.find(query);
        if (gridFiles == null) {
            log.warn("Nessun file trovato con id: {} nel database: {}", itemId, databaseName);
        }
            List<GridFSFile> files = StreamSupport.stream(gridFiles.spliterator(), false).toList();
        if (files.isEmpty()) {
            log.warn("Nessun file trovato con id: {} nel database: {}", itemId, databaseName);
            return Optional.empty();
        }
        //GridFSFile maxVersionFile = files.stream().max((f1, f2) -> Integer.compare(f1.getMetadata().getInteger(VERSION), f2.getMetadata().getInteger(VERSION))) .orElse(null);
        GridFSFile maxVersionFile = files.stream()
                .max(Comparator.comparing(f -> {
                    String versionStr = f.getMetadata().getString(VERSION);
                    String[] parts = versionStr.split("\\.");
                    int major = Integer.parseInt(parts[0]);
                    int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
                    return major * 1000 + minor;
                }))
                .orElse(null);

        // Ottiene un InputStream dal GridFSBucket sottostante
        GridFSBucket bucket = GridFSBuckets.create(mongoTemplate.getDb());
        GridFSDownloadStream downloadStream = bucket.openDownloadStream(maxVersionFile.getObjectId());
        GridFsResource resource = new GridFsResource(maxVersionFile, downloadStream);

        log.info("File con itemid: {} recuperato dal database: {}", itemId, databaseName);
        return Optional.of(resource);
    }

    @Override
    public List<GridFsResource> getFiles(Query searchQuery, String databaseName) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        List<GridFsResource> gridFsResources = new ArrayList<>();
        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Aggiunge criterio per escludere file cancellati logicamente
        searchQuery.addCriteria(Criteria.where("metadata.endDate").is(null));


        // Esegue la query: trova i file corrispondenti ai criteri
        List<GridFSFile> files = new ArrayList<>();
        gridFsTemplate.find(searchQuery).into(files);


        // Ottiene un InputStream dal GridFSBucket sottostante
        for(GridFSFile file:files){
            GridFSBucket bucket = GridFSBuckets.create(mongoTemplate.getDb());
            GridFSDownloadStream downloadStream = bucket.openDownloadStream(file.getObjectId());
            gridFsResources.add(new GridFsResource(file, downloadStream));
        }

        return gridFsResources;
    }

    @Override
    public SearchResults<GridFSFile> searchFiles(Query searchQuery, Query countQuery, Pageable pageable, String databaseName) {

        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Aggiunge criterio per escludere file cancellati logicamente
        searchQuery.addCriteria(Criteria.where("metadata.endDate").is(null));
        countQuery.addCriteria(Criteria.where("metadata.endDate").is(null));

        // Applica paginazione alla query di ricerca
        searchQuery.with(pageable);

        // Esegue la query: trova i file corrispondenti ai criteri
        List<GridFSFile> filesPage = new ArrayList<>();
        gridFsTemplate.find(searchQuery).into(filesPage);
        // Conta il totale dei risultati (senza paginazione)
        long totalElements = mongoTemplate.count(countQuery, MONGODB_FILE_COLLECTION);

        // Calcola numero di pagine totali
        int totalPages = (int) Math.ceil((double) totalElements / pageable.getPageSize());

        SearchResults<GridFSFile> result = new SearchResults<>();
        result.setItems(filesPage);
        result.setTotalElements(totalElements);
        result.setTotalPages(totalPages);
        result.setPageSize(pageable.getPageSize());
        result.setPageNumber(pageable.getPageNumber());
        return result;
    }

    @Override
    public boolean logicalDeleteFileById(ObjectId id, String databaseName, String profile) {

        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        // Costruisce update per impostare i campi di cancellazione logica
        Date now = Date.from(Instant.now());
        Update update = new Update()
                .set(METADATA_FIELD+END_DATE, now)
                .set(METADATA_FIELD+CANCELLATION_PROFILE, profile)
                .set(METADATA_FIELD+CANCELLATION_DATE, now)
                .set(METADATA_FIELD+MODIFICATION_PROFILE, profile)
                .set(METADATA_FIELD+MODIFICATION_DATE, now);

        Query query = new Query(new Criteria().andOperator(
                Criteria.where("_id").is(id),
                Criteria.where("metadata.endDate").is(null)
        ));

        UpdateResult result = mongoTemplate.updateFirst(query, update, MONGODB_FILE_COLLECTION);
        if (result.getModifiedCount() > 0) {
            log.info("File con id: {} marcato come cancellato logicamente nel database: {}", id, databaseName);
            return true;
        } else {
            log.warn("Nessun file attivo trovato da cancellare logicamente con id: {} nel database: {}",
                    id, databaseName);
            return false;
        }
    }

    @Override
    public boolean restoreDeletedFileById(ObjectId id, String databaseName, String profile) {
        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        // Costruisce update per impostare i campi di cancellazione logica
        Date now = Date.from(Instant.now());
        Update update = new Update()
                .set(METADATA_FIELD+END_DATE, null)
                .set(METADATA_FIELD+CANCELLATION_PROFILE, profile)
                .set(METADATA_FIELD+CANCELLATION_DATE, now)
                .set(METADATA_FIELD+MODIFICATION_PROFILE, profile)
                .set(METADATA_FIELD+MODIFICATION_DATE, now);

        Query query = new Query(new Criteria().andOperator(
                Criteria.where("_id").is(id)
                //, Criteria.where("metadata.endDate").is(null)
        ));

        UpdateResult result = mongoTemplate.updateFirst(query, update, MONGODB_FILE_COLLECTION);
        if (result.getModifiedCount() > 0) {
            log.info("File con id: {} marcato come non più cancellato logicamente nel database: {}", id, databaseName);
            return true;
        } else {
            log.warn("Nessun file cancellato logicamente trovato da restorare con id: {} nel database: {}",
                    id, databaseName);
            return false;
        }
    }

    @Override
    public boolean deleteFileById(ObjectId id, String databaseName) {
        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Verifica se il file esiste ed è ancora attivo (non cancellato logicamente)
        Query activeFileQuery = Query.query(Criteria.where("_id").is(id)
                .and("metadata.endDate").is(null));
        GridFSFile file = gridFsTemplate.findOne(activeFileQuery);
        if (file == null) {
            log.warn("Nessun file attivo trovato con id: {} nel database: {} (gi\u00e0 cancellato o inesistente)",
                    id, databaseName);
            return false;
        }

        // Cancella il file (metadati + chunks)
        //gridFsTemplate.delete(Query.query(Criteria.where("_id").is(id)));

        withEnsureRetry(databaseName, () -> { gridFsTemplate.delete(Query.query(Criteria.where("_id").is(id))); return true; });

        log.info("File con id: {} eliminato fisicamente dal database: {}", id, databaseName);
        return true;
    }

    /**
     * Cancella fisicamente tutti i file GridFS collegati a un item: ogni versione (anche quelle
     * già cancellate logicamente, che altrimenti resterebbero come chunk orfani) e le relative
     * thumbnail. Include il file legacy il cui {@code _id} coincide con l'id dell'item, usato
     * dagli asset embedded creati prima dell'introduzione di {@code metadata.itemId}.
     *
     * @param itemId       id dell'item proprietario dei file
     * @param databaseName tenant/database su cui operare
     * @return             numero di file GridFS effettivamente cancellati
     */
    @Override
    public int deleteAllFilesByItemId(String itemId, String databaseName) {
        if (StringUtils.isEmpty(itemId)) {
            throw new IllegalArgumentException(ITEM_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // Nessun filtro su metadata.endDate: vanno rimosse anche le versioni cancellate
        // logicamente, altrimenti resterebbero in GridFS dopo la cancellazione dell'item.
        List<Criteria> ownershipCriteria = new ArrayList<>();
        ownershipCriteria.add(Criteria.where(METADATA_FIELD + ITEM_ID).is(itemId));
        if (ObjectId.isValid(itemId)) {
            ownershipCriteria.add(Criteria.where("_id").is(new ObjectId(itemId)));
        }
        Query query = Query.query(new Criteria().orOperator(ownershipCriteria.toArray(new Criteria[0])));

        List<GridFSFile> files = StreamSupport
                .stream(gridFsTemplate.find(query).spliterator(), false)
                .toList();
        if (files.isEmpty()) {
            log.debug("Nessun file GridFS collegato all'item {} nel database {}", itemId, databaseName);
            return 0;
        }

        Set<ObjectId> fileIdsToDelete = new LinkedHashSet<>();
        for (GridFSFile file : files) {
            fileIdsToDelete.add(file.getObjectId());
            Document metadata = file.getMetadata();
            Object thumbnailReference = metadata == null ? null : metadata.get(THUMBNAIL_ID);
            // La thumbnail è un accessorio della versione: se il riferimento non è valido non
            // deve impedire la cancellazione del file principale.
            if (thumbnailReference instanceof ObjectId thumbnailId) {
                fileIdsToDelete.add(thumbnailId);
            } else if (thumbnailReference != null && ObjectId.isValid(thumbnailReference.toString())) {
                fileIdsToDelete.add(new ObjectId(thumbnailReference.toString()));
            } else if (thumbnailReference != null) {
                log.warn("Riferimento thumbnail non valido ({}) sul file {} dell'item {}",
                        thumbnailReference, file.getObjectId(), itemId);
            }
        }

        int deleted = 0;
        List<String> failures = new ArrayList<>();
        for (ObjectId fileId : fileIdsToDelete) {
            try {
                withEnsureRetry(databaseName,
                        () -> { gridFsTemplate.delete(Query.query(Criteria.where("_id").is(fileId))); return true; });
                deleted++;
            } catch (RuntimeException e) {
                // Una singola cancellazione fallita non deve fermare le altre: si prosegue e
                // l'esito parziale viene segnalato al chiamante al termine del ciclo.
                log.error("Cancellazione del file GridFS {} dell'item {} fallita: {}", fileId, itemId, e.getMessage());
                failures.add(fileId + ": " + e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            // Restituire solo il conteggio dei successi farebbe passare per completata una
            // pulizia che ha lasciato file orfani in GridFS.
            throw new TechnicalException(
                    "Deletion of GridFS files for item " + itemId + " partially failed: " + String.join("; ", failures),
                    TECHNICAL_ERROR_ERROR_CODE,
                    new Exception("GridFS cleanup failed"));
        }
        log.info("Cancellati {} file GridFS collegati all'item {} nel database {}", deleted, itemId, databaseName);
        return deleted;
    }

    @Override
    public ObjectId updateFile(ObjectId id, FileModel fileModel, String databaseName) {

        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if(fileModel == null){
            throw new IllegalArgumentException(FILE_MODEL_NULL_ERROR_CODE);
        }
        if (fileModel.getContent() == null) {
            throw new IllegalArgumentException(FILE_CONTENT_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fileModel.getFileName())) {
            throw new IllegalArgumentException(FILE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fileModel.getFileType())) {
            throw new IllegalArgumentException(FILE_TYPE_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        // 1) Verifica esistenza e stato del file corrente
        Query queryById = Query.query(Criteria.where("_id").is(id));
        GridFSFile existingFile = gridFsTemplate.findOne(queryById);
        if (existingFile == null) {
            log.warn("Nessun file trovato con id: {} da aggiornare nel database: {}", id, databaseName);
            throw new ResourceNotFoundBusinessException("FILE with ID " + id + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }
        Document meta = existingFile.getMetadata();
        if (meta != null && meta.get("endDate") != null) {
            // File già cancellato logicamente, non consentiamo modifica
            throw new BusinessRuleViolationException(
                    "Cannot update: file is already logically deleted",
                    DOCUMENT_ALREADY_DELETED_ERROR_CODE);
        }

        ObjectId thumbnailId = null;
        //if(List.of("image/jpeg", "image/png", "image/gif", "image/bmp", "application/pdf").contains(fileModel.getContentType())) {
        if(List.of(contentTypes.split(",")).contains(fileModel.getContentType())) {
            byte[] thumbnailBytes = new byte[0];
            try {
                thumbnailBytes = generateThumbnail(fileModel.getContent(), fileModel.getContentType());
            } catch (IOException e) {
                throw new TechnicalException("Failed generateThumbnail" , FAILED_GENERATE_THUMBNAIL_ERROR_CODE, new Exception("Failed generateThumbnail"));
            }


            // Salva la thumbnail in GridFS e aggiorna il riferimento
            thumbnailId = gridFsTemplate.store(
                    new ByteArrayInputStream(thumbnailBytes),
                    "thumbnail_" + fileModel.getFileName(),
                    "image/jpeg" // Usa "image/png" se preferisci
            );
        }

        // 2) Salvataggio del nuovo file (creazione nuova versione)
        Document newMetadata = new Document();
        newMetadata.put(FILE_TYPE, fileModel.getFileType());
        newMetadata.put(CREATION_PROFILE, fileModel.getCreationProfile());
        newMetadata.put(CREATION_DATE, Date.from(Instant.now()));
        newMetadata.put(MODIFICATION_PROFILE, fileModel.getModificationProfile());
        newMetadata.put(MODIFICATION_DATE, Date.from(Instant.now()));
        newMetadata.put(END_DATE, null);
        newMetadata.put(DESCRIPTION, fileModel.getDescription());
        //newMetadata.put("pastProcessAssigners", fileModel.getPastProcessAssigners());
        //newMetadata.put("itemName", fileModel.getItemName());
        newMetadata.put(VERSION, fileModel.getVersionNumber());
        newMetadata.put(ITEM_ID, fileModel.getItemId());
        //newMetadata.put("increaseType", fileModel.getIncreaseType());
        newMetadata.put(MIME_TYPE, fileModel.getMimeType());
        newMetadata.put(THUMBNAIL_ID,  thumbnailId);

        //Object newIdObj = gridFsTemplate.store(fileModel.getContent(), fileModel.getFileName(), fileModel.getContentType(), newMetadata);

        Object newIdObj = withEnsureRetry(databaseName, () ->
                getGridFsTemplate(databaseName).store(
                        fileModel.getContent(),
                        fileModel.getFileName(),
                        fileModel.getContentType(),
                        newMetadata
                )
        );

        ObjectId newFileId = (newIdObj instanceof ObjectId) ? (ObjectId) newIdObj : new ObjectId(newIdObj.toString());
        log.info("Nuova versione del file salvata con id: {} (sostituisce il file {} )", newFileId, id);

        // 3) Cancellazione logica del file precedente
        Query queryOldFile = Query.query(Criteria.where("_id").is(id).and("metadata.endDate").is(null));
        Update markDeleted = new Update()
                .set(METADATA_FIELD+END_DATE, Date.from(Instant.now()))
                .set(METADATA_FIELD+CANCELLATION_PROFILE, fileModel.getModificationProfile())
                .set(METADATA_FIELD+CANCELLATION_DATE, Date.from(Instant.now()))
                .set(METADATA_FIELD+MODIFICATION_PROFILE, fileModel.getModificationProfile())
                .set(METADATA_FIELD+MODIFICATION_DATE, Date.from(Instant.now()));
        UpdateResult res = mongoTemplate.updateFirst(queryOldFile, markDeleted, MONGODB_FILE_COLLECTION);
        if (res.getModifiedCount() > 0) {
            log.info("File con id {} marcato come cancellato (sostituito da {} )", id, newFileId);
        } else {
            log.warn("File con id {} non trovato per la cancellazione logica post-aggiornamento", id);
        }

        // 4) Ritorna l'ID del nuovo file
        return newFileId;
    }

    @Override
    public ObjectId replaceMetadataFieldValue(ObjectId id, String fieldName, String newFieldValue, String databaseName) {

        if (id == null || StringUtils.isEmpty(id.toHexString())) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(fieldName)) {
            throw new IllegalArgumentException(FIELD_NAME_NULL_ERROR_CODE);
        }
        if (newFieldValue == null ) {
            throw new IllegalArgumentException(NEW_FIELD_VALUE_NULL_ERROR_CODE);
        }
        if (StringUtils.isEmpty(databaseName)) {
            throw new IllegalArgumentException(DATABASE_NAME_NULL_ERROR_CODE);
        }

        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);

        //Verifica esistenza e stato del file corrente
        Query queryById = Query.query(Criteria.where("_id").is(id));
        GridFSFile existingFile = gridFsTemplate.findOne(queryById);
        if (existingFile == null) {
            log.warn("Nessun file trovato con id: {} da aggiornare nel database: {}", id, databaseName);
            throw new ResourceNotFoundBusinessException("FILE with ID " + id + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }
        Document meta = existingFile.getMetadata();
        if (meta != null && meta.get("endDate") != null) {
            // File già cancellato logicamente, non consentiamo modifica
            throw new BusinessRuleViolationException(
                    "Cannot update: file is already logically deleted",
                    DOCUMENT_ALREADY_DELETED_ERROR_CODE);
        }

        // Creiamo un aggiornamento per impostare il nuovo valore del campo metadata
        Update update = new Update().set("metadata." + fieldName, newFieldValue);

        // Eseguiamo l'update
        //UpdateResult result = mongoTemplate.getCollection(MONGODB_FILE_COLLECTION).updateOne(queryById.getQueryObject(), update);
        UpdateResult result = mongoTemplate.updateFirst(queryById, update, MONGODB_FILE_COLLECTION);

        if (result.getMatchedCount() == 0) {
            // Nessun documento trovato con quell'ID
            log.warn("Nessun file trovato con id: {} da aggiornare nel database: {}", id, databaseName);
            throw new ResourceNotFoundBusinessException("FILE with ID " + id + " not found", RESOURCE_FILE_NOT_FOUND_ERROR_CODE);
        }

        // Restituisci l'ObjectId del file aggiornato
        return id;
    }

    public void generateAndSaveThumbnail(String fileId, InputStream fileStream, String contentType, String filename, String databaseName) throws IOException {
        if(!List.of(contentTypes.split(",")).contains(contentType)) {
            throw new BusinessRuleViolationException(
                    "Can't generet Thumbnail for this contentType: " + contentType,
                    CONTENT_TYPE_NOT_PERMITTED_ERROR_CODE);
        }
        MongoTemplate mongoTemplate = getMongoTemplate(databaseName);
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);
//        GridFsResource fileResource = gridFsTemplate.getResource(fileId);
//        if (fileResource == null)
//            throw new RuntimeException("File not found");
//        InputStream fileStream = fileResource.getInputStream();
        //String contentType = fileResource.getContentType();

        byte[] thumbnailBytes = generateThumbnail(fileStream, contentType);

        // Salva la thumbnail in GridFS e aggiorna il riferimento
        ObjectId thumbnailId = gridFsTemplate.store(
                new ByteArrayInputStream(thumbnailBytes),
                "thumbnail_" + filename,
                "image/jpeg" // Usa "image/png" se preferisci
        );

        // Aggiorna il documento principale
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(fileId)),
                new Update().set(METADATA_FIELD+THUMBNAIL_ID, thumbnailId),
                MONGODB_FILE_COLLECTION
        );
    }

    private byte[] generateThumbnail(InputStream fileStream, String contentType) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        if (contentType.equals("application/pdf")) {
            // 1. Processa PDF con PDFBox
            try (PDDocument document = PDDocument.load(fileStream)) {
                PDFRenderer renderer = new PDFRenderer(document);
                BufferedImage pdfImage = renderer.renderImageWithDPI(0, dip); // Prima pagina, 100 DPI
                Thumbnails.of(pdfImage)
                        .size(width, height)
                        .outputFormat("jpg")
                        .toOutputStream(outputStream);
            }
        } else {
            // 2. Processa immagini con Thumbnailator
            Thumbnails.of(fileStream)
                    .size(width, height)
                    .outputFormat(outputFormat)
                    .toOutputStream(outputStream);
        }
        return outputStream.toByteArray();
    }

    public String getThumbnailAsBase64(ObjectId thumbnailId, String databaseName) throws IOException {
        GridFsTemplate gridFsTemplate = getGridFsTemplate(databaseName);
        GridFSFile gridFsFile = gridFsTemplate.findOne(Query.query(Criteria.where("_id").is(thumbnailId)));
        if (gridFsFile == null) {
            throw new ResourceNotFoundBusinessException("thumbnail with ID " + thumbnailId + " not found", RESOURCE_THUMBNAIL_FILE_NOT_FOUND_ERROR_CODE);
        }
        GridFsResource thumbnailResource = gridFsTemplate.getResource(gridFsFile);
        try (InputStream thumbnailStream = thumbnailResource.getInputStream()) {
            byte[] thumbnailBytes = thumbnailStream.readAllBytes();
            return Base64.getEncoder().encodeToString(thumbnailBytes); // Converti in Base64
        }
    }



}
