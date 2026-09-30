package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonJobResponseDTO {

    private String id;
    private String jobName;
    private String label;
    private String entityId;
    private String entityName;

}
