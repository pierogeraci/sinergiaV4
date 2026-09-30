package it.hndigee.zoon.user.manager.model.dto;

import lombok.Data;

import java.util.List;

@Data
public class InfoGroupDTO {

    private String groupId;
    private String name;
    private Object descriptionMultilingual;
    private List<String> roleIdList;
    private String parentGroupId;
    private List<String> childrenGroupIdList;
}
