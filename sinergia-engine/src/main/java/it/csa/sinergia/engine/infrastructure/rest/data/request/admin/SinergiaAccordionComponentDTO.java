package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAccordionComponentDTO {

    private String id;
    private String componentId;
    private String componentName;
    private int row;
    private int startingCol;
    private int endingCol;
    private Boolean content;
    private Boolean property;
    private Boolean structProperty;
}
