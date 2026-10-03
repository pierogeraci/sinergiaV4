package it.csa.sinergia.engine.infrastructure.rest.data.response.wsimpl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OthersToDoChartDTO {

    private String entityName;
    private String color;
    private Object entityLabelMultilingual;
    private Long value;

}
