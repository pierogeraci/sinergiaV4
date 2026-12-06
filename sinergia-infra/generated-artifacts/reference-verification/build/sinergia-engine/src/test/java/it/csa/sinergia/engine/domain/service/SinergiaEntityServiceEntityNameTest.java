package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static it.csa.sinergia.engine.domain.exception.BusinessExceptionErrorCode.INVALID_ENTITY_NAME_ERROR_CODE;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Il nome dell'entità diventa il nome della collection MongoDB: niente spazi né caratteri speciali.
 */
class SinergiaEntityServiceEntityNameTest {

    @ParameterizedTest
    @ValueSource(strings = {"deliveryReceipt", "Documento", "pratica_2", "a", "X1_y"})
    void accettaNomiConformi(String name) {
        assertDoesNotThrow(() -> SinergiaEntityService.validateEntityName(name, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {" deliveryReceipt", "deliveryReceipt ", "delivery Receipt", "", " ",
            "1documento", "_documento", "docu-mento", "docu.mento", "entità", "doc\tumento"})
    void rifiutaNomiNonConformiInCreazione(String name) {
        BusinessRuleViolationException ex = assertThrows(BusinessRuleViolationException.class,
                () -> SinergiaEntityService.validateEntityName(name, null));
        assertEquals(INVALID_ENTITY_NAME_ERROR_CODE, ex.getErrorCode());
    }

    @Test
    void rifiutaNomeNullo() {
        assertThrows(BusinessRuleViolationException.class,
                () -> SinergiaEntityService.validateEntityName(null, null));
    }

    @Test
    void entitaLegacyNonConformeResaSalvabileSeIlNomeNonCambia() {
        assertDoesNotThrow(() -> SinergiaEntityService.validateEntityName(" deliveryReceipt", " deliveryReceipt"));
    }

    @Test
    void rinominaVersoNomeNonConformeRifiutata() {
        assertThrows(BusinessRuleViolationException.class,
                () -> SinergiaEntityService.validateEntityName("delivery Receipt", "deliveryReceipt"));
    }

    @Test
    void rinominaDaLegacyVersoNomeConformeAccettata() {
        assertDoesNotThrow(() -> SinergiaEntityService.validateEntityName("deliveryReceipt", " deliveryReceipt"));
    }
}
