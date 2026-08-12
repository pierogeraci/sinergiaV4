package it.hndigee.zoonengine.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPermissionDocument extends BaseZoonDocument {

    private String name;
    private String label;
    private ObjectId entityId;
    private List<ComponentDocument> readableComponent;
    private List<ComponentDocument> writableComponent;
    private List<ComponentDocument> addableComponent;
    private List<ComponentDocument> removableComponent;
}
