package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Permission2JobUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterPermission2JobEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Permission2Job;
import it.csa.sinergia.engine.infrastructure.mapper.Permission2JobToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Permission2JobDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE;

public class Permission2JobService implements Permission2JobUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Permission2JobDocument> mongoDbOutputPort;
    private final Permission2JobToDocumentMapper permission2JobToDocumentMapper;
    private static final String COLLECTION_NAME = "Permission2Job";

    /**
     * Costruttore del service di gestione della relazione Permission2Job.
     *
     * @param eventOutputPort                porta di uscita per la pubblicazione degli eventi di dominio
     * @param mongoDbOutputPort              adapter per le operazioni di persistenza su MongoDB
     * @param permission2JobToDocumentMapper mapper per convertire tra domain model e document Mongo
     */
    public Permission2JobService(EventHandler eventOutputPort, MongoDbOutputPort<Permission2JobDocument> mongoDbOutputPort, Permission2JobToDocumentMapper permission2JobToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.permission2JobToDocumentMapper = permission2JobToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Permission2Job e la persiste su Mongo, pubblicando l'evento di aggiornamento.
     *
     * Regole:
     * - Se l'elenco childrenIds è nullo, viene inizializzato a lista vuota.
     * - Vengono valorizzati metadati di creazione/modifica sul documento.
     *
     * @param permission2Job relazione permesso-job da creare
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che esegue l'operazione
     * @return               relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se permission2Job è nullo
     */
    @Override
    public Permission2Job create(Permission2Job permission2Job, String tenantId, String currentUser) {
        if (permission2Job == null) {
            throw new IllegalArgumentException("Permission2Job cannot be null");
        }

        if (permission2Job.getChildrenIds() == null) {
            permission2Job.setChildrenIds(new ArrayList<>(0));
        }

        Permission2JobDocument document = mongoDbOutputPort.save(
                permission2JobToDocumentMapper.domainObj2OutputObject(permission2Job),
                tenantId,
                COLLECTION_NAME
        );
        document.setCreationUser(currentUser);
        document.setCreationDate(java.util.Date.from(java.time.Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterPermission2JobEvent(
                        this,
                        permission2JobToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePermissionJobRelation",
                        "PermissionJobRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Aggiorna una relazione Permission2Job esistente e pubblica l'evento di aggiornamento.
     *
     * @param permission2Job relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che esegue l'operazione
     * @return               relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se permission2Job o il suo id sono null
     */
    @Override
    public Permission2Job update(Permission2Job permission2Job, String tenantId, String currentUser) {
        if (permission2Job == null || permission2Job.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(permission2Job.getId(), tenantId);

        Permission2JobDocument document = mongoDbOutputPort.save(
                permission2JobToDocumentMapper.domainObj2OutputObject(permission2Job),
                tenantId,
                COLLECTION_NAME
        );
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));
        eventOutputPort.publishAndPersist(
                new RegisterPermission2JobEvent(
                        this,
                        permission2JobToDocumentMapper.outputObj2DomainObj(document),
                        "/updatePermissionJobRelation",
                        "PermissionJobRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Permission2Job per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste
     */
    @Override
    public Permission2Job findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Permission2JobDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Permission2JobDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Permission2Job with ID " + id + " not found", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return permission2JobToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Trova la relazione Permission2Job a partire dall'id del permesso.
     *
     * @param id       id del permesso
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per il permesso indicato
     */
    @Override
    public Permission2Job findByPermissionId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Permission2JobDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("permissionId", id, tenantId, COLLECTION_NAME, Permission2JobDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Permission with ID " + id + " not found in Permission2Job relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return permission2JobToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    @Override
    public Optional<Permission2Job> findByPermissionIdOptional(ObjectId id, String tenantId) {
        if (id == null) {
            return Optional.empty();
        }
        return mongoDbOutputPort
                .findDocumentByFieldEqualsTo("permissionId", id, tenantId, COLLECTION_NAME, Permission2JobDocument.class)
                .map(permission2JobToDocumentMapper::outputObj2DomainObj);
    }

    /**
     * Restituisce tutte le relazioni Permission2Job con almeno un figlio.
     *
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni permesso-job
     */
    @Override
    public List<Permission2Job> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Permission2JobDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(permission2JobToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    /**
     * Elimina una relazione Permission2Job per id e pubblica l'evento di cancellazione.
     *
     * @param id          id della relazione da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Permission2Job permission2Job = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterPermission2JobEvent(
                        this,
                        permission2Job,
                        "/deletePermissionJobRelation",
                        "PermissionJobRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    /**
     * Aggiunge un childId alla relazione Permission2Job.
     *
     * @param id          id della relazione
     * @param childId     id del job figlio da aggiungere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio è già presente
     */
    @Override
    public Permission2Job addChildToPermission(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Permission with ID " + id + " not found or child already exists in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Permission2Job updatedPermission = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPermission2JobEvent(
                        this,
                        updatedPermission,
                        "/addChildToPermission",
                        "ChildAddedToPermission",
                        tenantId,
                        currentUser
                )
        );
        return updatedPermission;
    }

    /**
     * Rimuove un childId dalla relazione Permission2Job.
     *
     * @param id          id della relazione
     * @param childId     id del job figlio da rimuovere
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     * @return            relazione aggiornata
     * @throws IllegalArgumentException           se id o childId sono null
     * @throws ResourceNotFoundBusinessException  se la relazione non esiste o il figlio non è presente
     */
    @Override
    public Permission2Job removeChildFromPermission(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Permission with ID " + id + " not found or child does not exist in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Permission2Job updatedPermission = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterPermission2JobEvent(
                        this,
                        updatedPermission,
                        "/removeChildFromPermission",
                        "ChildRemovedFromPermission",
                        tenantId,
                        currentUser
                )
        );
        return updatedPermission;
    }

    /**
     * Restituisce tutte le relazioni Permission2Job che contengono il childId indicato.
     *
     * @param childId  id del job figlio
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni che includono il childId
     * @throws IllegalArgumentException se childId è nullo
     */
    @Override
    public List<Permission2Job> findByChildId(ObjectId childId, String tenantId) {
        if (childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        return mongoDbOutputPort.findDocumentListByFieldEqualsTo("childrenIds", childId, tenantId, COLLECTION_NAME, Permission2JobDocument.class)
                .stream()
                .map(permission2JobToDocumentMapper::outputObj2DomainObj)
                .toList();
    }
}
