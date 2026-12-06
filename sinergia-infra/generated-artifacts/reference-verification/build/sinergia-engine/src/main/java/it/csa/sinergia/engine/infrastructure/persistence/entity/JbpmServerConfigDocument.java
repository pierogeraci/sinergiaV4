package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@Document
public class JbpmServerConfigDocument {

    private ObjectId id;
    private String tenantId;
    private String type;
    private String url;
    private String username;
    private String password;
}
