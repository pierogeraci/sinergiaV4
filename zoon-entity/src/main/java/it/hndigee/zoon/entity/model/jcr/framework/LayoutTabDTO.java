package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class LayoutTabDTO {

    protected List<LayoutTabRowDTO> rows;

}
