package it.csa.sinergia.entity.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;

@Data
public class RuleDTO {

    String name;

    LinkedHashMap<String, Object> parameters;

    ArrayList<Object> entityIdList;

}
