package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.Layout2EntityUseCase;
import it.csa.sinergia.engine.application.outputport.EventHandler;
import it.csa.sinergia.engine.application.outputport.MongoDbOutputPort;
import it.csa.sinergia.engine.domain.event.RegisterLayout2EntityEvent;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.Layout2Entity;
import it.csa.sinergia.engine.infrastructure.mapper.Layout2EntityToDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.entity.Layout2EntityDocument;
import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.OBJECT_ID_NULL_ERROR_CODE;
import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE;

public class Layout2EntityService implements Layout2EntityUseCase {

    private final EventHandler eventOutputPort;
    private final MongoDbOutputPort<Layout2EntityDocument> mongoDbOutputPort;
    private final Layout2EntityToDocumentMapper layout2EntityToDocumentMapper;
    private static final String COLLECTION_NAME = "Layout2Entity";

    public Layout2EntityService(EventHandler eventOutputPort, MongoDbOutputPort<Layout2EntityDocument> mongoDbOutputPort, Layout2EntityToDocumentMapper layout2EntityToDocumentMapper) {
        this.eventOutputPort = eventOutputPort;
        this.mongoDbOutputPort = mongoDbOutputPort;
        this.layout2EntityToDocumentMapper = layout2EntityToDocumentMapper;
    }


    /**
     * Crea una nuova relazione Layout2Entity e pubblica l'evento di aggiornamento.
     *
     * @param layout2Entity relazione layout-entità da creare
     * @param tenantId      identificativo del tenant
     * @param currentUser   utente che esegue l'operazione
     * @return              relazione creata, ricaricata dal database
     * @throws IllegalArgumentException se layout2Entity è nullo
     */
    @Override
    public Layout2Entity create(Layout2Entity layout2Entity, String tenantId, String currentUser) {
        if (layout2Entity == null) {
            throw new IllegalArgumentException("Layout2Entity cannot be null");
        }

        if (layout2Entity.getChildrenIds() == null) {
            layout2Entity.setChildrenIds(new ArrayList<>(0));
        }


        Layout2EntityDocument document = mongoDbOutputPort.save(
                layout2EntityToDocumentMapper.domainObj2OutputObject(layout2Entity),
                tenantId,
                COLLECTION_NAME
        );



        eventOutputPort.publishAndPersist(
                new RegisterLayout2EntityEvent(
                        this,
                        layout2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updateLayoutEntityRelation",
                        "LayoutEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Aggiorna una relazione Layout2Entity esistente e pubblica l'evento.
     *
     * @param layout2Entity relazione da aggiornare (deve avere id valorizzato)
     * @param tenantId      identificativo del tenant
     * @param currentUser   utente che esegue l'operazione
     * @return              relazione aggiornata, ricaricata dal database
     * @throws IllegalArgumentException se layout2Entity o il suo id sono null
     */
    @Override
    public Layout2Entity update(Layout2Entity layout2Entity, String tenantId, String currentUser) {
        if (layout2Entity == null || layout2Entity.getId() == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        findById(layout2Entity.getId(), tenantId);

        Layout2EntityDocument document = mongoDbOutputPort.save(
                layout2EntityToDocumentMapper.domainObj2OutputObject(layout2Entity),
                tenantId,
                COLLECTION_NAME
        );

        eventOutputPort.publishAndPersist(
                new RegisterLayout2EntityEvent(
                        this,
                        layout2EntityToDocumentMapper.outputObj2DomainObj(document),
                        "/updateLayoutEntityRelation",
                        "LayoutEntityRelationUpdated",
                        tenantId,
                        currentUser
                )
        );

        return findById(document.getId(), tenantId);
    }

    /**
     * Recupera la relazione Layout2Entity per id.
     *
     * @param id       id della relazione
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se non trovata
     */
    @Override
    public Layout2Entity findById(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Layout2EntityDocument> existingRelation = mongoDbOutputPort.findByIdNotDeleted(id, tenantId, COLLECTION_NAME, Layout2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Layout2Entity with ID " + id + " not found", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return layout2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Trova la relazione Layout2Entity a partire dall'id del layout.
     *
     * @param id       id del layout
     * @param tenantId tenant di riferimento
     * @return         relazione trovata
     * @throws IllegalArgumentException           se id è nullo
     * @throws ResourceNotFoundBusinessException  se nessuna relazione è presente per il layout indicato
     */
    @Override
    public Layout2Entity findByLayoutId(ObjectId id, String tenantId) {
        if (id == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }
        Optional<Layout2EntityDocument> existingRelation = mongoDbOutputPort.findDocumentByFieldEqualsToNotDeleted("layoutId", id, tenantId, COLLECTION_NAME, Layout2EntityDocument.class);
        if (existingRelation.isEmpty()) {
            throw new ResourceNotFoundBusinessException("Layout with ID " + id + " not found in Layout2Entity relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }
        return layout2EntityToDocumentMapper.outputObj2DomainObj(existingRelation.get());
    }

    /**
     * Restituisce tutte le relazioni Layout2Entity con almeno un figlio.
     *
     * @param tenantId tenant di riferimento
     * @return elenco di relazioni layout-entità
     */
    @Override
    public List<Layout2Entity> findAll(String tenantId) {
        return mongoDbOutputPort.findAll(tenantId, COLLECTION_NAME, Layout2EntityDocument.class)
                .stream()
                .distinct()
                .filter(w2e -> !w2e.getChildrenIds().isEmpty())
                .map(layout2EntityToDocumentMapper::outputObj2DomainObj)
                .toList();
    }

    /**
     * Elimina una relazione Layout2Entity per id e pubblica l'evento di cancellazione.
     *
     * @param id          id della relazione da eliminare
     * @param tenantId    tenant di riferimento
     * @param currentUser utente che esegue l'operazione
     */
    @Override
    public void deleteById(ObjectId id, String tenantId, String currentUser) {
        Layout2Entity layout2Entity = findById(id, tenantId);
        mongoDbOutputPort.deleteById(id, tenantId, COLLECTION_NAME);
        eventOutputPort.publishAndPersist(
                new RegisterLayout2EntityEvent(
                        this,
                        layout2Entity,
                        "/deleteLayoutEntityRelation",
                        "LayoutEntityRelationDeleted",
                        tenantId,
                        currentUser
                )
        );
    }

    @Override
    public Layout2Entity addChildToLayout(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.addIdToField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Layout with ID " + id + " not found or child already exists in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Layout2Entity updatedLayout = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterLayout2EntityEvent(
                        this,
                        updatedLayout,
                        "/addChildToLayout",
                        "ChildAddedToLayout",
                        tenantId,
                        currentUser
                )
        );
        return updatedLayout;
    }

    @Override
    public Layout2Entity removeChildFromLayout(ObjectId id, ObjectId childId, String tenantId, String currentUser) {
        if (id == null || childId == null) {
            throw new IllegalArgumentException(OBJECT_ID_NULL_ERROR_CODE);
        }

        UpdateResult updateResult = mongoDbOutputPort.removeIdFromField(id, childId, "childrenIds", tenantId, COLLECTION_NAME, currentUser);
        if (updateResult.getModifiedCount() == 0) {
            throw new ResourceNotFoundBusinessException("Layout with ID " + id + " not found or child does not exist in the relation", RESOURCE_WORKFLOW_ENTITY_NOT_FOUND_ERROR_CODE);
        }

        Layout2Entity updatedLayout = findById(id, tenantId);
        eventOutputPort.publishAndPersist(
                new RegisterLayout2EntityEvent(
                        this,
                        updatedLayout,
                        "/removeChildFromLayout",
                        "ChildRemovedFromLayout",
                        tenantId,
                        currentUser
                )
        );
        return updatedLayout;
    }
}
