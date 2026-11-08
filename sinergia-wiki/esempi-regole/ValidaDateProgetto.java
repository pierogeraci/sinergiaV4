import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import it.csa.sinergia.engine.domain.model.Item;

public class ValidaDateProgetto {
    public List run(Map parameters) {
        List errors = new ArrayList();
        List items = (List) parameters.get("itemList");
        if (items == null || items.size() != 1) {
            throw new IllegalArgumentException("La validazione richiede un item.");
        }

        Item item = (Item) items.get(0);
        Object inizio = item.getPropertyValue("dataInizio");
        Object fine = item.getPropertyValue("dataFine");

        if (assente(inizio) || assente(fine)) {
            return errors;
        }

        try {
            if (!leggiData(fine).isAfter(leggiData(inizio))) {
                errors.add("La data fine deve essere successiva alla data inizio.");
            }
        } catch (DateTimeParseException e) {
            errors.add("Data inizio o data fine non valida.");
        }

        return errors;
    }

    private boolean assente(Object value) {
        return value == null || value.toString().trim().length() == 0;
    }

    private Instant leggiData(Object value) {
        if (value instanceof Date) {
            return ((Date) value).toInstant();
        }
        String text = value.toString().trim();
        if (text.length() == 10) {
            return LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC).toInstant();
        }
        return OffsetDateTime.parse(text).toInstant();
    }
}