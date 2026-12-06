package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import it.csa.sinergia.engine.domain.model.FoldersColumnConfig;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaEntityDTO {

    @NotEmpty(message = "NOT_EMPTY")
    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String entityName;
    @NotBlank(message = "NOT_BLANK")
    private String parentId;
    private String parentDisplayName;
    @NotNull(message = "NOT_NULL")
    private boolean custom;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelSingleIT;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelSingleEN;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelMultiIT;
    @NotEmpty(message = "NOT_EMPTY")
    private String labelMultiEN;
    @NotEmpty(message = "NOT_EMPTY")
    private String icon;
    @NotEmpty(message = "NOT_EMPTY")
    private String color;
    @NotNull(message = "NOT_NULL")
    private boolean searchable;
    private boolean creatable;
    private String validationRuleId;
    private String validationRuleDisplayName;
    private String securityRuleId;
    private String securityRuleDisplayName;
    private String titleRuleId;
    private String titleRuleDisplayName;
    private String templateHtml;
    private String jsScript;
    private String defaultLayoutId;
    /** Nome tecnico del campo Apri. In update null/omesso conserva; "" rimuove la scelta. */
    private String openPropertyName;
    /**
     * Ordine delle colonne delle liste per nome tecnico. In update null/omesso conserva l'ordine
     * salvato, una lista vuota torna all'ordine naturale. Normalizzato dal server.
     */
    private java.util.List<String> tableColumnOrder;
    private String defaultLayoutDisplayName;
    private String defaultWorkflowId;
    private String defaultWorkflowDisplayName;
    private ArrayList<SinergiaPropertyDTO> properties;
    private ArrayList<SinergiaStructuredPropertyDTO> structuredProperties;
    private ArrayList<SinergiaJobDTO> jobs;
    private ArrayList<SinergiaContentDTO> contents;
    private ArrayList<SinergiaPermissionDTO> permissions;
    private ArrayList<SinergiaActionDTO> actions;
    private ArrayList<Object> tasks;
    private ArrayList<SinergiaPolicyDTO> policies;
    private ArrayList<SinergiaWorkflowDTO> workflows;
    private ArrayList<SinergiaLayoutDTO> layouts;
    private Integer deliveryStatus;
    private boolean sinergiaEntity;
    private boolean sinergiaNote;
    private boolean sinergiaAttachment;
    /** Abilita la gestione tag (checkbox entità, sostituisce tagAddable/tagRemovable nei permessi). */
    private boolean sinergiaTag;
    private boolean sinergiaDoc;
    /** Marca l'entità come contenitore navigabile (cartella) lato Client. */
    private boolean sinergiaFolder;
    /**
     * Inclusione nel catalogo dei tab del Client. Wrapper e non primitivo: un chiamante che non
     * invia il campo (script di seed, client non aggiornato) non deve nascondere l'entità.
     */
    private Boolean showInClientCatalog;
    /** Mostra nelle liste del Client le colonne di audit (creato/modificato il/da). Null = non specificato, vale false. */
    private Boolean showAuditColumns;
    private FoldersColumnConfig foldersColumnConfig;
    private boolean systemEntity;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;

}
