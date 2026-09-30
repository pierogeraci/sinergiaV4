package it.hndigee.zoonengine.application.inputport;


import it.hndigee.zoonengine.domain.model.AssociationConfigurationDTO;
import it.hndigee.zoonengine.infrastructure.persistence.entity.AssociationConfigDocument;

import java.util.List;

public interface AssociationConfigurationUseCase {

    List<AssociationConfigurationDTO> findAllAssociationConfiguration(String databaseName);

    AssociationConfigurationDTO findAssociationConfigurationByType(String type, String databaseName);
}
