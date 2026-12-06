package it.csa.sinergia.engine.application.inputport;


import it.csa.sinergia.engine.domain.model.AssociationConfigurationDTO;
import it.csa.sinergia.engine.infrastructure.persistence.entity.AssociationConfigDocument;

import java.util.List;

public interface AssociationConfigurationUseCase {

    List<AssociationConfigurationDTO> findAllAssociationConfiguration(String databaseName);

    AssociationConfigurationDTO findAssociationConfigurationByType(String type, String databaseName);
}
