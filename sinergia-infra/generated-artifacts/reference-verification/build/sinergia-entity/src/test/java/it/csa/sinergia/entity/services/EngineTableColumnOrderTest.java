package it.csa.sinergia.entity.services;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineTableColumnOrderTest {

    private static Map<String, Object> payload(Object order) {
        Map<String, Object> dto = new HashMap<>();
        if (order != null) dto.put("tableColumnOrder", order);
        return dto;
    }

    @Test
    void listedColumnsComeFirstInTheChosenOrder() {
        EngineTableColumnOrder order = EngineTableColumnOrder.from(payload(List.of("date", "subject")));
        assertEquals(1L, order.tableOrder("date", true, 105));
        assertEquals(2L, order.tableOrder("subject", true, 101));
    }

    @Test
    void unlistedColumnsFollowInTheNaturalOrder() {
        EngineTableColumnOrder order = EngineTableColumnOrder.from(payload(List.of("date", "subject")));
        long code = order.tableOrder("code", true, 100);
        long note = order.tableOrder("note", true, 103);
        assertTrue(code > 2 && note > code);
    }

    @Test
    void structuredChildrenNeverTakeAListedPosition() {
        EngineTableColumnOrder order = EngineTableColumnOrder.from(payload(List.of("date")));
        assertEquals(108L, order.tableOrder("date", false, 107));
    }

    @Test
    void absentOrEmptyListKeepsTheNaturalOrder() {
        assertEquals(104L, EngineTableColumnOrder.from(payload(null)).tableOrder("code", true, 104));
        assertEquals(104L, EngineTableColumnOrder.from(payload(List.of())).tableOrder("code", true, 104));
        assertEquals(104L, EngineTableColumnOrder.from(payload("code")).tableOrder("code", true, 104));
    }

    @Test
    void invalidEntriesAndDuplicatesAreIgnored() {
        List<Object> raw = new ArrayList<>(Arrays.asList(null, 7, " ", "subject", "subject", "date"));
        EngineTableColumnOrder order = EngineTableColumnOrder.from(payload(raw));
        assertEquals(1L, order.tableOrder("subject", true, 100));
        assertEquals(2L, order.tableOrder("date", true, 100));
    }
}
