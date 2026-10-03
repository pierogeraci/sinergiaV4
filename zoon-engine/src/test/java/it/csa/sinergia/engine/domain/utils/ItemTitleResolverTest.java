package it.csa.sinergia.engine.domain.utils;

import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica la precedenza fra il titolo ricavato dalle proprietà dell'entità e il campo
 * {@code data.title}, che i percorsi di salvataggio esterni al built-in non aggiornano e che
 * quindi può contenere il residuo di un salvataggio precedente.
 */
class ItemTitleResolverTest {

    private SinergiaEntity entityWithProperties(String... searchablePropertyNames) {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        ArrayList<SinergiaProperty> properties = new ArrayList<>();
        for (String propertyName : searchablePropertyNames) {
            SinergiaProperty property = new SinergiaProperty();
            property.setPropertyName(propertyName);
            property.setSearchable(true);
            property.setType(SinergiaProperty.ZoonPropertyType.STRING);
            properties.add(property);
        }
        sinergiaEntity.setProperties(properties);
        return sinergiaEntity;
    }

    @Test
    @DisplayName("La proprietà vince sul titolo residuo: in elenco si vede il valore corrente")
    void should_prefer_the_property_over_a_stale_title() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", "titolo del salvataggio precedente");
        data.put("titolo", "titolo corrente");

        assertThat(ItemTitleResolver.resolve(data, entityWithProperties("titolo"))).isEqualTo("titolo corrente");
    }

    @Test
    @DisplayName("Nessuna proprietà valorizzata: si ricade sul titolo presente nei dati")
    void should_fall_back_to_the_stored_title() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", "titolo memorizzato");
        data.put("titolo", "  ");

        assertThat(ItemTitleResolver.resolve(data, entityWithProperties("titolo"))).isEqualTo("titolo memorizzato");
    }

    @Test
    @DisplayName("Prima proprietà vuota: si passa alla successiva")
    void should_use_the_first_non_blank_property() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("titolo", "");
        data.put("descrizione", "descrizione valorizzata");

        assertThat(ItemTitleResolver.resolve(data, entityWithProperties("titolo", "descrizione")))
                .isEqualTo("descrizione valorizzata");
    }

    @Test
    @DisplayName("Entità con regola del titolo: vince il titolo salvato, non la proprietà")
    void should_prefer_the_stored_title_when_a_title_rule_is_configured() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", "DOC-001 Contratto");
        data.put("titolo", "Contratto");

        SinergiaEntity sinergiaEntity = entityWithProperties("titolo");
        sinergiaEntity.setTitleRuleId(new ObjectId());

        // il titolo salvato è quello prodotto dalla regola: qui non è rieseguibile e mostrarne
        // un altro scollegherebbe l'elenco da ordinamento e ricerca
        assertThat(ItemTitleResolver.resolve(data, sinergiaEntity)).isEqualTo("DOC-001 Contratto");
    }

    @Test
    @DisplayName("Entità con regola del titolo ma titolo non ancora salvato: si ricade sulla proprietà")
    void should_fall_back_to_the_property_when_the_rule_title_is_missing() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("titolo", "Contratto");

        SinergiaEntity sinergiaEntity = entityWithProperties("titolo");
        sinergiaEntity.setTitleRuleId(new ObjectId());

        assertThat(ItemTitleResolver.resolve(data, sinergiaEntity)).isEqualTo("Contratto");
    }

    @Test
    @DisplayName("resolveFromProperties ignora del tutto il titolo residuo")
    void should_ignore_the_stored_title_when_resolving_from_properties() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("title", "titolo del salvataggio precedente");

        assertThat(ItemTitleResolver.resolveFromProperties(data, entityWithProperties("titolo"))).isNull();
    }

    @Test
    @DisplayName("Proprietà non ricercabili o non stringa non sono candidate a titolo")
    void should_ignore_properties_that_cannot_hold_a_title() {
        SinergiaEntity sinergiaEntity = new SinergiaEntity();
        SinergiaProperty notSearchable = new SinergiaProperty();
        notSearchable.setPropertyName("interno");
        notSearchable.setSearchable(false);
        notSearchable.setType(SinergiaProperty.ZoonPropertyType.STRING);
        SinergiaProperty notAString = new SinergiaProperty();
        notAString.setPropertyName("importo");
        notAString.setSearchable(true);
        notAString.setType(SinergiaProperty.ZoonPropertyType.LONG);
        sinergiaEntity.setProperties(new ArrayList<>(List.of(notSearchable, notAString)));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("interno", "valore interno");
        data.put("importo", 42);

        assertThat(ItemTitleResolver.hasTitleProperty(sinergiaEntity)).isFalse();
        assertThat(ItemTitleResolver.resolveFromProperties(data, sinergiaEntity)).isNull();
    }

    @Test
    @DisplayName("Entità o dati assenti: nessun titolo e nessuna eccezione")
    void should_return_null_when_there_is_nothing_to_resolve() {
        assertThat(ItemTitleResolver.resolve(null, entityWithProperties("titolo"))).isNull();
        assertThat(ItemTitleResolver.resolve(new LinkedHashMap<>(), null)).isNull();
        assertThat(ItemTitleResolver.hasTitleProperty(null)).isFalse();
    }
}
