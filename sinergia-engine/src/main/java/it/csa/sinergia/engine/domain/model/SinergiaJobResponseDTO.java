package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaJobResponseDTO {

    private String id;
    private String jobName;
    private String label;
    private String entityId;
    private String entityName;

}
