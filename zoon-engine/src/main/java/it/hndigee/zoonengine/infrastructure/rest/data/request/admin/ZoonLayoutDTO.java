package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonLayoutDTO {

    private String id;
    private String name;
    private String entityId;
    private String entityName;
    private ArrayList<ZoonAccordionDTO> accordions;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
}
