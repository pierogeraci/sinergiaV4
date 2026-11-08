package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class SearchMatchFieldLabelsTest {

    @Test
    void describesOnlyMatchingReadableFieldsAndDeduplicatesTheTitle() {
        List<SearchMatchFieldLabels.Field> fields = List.of(
                new SearchMatchFieldLabels.Field("titolo", new Multilingual("Titolo", "Title")),
                new SearchMatchFieldLabels.Field("descrizione", new Multilingual("Descrizione", "Description")),
                new SearchMatchFieldLabels.Field("segreto", new Multilingual("Segreto", "Secret")),
                new SearchMatchFieldLabels.Field("title", new Multilingual("Titolo", "Title")));

        assertThat(SearchMatchFieldLabels.matchingFields(
                Map.of("titolo", "Prova", "descrizione", "Una PROVA.", "segreto", "prova", "title", "Prova"),
                List.of("titolo", "descrizione"), fields,
                Pattern.compile(Pattern.quote("prova"), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)))
                .containsExactly(new Multilingual("Titolo", "Title"),
                        new Multilingual("Descrizione", "Description"));
    }

    @Test
    void matchesStringArraysButNotNonSearchableNestedValuesOrRegexSyntax() {
        List<SearchMatchFieldLabels.Field> fields = List.of(
                new SearchMatchFieldLabels.Field("keywords", new Multilingual("Parole chiave", "Keywords")),
                new SearchMatchFieldLabels.Field("metadata.name", new Multilingual("Nome", "Name")),
                new SearchMatchFieldLabels.Field("object", new Multilingual("Oggetto", "Object")));

        assertThat(SearchMatchFieldLabels.matchingFields(
                Map.of("keywords", List.of("altro", "test.*"),
                        "metadata", Map.of("name", "test.*"),
                        "object", Map.of("internal", "test.*")),
                List.of("keywords", "metadata.name", "object"), fields,
                Pattern.compile(Pattern.quote("test.*"), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)))
                .containsExactly(new Multilingual("Parole chiave", "Keywords"),
                        new Multilingual("Nome", "Name"));
    }

    @Test
    void usesThePropertyNameWhenTheDefinitionHasNoLabel() {
        SinergiaProperty property = new SinergiaProperty();
        property.setPropertyName("descrizione");
        assertThat(SearchMatchFieldLabels.fromProperty(property).label())
                .isEqualTo(new Multilingual("Descrizione", "Description"));

        property.setLabel(new Multilingual("Descrizione", "Descrizione"));
        assertThat(SearchMatchFieldLabels.fromProperty(property).label())
                .isEqualTo(new Multilingual("Descrizione", "Description"));
    }
}