package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.service.BaseSinergiaModel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.bson.types.ObjectId;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaProfileModel extends BaseSinergiaModel {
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

