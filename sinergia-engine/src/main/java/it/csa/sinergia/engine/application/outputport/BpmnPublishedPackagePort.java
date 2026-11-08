package it.csa.sinergia.engine.application.outputport;

import java.util.List;

/** Lettura dei BPMN contenuti nel pacchetto (KJAR) già pubblicato, per importarli come bozza. */
public interface BpmnPublishedPackagePort {

    /** Processo contenuto nel pacchetto: file, id del processo BPMN e nome (può essere vuoto). */
    record PackageProcess(String fileName, String processId, String name) {
    }

    /** BPMN di un processo del pacchetto. */
    record PackageContent(String fileName, String processId, String name, String bpmn) {
    }

    /** Processi del pacchetto; vuoto se il pacchetto non è installato. Errore se il pacchetto è illeggibile. */
    List<PackageProcess> list();

    /** Contenuto di un file elencato da {@link #list()}; errore se il file non è nel pacchetto. */
    PackageContent read(String fileName);
}
