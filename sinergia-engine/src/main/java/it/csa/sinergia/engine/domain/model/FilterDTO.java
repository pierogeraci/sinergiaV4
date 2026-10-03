package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FilterDTO {

    private Object id;
    private String type;
    private String rsqlPF;
    private String rsqlSF;
    private String operator;
    private Object labelDataMultilingual;

}
