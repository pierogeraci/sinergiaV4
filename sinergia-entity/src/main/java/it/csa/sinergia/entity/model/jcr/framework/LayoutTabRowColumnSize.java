package it.csa.sinergia.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class LayoutTabRowColumnSize {

    protected String width;

    protected String offset;

}
