package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ComponentDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPermissionDTO {

    private String id;
    private String name;
    private String label;
    private String entityId;
    private List<ComponentDTO> readableComponent;
    private List<ComponentDTO> writableComponent;
    private List<ComponentDTO> addableComponent;
    private List<ComponentDTO> removableComponent;
    /** Permesso virtuale "tag": aggiunta/associazione e rimozione dei tag sull'item. */
    private boolean tagAddable;
    private boolean tagRemovable;
    private String creationUser;
    private String modificationUser;
    private Date modificationDate;
    private Date creationDate;
}
