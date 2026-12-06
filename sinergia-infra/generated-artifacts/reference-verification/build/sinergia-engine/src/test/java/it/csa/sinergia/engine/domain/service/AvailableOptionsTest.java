package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.utils.AvailableOptions;
import it.csa.sinergia.engine.domain.model.Multilingual;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AvailableOptionsTest {
    @Test void preservesKeysAndTranslatesLabels() {
        var options = AvailableOptions.fromString("PAI (PA Italiana),PAE (PA Estera),PG (Persona Giuridica),PF (Persona Fisica). ");
        assertEquals(4, options.size());
        var last = (Map<?, ?>) options.get(3);
        assertEquals("PF (Persona Fisica).", last.get("key"));
        assertEquals("PF (Persona Fisica).", ((Multilingual) last.get("value")).getEn());
    }
    @Test void parenthesesContainCommas() {
        assertEquals(3, AvailableOptions.fromString("LDAP,Portale (SPID, CIE, eIDAS),PEC").size());
        assertEquals("Portale (SPID, CIE, eIDAS)", ((Map<?, ?>) AvailableOptions.fromString("LDAP,Portale (SPID, CIE, eIDAS),PEC").get(1)).get("key"));
    }
    @Test void emptyValuesAreNotOptions() {
        assertEquals(List.of(), AvailableOptions.fromString(null));
        assertEquals(1, AvailableOptions.fromString(" , A, ").size());
    }
    @Test void ruleObjectsKeepKeysAndMetadata() {
        var result = (Map<?, ?>) AvailableOptions.normalize(Map.of("key", "A", "value", "Alpha", "disabled", true));
        assertEquals("A", result.get("key"));
        assertEquals(true, result.get("disabled"));
        assertEquals("Alpha", ((Multilingual) result.get("value")).getIt());
        assertThrows(IllegalArgumentException.class, () -> AvailableOptions.normalize(Map.of("unexpected", 1)));
    }
}
