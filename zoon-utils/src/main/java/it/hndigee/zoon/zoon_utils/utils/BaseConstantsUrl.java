package it.hndigee.zoon.zoon_utils.utils;

/**
 * Classe base astratta per le costanti URL dei microservizi Zoon.
 * Ogni servizio estende questa classe con i propri path.
 */
public abstract class BaseConstantsUrl {

    private final String path;

    protected BaseConstantsUrl(String path) {
        this.path = path;
    }

    /**
     * Restituisce la URL base del servizio (es. http://localhost:8088/zoon).
     * Implementata dalle sottoclassi tramite RequestContext.
     */
    public abstract String getBaseUrl();

    /**
     * Restituisce il path relativo della risorsa (es. /entity-types/{entityType}).
     */
    public String getPath() {
        return path;
    }

    /**
     * Restituisce la URL completa: baseUrl + path.
     */
    public String getFullUrl() {
        return getBaseUrl() + path;
    }

    /**
     * Ritorna una nuova istanza con il path sostituito (per URL con template, es. {entityType}).
     * L'implementazione di getBaseUrl() è delegata all'istanza originale.
     */
    public BaseConstantsUrl replace(String target, String replacement) {
        String newPath = path.replace(target, replacement);
        BaseConstantsUrl parent = this;
        return new BaseConstantsUrl(newPath) {
            @Override
            public String getBaseUrl() {
                return parent.getBaseUrl();
            }
        };
    }

    @Override
    public String toString() {
        return path;
    }
}
