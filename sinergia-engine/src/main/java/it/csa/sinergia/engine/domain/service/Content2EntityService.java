package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Content2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterContent2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Content2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Content2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Content2EntityDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_CONTENT_ENTITY_NOT_FOUND_ERROR_CODE;

public class Content2EntityService implements Content2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Content2EntityDocument> mongoDbOutputPort;
    private final Content2EntityToDocumentMapper content2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Content2Entity";

    public Content2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Content2EntityDocument> mongoDbOutputPort, Content2EntityToDocumentMapper content2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.content2EntityToDocumentMapper = content2EntityToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Content2Entity e pubblica l'evento di aggiornamento.
     *
     * @param content2Entity relazione contenuto-entità da creare
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che esegue l'operazione
     * @return               relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se content2Entity è nullo
     */
    @Override
    public Content2Entity create(Content2Entity content2Entity, String tenantId, String currentUser) {
        if (content2Entity == null) {
            throw new IllegalArgumentException("Content2Entity cannot be null");
        }

        if (content2Entity.getChildrenIds() == null) {
            content2Entity.setChildrenIds(new ArrayList<>(0));
        }

        Content2EntityDocument document = content2EntityToDocumentMapper.domainObj2OutputObject(content2Entity);
        document.setCreationUser(currentUser);
        document.setCreationDate(java.util.Date.from(java.time.Instant.now()));
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));

        Content2EntityDocument savedDocument = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterContent2EntityEvent(
                        this,
                         content2EntityToDocumentMapper.outputObj2DomainObj(savedDocument),
                        "/updateContentEntityRelation",
                        "ContentEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return content2EntityToDocumentMapper.outputObj2DomainObj(savedDocument);

    }

    /**
     * Aggiorna una relazione Content2Entity esistente e pubblica l'evento.
     *
     * @param content2Entity relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId       identificativo del tenant
     * @param currentUser    utente che esegue l'operazione
     * @return               relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se content2Entity o il suo id sono null
     */
    @Override
    public Content2Entity update(Content2Entity content2Entity, String tenantId, String currentUser) {
        if (content2Entity == null || content2Entity.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(content2Entity.getId(), tenantId);

        Content2EntityDocument document = content2EntityToDocumentMapper.domainObj2OutputObject(content2Entity);
        document.setModificationUser(currentUser);
        document.setModificationDate(java.util.Date.from(java.time.Instant.now()));

        Content2EntityDocument updatedDocument = mongoDbOutputPort.save(document, tenantId, COLLECTION_NAME);

        eventOutputPort.publishAndPersist(
                new RegisterContent2EntityEvent(
                        this,
                         content2EntityToDocumentMapper.outputObj2DomainObj(updatedDocument),
                        "/updateContentEntityRelation",
                        "ContentEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return content2EntityToDocumentMapper.outputObj2DomainObj(updatedDocument);

    }

    /**
     * Recupera la relazione Content2Entity per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se non trovata
     */
    @Override
    public Content2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Content2EntityDocument> existingRelation = mongoDbOutputPort.findById(id, tenantId, COLLECTION_NAME, Content2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Content2Entity with ID " + id + " not found", RESOURCE_CONTENT_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return content2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());

    }

    /**
     * Trova la relazione Content2Entity a partire dall'id del contenuto.
     *
     * @param id       id del contenuto
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per il contenuto indicato
     */
    @Override
    public Content2Entity findByContentId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Content2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsTo("contentId", id, tenantId, COLLECTION_NAME, Content2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Content with ID " + id + " not found in Content2Entity relation", RESOURCE_CONTENT_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return content2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());

    }

    @Override
    public List<Content2Entity> findByReferenceId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        List<Content2EntityDocument> referenceId = mongoDbOutputPort.findDocumentListByFieldEqualsTo("referenceId", id, tenantId, COLLECTION_NAME, Content2EntityDocument.class);
        if (referenceId.isEmpty()) {
            return new ArrayList<>(0);
        }
        return referenceId.stream()
                .map(content2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    @Override
    public List<Content2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Content2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(content2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();

    }

    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Content2Entity content2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterContent2EntityEvent(
                        this,
                        content2Entity,
                        "/deleteContentEntityRelation",
                        "ContentEntityRelationDeleted",
                        tenantId,
                        currentUser
                )
        );

    }

    @Override
    public Content2Entity addChildToContent(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Content with ID " + id + " not found or child already exists in the relation", RESOURCE_CONTENT_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Content2Entity updatedContent = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterContent2EntityEvent(
                        this,
                        updatedContent,
                        "/addChildToContent",
                        "ChildAddedToContent",
                        tenantId,
                        currentUser
                )
        );
        return updatedContent;

    }

    @Override
    public Content2Entity removeChildFromContent(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Content with ID " + id + " not found or child does not exist in the relation", RESOURCE_CONTENT_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Content2Entity updatedContent = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterContent2EntityEvent(
                        this,
                        updatedContent,
                        "/removeChildFromContent",
                        "ChildRemovedFromContent",
                        tenantId,
                        currentUser
                )
        );
        return updatedContent;

    }
}
