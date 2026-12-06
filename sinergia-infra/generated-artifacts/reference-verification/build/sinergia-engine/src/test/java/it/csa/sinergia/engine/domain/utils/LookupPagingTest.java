package it.csa.sinergia.engine.domain.utils;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LookupPagingTest {
    @Test
    void limitsAreBoundedAndMalformedLimitsFail() {
        assertEquals(20, LookupPaging.limit(null));
        assertEquals(5, LookupPaging.limit(5));
        assertEquals(100, LookupPaging.limit(Integer.MAX_VALUE));
        for (Object input : List.of(0, -1, 1.5, "20", true, Long.MAX_VALUE, Double.NaN))
            assertThrows(IllegalArgumentException.class, () -> LookupPaging.limit(input));
    }

    @Test
    void cursorsRoundTripAndMalformedPositionsFail() {
        for (ObjectId id : new ObjectId[]{null, new ObjectId()}) {
            var position = new LookupPaging.Position("entity", id);
            assertEquals(position, LookupPaging.decode(position.encode()));
        }
        assertNull(LookupPaging.decode(null));
        for (String input : List.of("", "!!", "YWJj", "A".repeat(2049)))
            assertThrows(IllegalArgumentException.class, () -> LookupPaging.decode(input));
    }
}
