package it.hndigee.zoonengine.domain;

import it.hndigee.zoonengine.domain.model.Component;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPermission {

    private ObjectId id;
    private String name;
    private String label;
    private ObjectId entityId;
    private List<Component> readableComponent;
    private List<Component> writableComponent;
    private List<Component> addableComponent;
    private List<Component> removableComponent;
    private String creationUser;
    private String modificationUser;
    private Date creationDate;
    private Date modificationDate;
}
