package it.csa.sinergia.user.manager.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class RoleDefinitionAdminUpdateDTO {

    private String name;

    private String description;

    private Boolean flagEnabled = Boolean.FALSE;

    private Boolean flagSearchable = Boolean.FALSE;

    private List<Long> menuList = new ArrayList<>();
}
