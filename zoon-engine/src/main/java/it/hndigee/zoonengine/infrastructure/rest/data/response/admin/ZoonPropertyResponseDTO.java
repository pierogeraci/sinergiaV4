package it.hndigee.zoonengine.infrastructure.rest.data.response.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPropertyResponseDTO {

    private String propertyId;
    private String propertyName;
    private String entityId;
    private String entityName;
    private String labelIT;
    private String labelEN;
}
