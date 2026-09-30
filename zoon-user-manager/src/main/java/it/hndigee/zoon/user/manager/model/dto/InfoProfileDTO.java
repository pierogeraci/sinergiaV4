package it.hndigee.zoon.user.manager.model.dto;

import lombok.Data;

@Data
public class InfoProfileDTO {

    private String profileId;
    private String name;
    private Object descriptionMultilingual;
    private String userId;
    private String roleId;
}
