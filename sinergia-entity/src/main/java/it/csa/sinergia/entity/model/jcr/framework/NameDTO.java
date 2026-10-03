package it.csa.sinergia.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class NameDTO {

    private String name;

}
