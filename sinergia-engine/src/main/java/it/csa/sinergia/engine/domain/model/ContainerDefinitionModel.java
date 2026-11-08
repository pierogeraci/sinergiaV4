package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ContainerDefinitionModel {


    private String containerId;
    private String containerName;

    public ContainerDefinitionModel(String containerId){

        this.containerId = containerId;
        try {
            this.containerName = containerId.split("_")[0];
        } catch (Exception e) {
            this.containerName = containerId;
        }
    }
}
