package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.AssociationConfigurationUseCase;
import it.csa.sinergia.engine.domain.exception.ResourceNotFoundBusinessException;
import it.csa.sinergia.engine.domain.model.AssociationConfigurationDTO;
import it.csa.sinergia.engine.infrastructure.mapper.AssociationConfigurationDocumentMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.RESOURCE_ASSOCIATION_CONFIGURATION_NOT_FOUND_ERROR_CODE;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION;

public class AssociationConfigurationService implements AssociationConfigurationUseCase {

    private final MongoDbAdapter<AssociationConfigDocument> mongoDbAdapter;
    private final AssociationConfigurationDocumentMapper associationConfigurationDocumentMapper;

    private static final String TYPE_FIELD = "type";


    public AssociationConfigurationService(MongoDbAdapter<AssociationConfigDocument> mongoDbAdapter, AssociationConfigurationDocumentMapper associationConfigurationDocumentMapper) {
        this.mongoDbAdapter = mongoDbAdapter;
        this.associationConfigurationDocumentMapper = associationConfigurationDocumentMapper;
    }

    /**
     * Restituisce tutte le configurazioni di associazione presenti nel database specificato.
     *
     * @param databaseName nome del database MongoDB da cui leggere
     * @return             lista di DTO di configurazione associazione
     * @throws ResourceNotFoundBusinessException se non sono presenti documenti
     */
    @Override
    public List<AssociationConfigurationDTO> findAllAssociationConfiguration(String databaseName) {
        List<AssociationConfigurationDTO> documentList = new ArrayList<>();
        List<AssociationConfigDocument> documents = mongoDbAdapter.findAll (databaseName, ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION, AssociationConfigDocument.class);
        if (documents.isEmpty()) {
            throw new ResourceNotFoundBusinessException("AssociationConfigDocument list not found with db name: " + databaseName, RESOURCE_ASSOCIATION_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        for(AssociationConfigDocument doc: documents){
            documentList.add(associationConfigurationDocumentMapper.outputObj2DomainObj(doc));
        }
        return documentList;
    }

    /**
     * Recupera una configurazione di associazione per tipo.
     *
     * @param type         tipo della configurazione
     * @param databaseName nome del database MongoDB
     * @return             DTO della configurazione trovata
     * @throws ResourceNotFoundBusinessException se non è presente alcun documento per il tipo indicato
     */
    @Override
    public AssociationConfigurationDTO findAssociationConfigurationByType(String type, String databaseName) {
        Optional<AssociationConfigDocument> document = mongoDbAdapter.findDocumentByFieldEqualsTo(TYPE_FIELD, type, databaseName, ZOON_PROPERTY_ASSOCIATION_CONFIG_COLLECTION, AssociationConfigDocument.class);
        if (document.isEmpty()) {
            throw new ResourceNotFoundBusinessException("AssociationConfigDocument not found with type: " + type, RESOURCE_ASSOCIATION_CONFIGURATION_NOT_FOUND_ERROR_CODE);
        }
        return associationConfigurationDocumentMapper.outputObj2DomainObj(document.get());
    }
}
