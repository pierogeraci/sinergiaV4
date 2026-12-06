package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@Document(collection = BpmnProcessVersionDocument.COLLECTION)
public class BpmnProcessVersionDocument {

    public static final String COLLECTION = "SinergiaBpmnProcessVersion";
    /** Contatori delle versioni, un documento per processo: {@code _id} = chiave del processo. */
    public static final String COUNTER_COLLECTION = "SinergiaBpmnProcessCounter";

    @Id
    private ObjectId id;
    private String processKey;
    private String name;
    private String status;
    private Integer version;
    private int revision;
    private String bpmn;
    private String svg;
    private List<IssueDocument> validationIssues = new ArrayList<>();
    private String containerId;
    private String failureCode;
    private String failureDetail;
    private String creationUser;
    private Date creationDate;
    private String modificationUser;
    private Date modificationDate;
    private Date publishedDate;
    private Date unpublishedDate;
    private String unpublishedUser;

    @Data
    @NoArgsConstructor
    public static class IssueDocument {
        private String code;
        private String elementId;
        private Map<String, String> params;
        private String severity;
    }
}
