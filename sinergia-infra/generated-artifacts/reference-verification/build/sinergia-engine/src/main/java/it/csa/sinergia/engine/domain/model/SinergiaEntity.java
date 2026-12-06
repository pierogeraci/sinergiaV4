package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.domain.SinergiaPermission;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

import java.util.*;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.domain.model.SinergiaEntity.SinergiaEntityStatus.PUBLISHED;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaEntity {

    private ObjectId id;
    private String tenantId;
    private ObjectId entityId;
    private String entityName;
    private ObjectId parentId;
    private boolean custom;
    private Multilingual labelSingle;
    private Multilingual labelMulti;
    private String icon;
    private String color;
    private boolean searchable;
    private boolean creatable;
    private ObjectId validationRuleId;
    private ObjectId securityRuleId;
    private ObjectId titleRuleId;
    private SinergiaEntityTemplate templateHtml;
    private String jsScript;
    private ObjectId defaultLayoutId;
    /** Nome tecnico del campo scelto per Apri; null = scelta non configurata.
     * Negli aggiornamenti null conserva la scelta persistita, stringa vuota la rimuove. */
    private String openPropertyName;
    /**
     * Ordine scelto per le colonne delle liste (nomi tecnici), separato dall'ordine dei campi della form.
     * Null = nessun ordine esplicito: le colonne seguono l'ordine naturale delle proprietà. Nelle
     * richieste null conserva l'ordine persistito e una lista vuota lo rimuove. Il campo per Apri e
     * la colonna Cartelle non ne fanno parte; le colonne non elencate seguono in coda.
     */
    private List<String> tableColumnOrder;
    private ObjectId defaultWorkflowId;
    private ArrayList<SinergiaProperty> properties;
    private ArrayList<SinergiaStructuredProperty> structuredProperties;
    private ArrayList<SinergiaJob> jobs;
    private ArrayList<SinergiaContent> contents;
    private ArrayList<SinergiaPermission> permissions;
    private ArrayList<SinergiaAction> actions;
    private ArrayList<Object> tasks;
    private ArrayList<SinergiaPolicy> policies;
    private ArrayList<SinergiaWorkflow> workflows;
    private ArrayList<SinergiaLayout> layouts;
    private boolean sinergiaEntity;
    private boolean sinergiaNote;
    private boolean sinergiaAttachment;
    /** Abilita la gestione tag sull'entità. Sostituisce tagAddable/tagRemovable nei permessi. */
    private boolean sinergiaTag;
    private boolean sinergiaDoc;
    /** Marca l'entità come contenitore navigabile (cartella) lato Client. Non implica ancora una relazione runtime tra item. */
    private boolean sinergiaFolder;
    /**
     * Rende l'entità disponibile come tab nel catalogo del Client. Indipendente dalla
     * pubblicazione: un'entità pubblicata ma non inclusa nel catalogo resta utilizzabile come
     * contenuto di un'altra (creazione dentro una cartella), semplicemente non ha un tab proprio.
     * <p>Nullable di proposito: null significa "non specificato" e vale come visibile, sia per le
     * definizioni salvate prima dell'introduzione del campo sia per le richieste che non lo
     * inviano. In aggiornamento il valore persistito va preservato, non riportato al default.</p>
     */
    private Boolean showInClientCatalog;
    /** Mostra nelle liste del Client le colonne di audit (creato/modificato il/da). Null = non specificato, vale false. */
    private Boolean showAuditColumns;
    /** Null nella richiesta conserva la configurazione; nelle definizioni legacy vale il default. */
    private FoldersColumnConfig foldersColumnConfig;
    private boolean systemEntity;
    private SinergiaEntityStatus status;
    private Date modificationDate;
    private Date creationDate;
    private String creationUser;
    private String modificationUser;




    public enum SinergiaEntityTemplate {
        NOTE,
        ENTITY
    }

    public enum SinergiaEntityStatus {
        DRAFT(0),
        PUBLISHED(1);

        private final int value;

        SinergiaEntityStatus(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }

        public static SinergiaEntityStatus fromValue(int value) {
            for (SinergiaEntityStatus sinergiaEntityStatus : SinergiaEntityStatus.values()) {
                if (sinergiaEntityStatus.value == value) return sinergiaEntityStatus;
            }
            throw new IllegalArgumentException("Unknown status value: " + value);
        }

        public static boolean areNotValidStatusValues(int[] values) {
            Set<Integer> validValues = Arrays.stream(SinergiaEntityStatus.values())
                    .map(SinergiaEntityStatus::getValue)
                    .collect(Collectors.toSet());

            for (int value : values) {
                if (!validValues.contains(value)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * Valore effettivo del flag di catalogo: solo un false esplicito esclude l'entità dai tab.
     * @return true se l'entità può comparire nel catalogo del Client
     */
    public boolean isShownInClientCatalog() {
        return !Boolean.FALSE.equals(this.showInClientCatalog);
    }

    public boolean isAuditColumnsShown() {
        return Boolean.TRUE.equals(this.showAuditColumns);
    }

    public FoldersColumnConfig effectiveFoldersColumnConfig() {
        return FoldersColumnConfig.resolve(foldersColumnConfig, null);
    }

    public Optional<SinergiaWorkflow> getDefaultWorkflow() {
        if (this.status!=null && this.status.getValue() == PUBLISHED.getValue()) {
            for (SinergiaWorkflow workflow : workflows) {
                if (workflow.getId().equals(this.getDefaultWorkflowId())) {
                    return Optional.of(workflow);
                }
            }
        }
        return Optional.empty();
    }

}
