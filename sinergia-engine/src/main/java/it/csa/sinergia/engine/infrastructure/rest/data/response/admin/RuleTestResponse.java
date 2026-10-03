package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Risposta esplicita del test di una regola.
 *
 * <p>Gli errori di compilazione o di esecuzione sono risultati attesi di un test e non errori
 * tecnici dell'API: per questo vengono restituiti nel corpo, con {@code success=false}, senza
 * confonderli con un salvataggio fallito.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleTestResponse {

    private boolean success;
    private Object result;
    private String errorType;
    private String message;

    public static RuleTestResponse success(Object result) {
        return new RuleTestResponse(true, result, null, null);
    }

    public static RuleTestResponse failure(String errorType, String message) {
        return new RuleTestResponse(false, null, errorType, message);
    }
}