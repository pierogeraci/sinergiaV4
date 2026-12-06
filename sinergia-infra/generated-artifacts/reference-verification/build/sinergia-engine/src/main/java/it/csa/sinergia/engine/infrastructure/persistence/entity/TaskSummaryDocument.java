package it.csa.sinergia.engine.infrastructure.persistence.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@NoArgsConstructor
@Document
public class TaskSummaryDocument extends BaseSinergiaDocument{

    private Long taskId;
    private String name;
    private String subject;
    private String description;
    private String status;
    private Integer priority;
    private Boolean skipable;
    private String actualOwner;
    private String createdBy;
    private Date createdOn;
    private Date activationTime;
    private Date expirationTime;
    private Long processInstanceId;
    private String processId;
    private String containerId;
    private Long parentId;
    private String correlationKey;
    private Integer processType;

    private SinergiaNodeDocument zoonWorkflowNode;

    /** Identificatore tecnico del task fittizio che rappresenta la chiusura del processo. */
    public static final long END_CARD_TASK_ID = -1L;

    /**
     * Indica se il riepilogo è la scheda di chiusura scritta a fine processo. Metodo statico
     * di proposito: un getter booleano finirebbe nella serializzazione JSON del documento.
     */
    public static boolean isEndCard(TaskSummaryDocument summary) {
        return summary != null && summary.getTaskId() != null && summary.getTaskId() == END_CARD_TASK_ID;
    }

    /**
     * Trasforma il riepilogo nella scheda di chiusura. La policy della scheda è esclusivamente
     * quella di {@code policyNode} (nodo End di configurazione): se è null o senza policy la
     * scheda resta senza policy e l'accesso viene negato. La policy dell'ultimo task non viene
     * mai ereditata.
     */
    public TaskSummaryDocument asEndCard(
            TaskSummaryDocument doc,                       // documento già salvato (verrà aggiornato)
            String terminalStatus,                         // "Completed" | "Aborted"
            org.kie.server.api.model.instance.NodeInstance endInst,   // può essere null su Aborted
            org.kie.server.api.model.definition.NodeDefinition endDef,// può essere null su Aborted
            String closedByProfileId,                      // chi ha completato l’ultimo step (opzionale)
            SinergiaNodeDocument policyNode                // nodo End di configurazione (può essere null)
    ) {
        // Nome "umano"
        String endName =
                (endDef != null && endDef.getName() != null && !endDef.getName().isBlank()) ? endDef.getName()
                        : (endInst != null && endInst.getName() != null && !endInst.getName().isBlank()) ? endInst.getName()
                        : ( "Completed".equals(terminalStatus) ? "Process End" : "Process Aborted" );

        // Header/descrizione
        String subject = "Completed".equals(terminalStatus) ? "Process Completed" : "Process Aborted";
        String description = "Completed".equals(terminalStatus)
                ? ("Reached end node" + (endName != null ? (": " + endName) : ""))
                : "Process aborted";

        // Timestamp “di fine”
        java.util.Date endedAt = (endInst != null && endInst.getDate() != null)
                ? endInst.getDate()
                : new java.util.Date();

        // Aggiorna i campi del documento esistente
        doc.setTaskId(END_CARD_TASK_ID);
        doc.setName(endName);
        doc.setSubject(subject);
        doc.setDescription(description);
        doc.setStatus(terminalStatus);
        doc.setPriority(null);
        doc.setSkipable(Boolean.FALSE);
        doc.setActualOwner(closedByProfileId);
        doc.setCreatedBy(doc.getCreatedBy() != null ? doc.getCreatedBy() : "system");
        doc.setCreatedOn(endedAt);
        doc.setActivationTime(endedAt);
        doc.setExpirationTime(null);

        // Mantieni campi di processo già presenti: processInstanceId, processId, containerId, correlationKey, processType, parentId (null)
        doc.setParentId(null);

        // Nodo "di fine": sempre nuovo, mai il nodo del task precedente (porterebbe la sua policy).
        SinergiaNodeDocument z = new SinergiaNodeDocument();
        if (policyNode != null) {
            z.setPolicyId(policyNode.getPolicyId());
            z.setPolicyName(policyNode.getPolicyName());
            z.setPolicyKey(policyNode.getPolicyKey());
        }
        z.setType("Completed".equals(terminalStatus) ? "EndNode" : "ProcessAbort");
        z.setLabel(endName);

        if (endDef != null) {
            z.setUniqueId(endDef.getUniqueId());
            // best-effort: id JBPM può non essere numerico
            try {
                z.setJbpmId(endDef.getId() != null ? endDef.getId().intValue() : null);
            } catch (NumberFormatException ignore) {/* lascio null */}
        } else if (endInst != null && endInst.getNodeId() != null && !endInst.getNodeId().isBlank()) {
            // Nello storico KIE nodeId è lo UniqueId BPMN del nodo raggiunto.
            z.setUniqueId(endInst.getNodeId());
        }
        doc.setZoonWorkflowNode(z);

        return doc;
    }

}
