package it.csa.sinergia.engine.infrastructure.persistence.entity;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.FoldersColumnConfig;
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
public class SinergiaEntityDocument extends BaseSinergiaDocument {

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
    /** Scelta unica per entità, assente nelle definizioni precedenti. */
    private String openPropertyName;
    /** Ordine esplicito delle colonne delle liste; assente nelle definizioni precedenti. */
    private java.util.List<String> tableColumnOrder;
    private ObjectId defaultWorkflowId;
    private ArrayList<SinergiaPropertyDocument> properties;
    private ArrayList<SinergiaStructuredPropertyDocument> structuredProperties;
    private ArrayList<SinergiaJobDocument> jobs;
    private ArrayList<SinergiaContentDocument> contents;
    private ArrayList<SinergiaPermissionDocument> permissions;
    private ArrayList<SinergiaActionDocument> actions;
    private ArrayList<Object> tasks;
    private ArrayList<SinergiaPolicyDocument> policies;
    private ArrayList<SinergiaWorkflowDocument> workflows;
    private ArrayList<SinergiaLayoutDocument> layouts;
    private int version;
    private boolean sinergiaEntity;
    private boolean sinergiaNote;
    private boolean sinergiaAttachment;
    /** Abilita la gestione tag sull'entità. Default false per documenti esistenti senza campo. */
    private boolean sinergiaTag;
    private boolean sinergiaDoc;
    /** Marca l'entità come contenitore navigabile (cartella). Default false per documenti esistenti senza campo. */
    private boolean sinergiaFolder;
    /**
     * Inclusione nel catalogo dei tab del Client. Wrapper e non primitivo: i documenti salvati
     * prima dell'introduzione del campo hanno valore null e devono essere letti come "visibile",
     * altrimenti tutti i tab esistenti sparirebbero al primo avvio.
     */
    private Boolean showInClientCatalog;
    /** Mostra nelle liste del Client le colonne di audit (creato/modificato il/da). Null = non specificato, vale false. */
    private Boolean showAuditColumns;
    private FoldersColumnConfig foldersColumnConfig;
    private boolean systemEntity;
    private boolean latestVersion;
    private SinergiaEntity.SinergiaEntityStatus status;
}
