package it.csa.sinergia.engine.infrastructure.persistence.entity;

import it.csa.sinergia.engine.domain.model.ItemActionDTO;
import it.csa.sinergia.engine.domain.model.ItemPermissionsDTO;
import it.csa.sinergia.engine.domain.model.Multilingual;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Document
public class ItemDocument extends BaseSinergiaDocument {

    private String containerId;
    private String processId;
    private String type;
    private LinkedHashMap<String, Object> data = new LinkedHashMap<>();
    private ItemPermissionsDTO permissions = new ItemPermissionsDTO();
    private List<ItemActionDTO> actions = new ArrayList<>();
    private LinkedHashMap<String, List<String>> requiredAsset = new LinkedHashMap<>();
    private Map<String, Object> currentUserInfo = new LinkedHashMap<>();
    private ObjectId sinergiaEntityModelId;
    private TaskSummaryDocument taskSummary;
    /**
     * Padre diretto nella gerarchia a cartelle. {@code null} alla radice. Fonte di verità:
     * {@code sinergiaAncestors} è derivato da questo campo e ricostruibile in caso di incoerenza.
     * Non va mai confuso con {@code containerId}, che è l'id del container KIE/jBPM.
     */
    @org.springframework.data.mongodb.core.mapping.Field(write = org.springframework.data.mongodb.core.mapping.Field.Write.ALWAYS)
    private ObjectId sinergiaParentId;
    /**
     * Catena ordinata degli antenati, dalla radice al padre diretto (ultimo elemento).
     * Vuota alla radice, mai {@code null}. Non contiene l'id dell'item stesso.
     */
    private List<ObjectId> sinergiaAncestors = new ArrayList<>();
    /**
     * Cartelle aggiuntive in cui è collegata questa istanza non-cartella. Non modifica
     * il padre principale né la catena degli antenati; il valore viene aggiornato
     * esclusivamente dalle operazioni server dedicate.
     */
    @org.springframework.data.mongodb.core.mapping.Field(write = org.springframework.data.mongodb.core.mapping.Field.Write.ALWAYS)
    private List<ObjectId> sinergiaLinkedFolderIds = new ArrayList<>();

    public List<Map<String, Object>> getWorkflowPropertyList() {
        return (List<Map<String, Object>>) this.data.get(PROPERTY_WORKFLOW);
    }

    public Map<String, Object> getWorkflow() {
        return getWorkflowPropertyList().get(0);
    }

    public String getWorkflowInstanceId() {
        return String.valueOf(getWorkflow().get(PROPERTY_INSTANCE_ID));
    }

    public String getWorkflowTaskId() {
        return String.valueOf(getWorkflow().get(PROPERTY_TASK_ID));
    }

    public String getTitle() {
        return (String) this.data.get(PROPERTY_TITLE);
    }

    public Multilingual getWorkflowStateMultilingualLabel() {
        return Multilingual.from(getWorkflow().get("state"));
    }
}
