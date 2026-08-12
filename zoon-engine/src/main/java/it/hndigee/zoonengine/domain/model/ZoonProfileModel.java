package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.domain.service.BaseZoonModel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.bson.types.ObjectId;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ZoonProfileModel extends BaseZoonModel {
    private ObjectId id;
    private String name;
    private ObjectId roleId;
    private String roleName;
    private ObjectId userId;
    private String userFullName;
    private String email;
    private String label;
    private Boolean enabled;
    private Boolean searchable;
}

