package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceResponseDTO {

    private String id;
    private String name;
    private String labelIT;
    private String labelEN;
    private Boolean applicationRole;
    private Boolean group;
    private Boolean role;
    private Boolean rule;
    private Boolean component;
}
