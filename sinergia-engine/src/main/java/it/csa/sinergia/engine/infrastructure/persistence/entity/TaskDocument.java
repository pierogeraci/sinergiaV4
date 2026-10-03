package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class TaskDocument extends BaseSinergiaDocument {

    @Field
    private Long jbpmId;
    @Field
    private String name;
    @Field
    private String subject;
    @Field
    private String description;
    @Field
    private String status;
    @Field
    private Integer priority;
    @Field
    private Boolean skippable;
    @Field
    private String actualOwner;
    @Field
    private Date activationTime;
    @Field
    private Date expirationTime;
    @Field
    private Long processInstanceId;
    @Field
    private String processId;
    @Field
    private String containerId;
    @Field
    private String parentId;
    @Field
    private String correlationKey;
    @Field
    private Long processType;


}
