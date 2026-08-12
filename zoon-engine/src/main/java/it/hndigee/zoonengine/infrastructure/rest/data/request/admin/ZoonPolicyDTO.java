package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPolicyDTO {

    private String id;
    private String entityId;
    private String name;
    private String label;
    private List<ZoonAceDTO> aces;
    private Date creationDate;
    private Date modificationDate;
    private String creationUser;
    private String modificationUser;
}
