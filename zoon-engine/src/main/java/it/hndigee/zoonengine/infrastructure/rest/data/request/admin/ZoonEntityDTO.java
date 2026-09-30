package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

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
public class ZoonEntityDTO {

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
    private String defaultLayoutDisplayName;
    private String defaultWorkflowId;
    private String defaultWorkflowDisplayName;
    private ArrayList<ZoonPropertyDTO> properties;
    private ArrayList<ZoonStructuredPropertyDTO> structuredProperties;
    private ArrayList<ZoonJobDTO> jobs;
    private ArrayList<ZoonContentDTO> contents;
    private ArrayList<ZoonPermissionDTO> permissions;
    private ArrayList<ZoonActionDTO> actions;
    private ArrayList<Object> tasks;
    private ArrayList<ZoonPolicyDTO> policies;
    private ArrayList<ZoonWorkflowDTO> workflows;
    private ArrayList<ZoonLayoutDTO> layouts;
    private Integer deliveryStatus;
    private boolean zoonEntity;
    private boolean zoonNote;
    private boolean zoonAttachment;
    /** Abilita la gestione tag (checkbox entità, sostituisce tagAddable/tagRemovable nei permessi). */
    private boolean zoonTag;
    private boolean zoonDoc;
    /** Marca l'entità come contenitore navigabile (cartella) lato Client. */
    private boolean zoonFolder;
    /**
     * Inclusione nel catalogo dei tab del Client. Wrapper e non primitivo: un chiamante che non
     * invia il campo (script di seed, client non aggiornato) non deve nascondere l'entità.
     */
    private Boolean showInClientCatalog;
    private boolean systemEntity;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;

}
