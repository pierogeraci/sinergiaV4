package it.hndigee.zoonengine.infrastructure.persistence.entity;

import it.hndigee.zoonengine.domain.model.ZoonEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class ZoonEntityDocument extends BaseZoonDocument {

    private String entityName;
    private ObjectId parentId;
    private boolean custom;
    private String labelSingleIT;
    private String labelMultiIT;
    private String labelSingleEN;
    private String labelMultiEN;
    private String icon;
    private String color;
    private boolean searchable;
    private boolean creatable;
    private ObjectId validationRuleId;
    private ObjectId validationRuleName;
    private ObjectId securityRuleId;
    private ObjectId securityRuleName;
    private ObjectId titleRuleId;
    private ObjectId titleRuleName;
    private String templateHtml;
    private String jsScript;
    private ObjectId defaultLayoutId;
    private ObjectId defaultWorkflowId;
    private ArrayList<ZoonPropertyDocument> properties;
    private ArrayList<ZoonStructuredPropertyDocument> structuredProperties;
    private ArrayList<ZoonJobDocument> jobs;
    private ArrayList<ZoonContentDocument> contents;
    private ArrayList<ZoonPermissionDocument> permissions;
    private ArrayList<ZoonActionDocument> actions;
    private ArrayList<Object> tasks;
    private ArrayList<ZoonPolicyDocument> policies;
    private ArrayList<ZoonWorkflowDocument> workflows;
    private ArrayList<ZoonLayoutDocument> layouts;
    private int version;
    private boolean zoonEntity;
    private boolean zoonNote;
    private boolean zoonAttachment;
    /** Abilita la gestione tag sull'entità. Default false per documenti esistenti senza campo. */
    private boolean zoonTag;
    private boolean zoonDoc;
    /** Marca l'entità come contenitore navigabile (cartella). Default false per documenti esistenti senza campo. */
    private boolean zoonFolder;
    /**
     * Inclusione nel catalogo dei tab del Client. Wrapper e non primitivo: i documenti salvati
     * prima dell'introduzione del campo hanno valore null e devono essere letti come "visibile",
     * altrimenti tutti i tab esistenti sparirebbero al primo avvio.
     */
    private Boolean showInClientCatalog;
    private boolean systemEntity;
    private boolean latestVersion;
    private ZoonEntity.ZoonEntityStatus status;
}
