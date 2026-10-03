package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceDTO {

    private String id;
    private String name;
    private String labelIT;
    private String labelEN;
    private Boolean includeDescendants;
}
