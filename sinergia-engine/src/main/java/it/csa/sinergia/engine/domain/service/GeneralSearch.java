package it.csa.sinergia.engine.domain.service;

import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaEntity;
import it.csa.sinergia.engine.domain.model.SinergiaProperty;
import it.csa.sinergia.engine.domain.model.SinergiaStructuredProperty;
import it.csa.sinergia.engine.domain.model.search.LookupFilterExpression;
import it.csa.sinergia.engine.domain.model.search.SearchFilter;
import it.csa.sinergia.engine.domain.model.search.SearchLogicalCondition;
import it.csa.sinergia.engine.domain.model.search.SearchOperationType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Campo «Cerca»: il testo è diviso in termini e ogni termine deve comparire in almeno un campo
 * ricercabile dell'entità (anche campi diversi per termini diversi). Una frase fra virgolette
 * resta un termine unico.
 *
 * <p>Campi considerati: titolo, proprietà ricercabili di tipo testo, numero, data e riferimento
 * (di primo livello e dentro i gruppi strutturati, salvati come {@code data.<gruppo>.<figlio>}).
 * Numeri e date sono confrontati solo con termini che possono esserlo, così un termine alfabetico
 * non paga la conversione dei valori. Dei riferimenti si cerca la rappresentazione salvata
 * nell'item (titolo e descrizione breve), senza leggere l'entità destinazione.</p>
 */
final class GeneralSearch {

    /** Oltre questo numero i termini in più sono ignorati: ogni termine è un gruppo della query. */
    static final int MAX_TERMS = 10;

    private static final Pattern TOKEN = Pattern.compile("\"([^\"]+)\"|(\\S+)");
    private static final Pattern PATH_SEGMENT = Pattern.compile("[\\p{L}\\p{N}_]+");
    private static final Pattern NUMBER_TERM = Pattern.compile("[-+]?[\\d.,]*\\d[\\d.,]*");
    private static final Pattern DATE_TERM = Pattern.compile("\\d{4}|[\\dTZ.:/-]*\\d[/:-][\\dTZ.:/-]*");
    /** Parti della rappresentazione salvata in un riferimento. */
    private static final List<String> REFERENCE_SUFFIXES = List.of("title", "repr.it", "repr.en");

    /** Campo ricercabile: percorso sotto {@code data}, tipo ed etichetta da mostrare. */
    record SearchField(String path, SinergiaProperty.ZoonPropertyType type, SearchMatchFieldLabels.Field label) { }

    private GeneralSearch() {}

    /** Termini distinti del testo, nell'ordine di scrittura. */
    static List<String> terms(String text) {
        if (text == null) {
            return List.of();
        }
        Map<String, String> distinct = new LinkedHashMap<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find() && distinct.size() < MAX_TERMS) {
            String term = (matcher.group(1) != null ? matcher.group(1) : matcher.group(2)).trim();
            // Virgolette spaiate non sono un termine da cercare.
            term = matcher.group(1) != null ? term : term.replace("\"", "");
            if (!term.isEmpty()) {
                distinct.putIfAbsent(term.toLowerCase(Locale.ROOT), term);
            }
        }
        return new ArrayList<>(distinct.values());
    }

    /** Campi ricercabili dell'entità; il titolo c'è sempre, quindi la lista non è mai vuota. */
    static List<SearchField> fields(SinergiaEntity entity) {
        List<SearchField> fields = new ArrayList<>();
        if (entity != null && entity.getProperties() != null) {
            entity.getProperties().forEach(property -> add(fields, null, property));
        }
        // Il titolo persistito può contenere testo che nessuna proprietà riporta ed è comunque
        // il valore mostrato in elenco.
        fields.add(new SearchField("title", SinergiaProperty.ZoonPropertyType.STRING,
                new SearchMatchFieldLabels.Field("title", new Multilingual("Titolo", "Title"))));
        if (entity != null && entity.getStructuredProperties() != null) {
            for (SinergiaStructuredProperty group : entity.getStructuredProperties()) {
                if (group == null || group.getProperties() == null || !validSegments(group.getName())) {
                    continue;
                }
                group.getProperties().forEach(property -> add(fields, group.getName(), property));
            }
        }
        return fields;
    }

    private static void add(List<SearchField> fields, String group, SinergiaProperty property) {
        if (property == null || !property.isSearchable() || property.getType() == null
                || !validSegments(property.getPropertyName())
                || property.getType() == SinergiaProperty.ZoonPropertyType.BOOLEAN) {
            return;
        }
        String name = property.getPropertyName();
        String path = group == null ? name : group + "." + name;
        Multilingual label = SearchMatchFieldLabels.fromProperty(property).label();
        // Chiave di visibilità: la proprietà stessa, anche quando sta in un gruppo.
        if (property.getType() == SinergiaProperty.ZoonPropertyType.WEAKREFERENCE) {
            for (String suffix : REFERENCE_SUFFIXES) {
                fields.add(new SearchField(path + "." + suffix, property.getType(),
                        new SearchMatchFieldLabels.Field(path + "." + suffix, label, name)));
            }
        } else {
            fields.add(new SearchField(path, property.getType(),
                    new SearchMatchFieldLabels.Field(path, label, name)));
        }
    }

    private static boolean validSegments(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }
        for (String segment : name.split("\\.", -1)) {
            if (!PATH_SEGMENT.matcher(segment).matches()) {
                return false;
            }
        }
        return true;
    }

    /** Alternative sui campi dell'entità per un termine (senza id, tag e file, aggiunti dal chiamante). */
    static List<LookupFilterExpression> fieldAlternatives(List<SearchField> fields, String term) {
        boolean numeric = NUMBER_TERM.matcher(term).matches();
        boolean dateLike = DATE_TERM.matcher(term).matches();
        List<LookupFilterExpression> alternatives = new ArrayList<>();
        for (SearchField field : fields) {
            String path = "data." + field.path();
            switch (field.type()) {
                case STRING, WEAKREFERENCE -> alternatives.add(leaf(path, SearchOperationType.CONTAINS, term));
                case LONG, DOUBLE -> {
                    if (numeric) {
                        alternatives.add(leaf(path, SearchOperationType.SCALAR_CONTAINS, term.replace(',', '.')));
                    }
                }
                case DATE -> {
                    if (dateLike) {
                        alternatives.add(leaf(path, SearchOperationType.DATE_CONTAINS, term));
                    }
                }
                default -> { }
            }
        }
        return alternatives;
    }

    static LookupFilterExpression leaf(String path, SearchOperationType operation, Object value) {
        return LookupFilterExpression.leaf(new SearchFilter(path, operation, SearchLogicalCondition.AND_MANDATORY, value));
    }
}
