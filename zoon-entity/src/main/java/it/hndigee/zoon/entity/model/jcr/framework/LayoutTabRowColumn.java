package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class LayoutTabRowColumn {

    private String label;

    private Long index;

    private LayoutTabRowColumnSize xs;

    private LayoutTabRowColumnSize sm;

    private LayoutTabRowColumnSize md;

    private LayoutTabRowColumnSize lg;

    private String show;

    private LayoutTabRowColumnComponent component;

}
