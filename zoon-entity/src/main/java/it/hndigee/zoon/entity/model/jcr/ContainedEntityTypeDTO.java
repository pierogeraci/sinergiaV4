package it.hndigee.zoon.entity.model.jcr;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class ContainedEntityTypeDTO {

    private String name;

    private long multiplicity;

    private List<String> qualityList = new ArrayList<>();

}
