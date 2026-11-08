package it.csa.sinergia.engine.infrastructure.persistence.entity;


import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;

import java.util.Date;

@Data
public class BaseSinergiaDocument {

    //AUDIT FIELDS
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private String cancellationUser;
    private Date cancellationDate;
    private Date endDate;

    @Id
    private ObjectId id;
    private String tenantId;
}
