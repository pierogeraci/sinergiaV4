package it.csa.sinergia.engine.domain.exception;

/**
 * La cartella è stata cancellata ma la rimozione dei collegamenti che la puntavano non è stata
 * completata in tutte le collezioni. I collegamenti residui non mostrano più nulla (la cartella
 * non esiste) e vengono tolti dal job di riparazione della gerarchia.
 */
public class HierarchyLinkCleanupException extends TechnicalException {

    public HierarchyLinkCleanupException(String message, String errorCode, Exception e) {
        super(message, errorCode, e);
    }
}
