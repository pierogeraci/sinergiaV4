package it.csa.sinergia.entity.services;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Traduce il layout effettivo inviato dal motore (accordion e posizioni per dispositivo
 * sulla griglia a 12 colonne) nella struttura della form del Client: un fieldset per
 * accordion, l'ordine dei campi e le classi responsive Bootstrap di ogni campo.
 * <p>
 * Se l'ordine dei campi differisce tra dispositivi, ogni campo riceve i token
 * {@code zs-ord-<bp>-N} (N = posizione nel dispositivo): il Client li traduce in CSS {@code order}.
 * <p>
 * Classe pura, senza accesso al database: {@link SyncServiceImpl} applica il piano.
 * <ul>
 *   <li>Dispositivi: mobile = xs, tablet = sm, laptop = md, desktop = lg.</li>
 *   <li>Un campo appartiene al primo accordion in cui compare, cercando nei dispositivi
 *   dal più grande al più piccolo; le posizioni di altri accordion vengono ignorate.</li>
 *   <li>L'ordine nel fieldset segue riga e colonna iniziale del dispositivo più grande in
 *   cui il campo è posizionato.</li>
 *   <li>Per i dispositivi in cui il campo non è posizionato non si emettono classi: vale
 *   la cascata mobile-first di Bootstrap (senza posizione mobile il campo è largo 12).
 *   Anche l'ordine segue la stessa regola dell'editor (D2): il campo eredita la posizione del
 *   dispositivo più piccolo in cui è collocato; solo se non ce n'è uno usa il più vicino fra i più grandi.</li>
 *   <li>Le sezioni seguono {@code row} (a parità, l'ordine del payload); i numeri di riga dei
 *   campi possono avere buchi: conta solo l'uguaglianza fra righe, mai una riga vuota.</li>
 *   <li>Il passaggio a una nuova riga del layout è codificato con i token
 *   {@code zs-rb-<bp>-1|0}: il Client inserisce un'interruzione di riga prima del campo.</li>
 *   <li>I contenuti incorporati si collocano come le proprietà; quelli non collocati non
 *   vanno in "Dettagli" ma restano nella sezione "Allegato" gestita dalla sync degli asset.</li>
 * </ul>
 */
public final class EngineLayoutFormPlanner {

    /** Fieldset di riserva per le proprietà non posizionate (stesso nome della form senza layout). */
    public static final String FALLBACK_FIELDSET = "Dettagli";
    /** Fieldset gestito dalla sincronizzazione degli asset: mai generato né cancellato qui. */
    public static final String ASSET_FIELDSET = "Allegato";

    static final String STYLE_HALF = "col-xs-12 col-sm-12 col-md-6 col-lg-6";
    static final String STYLE_FULL = "col-xs-12 col-sm-12 col-md-12 col-lg-12";

    private static final List<String> DEVICES = List.of("mobile", "tablet", "laptop", "desktop");
    private static final List<String> BREAKPOINTS = List.of("xs", "sm", "md", "lg");
    private static final int COLUMNS = 12;

    private EngineLayoutFormPlanner() {
    }

    /** Fieldset da generare. */
    public static final class FieldsetPlan {
        private final String name;
        private final String labelIt;
        private final String labelEn;
        private final int order;
        private final List<String> fields;

        FieldsetPlan(String name, String labelIt, String labelEn, int order, List<String> fields) {
            this.name = name;
            this.labelIt = labelIt;
            this.labelEn = labelEn;
            this.order = order;
            this.fields = Collections.unmodifiableList(new ArrayList<>(fields));
        }

        public String name() { return name; }
        public String labelIt() { return labelIt; }
        public String labelEn() { return labelEn; }
        public int order() { return order; }
        public List<String> fields() { return fields; }
    }

    /** Piano completo: fieldset ordinati, stile e ordine di form per proprietà di primo livello. */
    public static final class FormPlan {
        private final List<FieldsetPlan> fieldsets;
        private final Map<String, String> styles;
        private final Map<String, Long> formOrders;

        FormPlan(List<FieldsetPlan> fieldsets, Map<String, String> styles, Map<String, Long> formOrders) {
            this.fieldsets = fieldsets;
            this.styles = styles;
            this.formOrders = formOrders;
        }

        public List<FieldsetPlan> fieldsets() { return fieldsets; }
        public Map<String, String> styles() { return styles; }
        public Map<String, Long> formOrders() { return formOrders; }

        /** True se il campo (proprietà o contenuto) è collocato in una sezione del layout. */
        public boolean isPlaced(String name) {
            FieldsetPlan fieldset = fieldsetOf(name);
            return fieldset != null && !FALLBACK_FIELDSET.equals(fieldset.name());
        }

        /** Fieldset che contiene la proprietà, o null. */
        public FieldsetPlan fieldsetOf(String name) {
            for (FieldsetPlan f : fieldsets) {
                if (f.fields().contains(name)) return f;
            }
            return null;
        }
    }

    private static final class Placement {
        private final int row;
        private final int startingCol;
        private final int endingCol;

        Placement(int row, int startingCol, int endingCol) {
            this.row = row;
            this.startingCol = startingCol;
            this.endingCol = endingCol;
        }

        int row() { return row; }
        int startingCol() { return startingCol; }
        int endingCol() { return endingCol; }
    }

    /**
     * @param layout          mappa "layout" del payload del motore (non nulla)
     * @param topLevelNames   nomi delle proprietà di primo livello, nell'ordine del payload
     * @param structureNames  nomi delle proprietà strutturate (stile di riserva a tutta larghezza)
     */
    public static FormPlan plan(Map<String, Object> layout, List<String> topLevelNames, Set<String> structureNames) {
        return plan(layout, topLevelNames, structureNames, List.of());
    }

    /**
     * @param contentNames nomi dei contenuti incorporati: collocabili come le proprietà, ma se non
     *                     collocati non entrano nel fieldset di riserva "Dettagli"
     */
    @SuppressWarnings("unchecked")
    public static FormPlan plan(Map<String, Object> layout, List<String> topLevelNames, Set<String> structureNames,
                                List<String> contentNames) {
        List<Map<String, Object>> accordions = new ArrayList<>();
        Object accordionsObj = layout.get("accordions");
        if (accordionsObj instanceof List) {
            for (Object item : (List<?>) accordionsObj) {
                if (item instanceof Map) accordions.add((Map<String, Object>) item);
            }
        }
        accordions.sort(Comparator.comparingInt(a -> intValue(a.get("row"), 0)));

        // Una proprietà omonima di un contenuto vince: il nome identifica un solo campo della form.
        List<String> placeable = new ArrayList<>(topLevelNames);
        for (String content : contentNames) {
            if (!placeable.contains(content)) placeable.add(content);
        }
        Set<String> known = new LinkedHashSet<>(placeable);
        // accordion index -> device -> name -> placement (prima occorrenza)
        List<Map<String, Map<String, Placement>>> placements = new ArrayList<>();
        for (Map<String, Object> accordion : accordions) {
            Map<String, Map<String, Placement>> byDevice = new HashMap<>();
            Object devicesObj = accordion.get("devices");
            for (String device : DEVICES) {
                Map<String, Placement> byName = new LinkedHashMap<>();
                Object componentsObj = devicesObj instanceof Map ? ((Map<?, ?>) devicesObj).get(device) : null;
                if (componentsObj instanceof List) {
                    for (Object c : (List<?>) componentsObj) {
                        if (!(c instanceof Map)) continue;
                        Map<?, ?> component = (Map<?, ?>) c;
                        Object name = component.get("name");
                        if (!(name instanceof String)) continue;
                        String n = (String) name;
                        if (!known.contains(n) || byName.containsKey(n)) continue;
                        byName.put(n, new Placement(intValue(component.get("row"), 0),
                                intValue(component.get("startingCol"), 1), intValue(component.get("endingCol"), COLUMNS)));
                    }
                }
                byDevice.put(device, byName);
            }
            placements.add(byDevice);
        }

        // Appartenenza: dispositivi dal più grande al più piccolo, accordion nell'ordine.
        Map<String, Integer> owner = new HashMap<>();
        for (int d = DEVICES.size() - 1; d >= 0; d--) {
            for (int a = 0; a < placements.size(); a++) {
                for (String name : placements.get(a).get(DEVICES.get(d)).keySet()) {
                    owner.putIfAbsent(name, a);
                }
            }
        }

        List<FieldsetPlan> fieldsets = new ArrayList<>();
        Map<String, String> styles = new HashMap<>();
        Map<String, Long> formOrders = new HashMap<>();
        Set<String> usedNames = new HashSet<>(Set.of(FALLBACK_FIELDSET, ASSET_FIELDSET));
        long formOrder = 0L;
        for (int a = 0; a < accordions.size(); a++) {
            final int accordionIndex = a;
            Map<String, Map<String, Placement>> byDevice = placements.get(a);
            List<String> fields = new ArrayList<>(placeable.stream()
                    .filter(name -> Objects.equals(owner.get(name), accordionIndex)).collect(Collectors.toList()));
            if (fields.isEmpty()) continue;
            // Stable sort: on ties the payload order is kept.
            fields.sort(Comparator.comparingInt((String name) -> referencePlacement(byDevice, name).row())
                    .thenComparingInt(name -> referencePlacement(byDevice, name).startingCol()));

            Map<String, StringBuilder> classes = new HashMap<>();
            for (String name : fields) classes.put(name, new StringBuilder());
            // Ordine per dispositivo: i campi non posizionati ereditano la posizione (D2).
            List<List<String>> deviceOrders = new ArrayList<>();
            for (int d = 0; d < DEVICES.size(); d++) {
                final int device = d;
                List<String> sorted = new ArrayList<>(fields);
                sorted.sort(Comparator.comparingInt((String name) -> inheritedPlacement(byDevice, device, name).row())
                        .thenComparingInt(name -> inheritedPlacement(byDevice, device, name).startingCol()));
                deviceOrders.add(sorted);
            }
            boolean orderDiffers = false;
            for (int d = 1; d < DEVICES.size(); d++) {
                if (!deviceOrders.get(d).equals(deviceOrders.get(0))) orderDiffers = true;
            }
            for (int d = 0; d < DEVICES.size(); d++) {
                Map<String, Placement> devicePlacements = byDevice.get(DEVICES.get(d));
                String bp = BREAKPOINTS.get(d);
                Integer previousRow = null;
                int previousEnd = 0;
                for (String name : deviceOrders.get(d)) {
                    StringBuilder css = classes.get(name);
                    if (orderDiffers) {
                        appendClass(css, "zs-ord-" + bp + "-" + deviceOrders.get(d).indexOf(name));
                    }
                    Placement p = devicePlacements.get(name);
                    if (p == null) {
                        if (d == 0) css.append(css.length() > 0 ? " col-12" : "col-12");
                        continue;
                    }
                    int start = clamp(p.startingCol(), 1, COLUMNS);
                    int end = clamp(Math.max(p.endingCol(), start), start, COLUMNS);
                    int width = end - start + 1;
                    boolean sameRow = previousRow != null && previousRow.intValue() == p.row() && start > previousEnd;
                    int offset = sameRow ? start - 1 - previousEnd : start - 1;
                    boolean rowBreak = previousRow != null && !sameRow;
                    String suffix = d == 0 ? "" : "-" + bp;
                    appendClass(css, "col" + suffix + "-" + width);
                    if (d > 0 || offset > 0) appendClass(css, "offset" + suffix + "-" + offset);
                    appendClass(css, "zs-rb-" + bp + "-" + (rowBreak ? 1 : 0));
                    previousRow = p.row();
                    previousEnd = end;
                }
            }
            for (String name : fields) {
                styles.put(name, classes.get(name).toString());
                formOrders.put(name, formOrder++);
            }
            Map<String, Object> accordion = accordions.get(a);
            String name = uniqueName(stringValue(accordion.get("name"), "Sezione " + (a + 1)), usedNames);
            fieldsets.add(new FieldsetPlan(name,
                    stringValue(accordion.get("labelIt"), name),
                    stringValue(accordion.get("labelEn"), name),
                    fieldsets.size(), fields));
        }

        // Il layout decide cosa mostra la form: le proprietà che non colloca restano fuori (nessun
        // fieldset, quindi non disegnate). "Dettagli" resta solo come form di base quando il layout
        // non colloca alcuna proprietà, cioè quando equivale a non avere un layout.
        List<String> unplaced = topLevelNames.stream().filter(name -> !owner.containsKey(name)).collect(Collectors.toList());
        boolean anyPropertyPlaced = topLevelNames.stream().anyMatch(owner::containsKey);
        if (!unplaced.isEmpty() && !anyPropertyPlaced) {
            for (String name : unplaced) {
                styles.put(name, structureNames.contains(name) ? STYLE_FULL : STYLE_HALF);
                formOrders.put(name, formOrder++);
            }
            fieldsets.add(new FieldsetPlan(FALLBACK_FIELDSET, "Dettagli", "Details", fieldsets.size(), unplaced));
        }
        return new FormPlan(fieldsets, styles, formOrders);
    }

    private static Placement referencePlacement(Map<String, Map<String, Placement>> byDevice, String name) {
        for (int d = DEVICES.size() - 1; d >= 0; d--) {
            Placement p = byDevice.get(DEVICES.get(d)).get(name);
            if (p != null) return p;
        }
        return new Placement(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    /**
     * Posizione con cui un campo partecipa all'ordine di un dispositivo: la propria, altrimenti quella
     * del dispositivo più piccolo più vicino (come la cascata Bootstrap delle larghezze), altrimenti
     * quella del più grande più vicino.
     */
    private static Placement inheritedPlacement(Map<String, Map<String, Placement>> byDevice, int device, String name) {
        for (int d = device; d >= 0; d--) {
            Placement p = byDevice.get(DEVICES.get(d)).get(name);
            if (p != null) return p;
        }
        for (int d = device + 1; d < DEVICES.size(); d++) {
            Placement p = byDevice.get(DEVICES.get(d)).get(name);
            if (p != null) return p;
        }
        return new Placement(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    private static String uniqueName(String base, Set<String> used) {
        String name = base;
        int counter = 2;
        while (used.contains(name)) {
            name = base + " (" + counter++ + ")";
        }
        used.add(name);
        return name;
    }

    private static void appendClass(StringBuilder css, String value) {
        if (css.length() > 0) css.append(' ');
        css.append(value);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int intValue(Object value, int defaultValue) {
        if (value instanceof Number) return ((Number) value).intValue();
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private static String stringValue(Object value, String defaultValue) {
        return value instanceof String && !((String) value).isBlank() ? (String) value : defaultValue;
    }
}
