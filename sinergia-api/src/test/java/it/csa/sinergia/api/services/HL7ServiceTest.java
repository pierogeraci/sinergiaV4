package it.csa.sinergia.api.services;

import ca.uhn.hl7v2.parser.PipeParser;
import ca.uhn.hl7v2.util.Terser;
import it.csa.sinergia.api.config.MllpConfig;
import it.csa.sinergia.api.security.ApiAccessFailure;
import it.csa.sinergia.api.utils.RestTemplateB2B;
import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HL7ServiceTest {
    private final String valid = "MSH|^~\\&|LAB|SITE|SINERGIA|SITE|20261003120000||ADT^A01|control-123|P|2.5\r"
            + "PID|1||12345^^^HOSP^MR||Example^Test||19800101|M\r";
    RestTemplateB2B client;
    HL7ServiceImpl service;
    @BeforeEach void setup() {
        client = mock(RestTemplateB2B.class);
        service = new HL7ServiceImpl(client, new MockEnvironment());
    }
    void result(Object value) {
        when(client.postForObject(any(), any(), any(), eq(Object.class))).thenReturn(value);
    }
    void assertAck(String input, String code) throws Exception {
        Terser ack = new Terser(new PipeParser().parse((String) service.hl7(input)));
        assertEquals(code, ack.get("/MSA-1"));
        assertEquals("control-123", ack.get("/MSA-2"));
    }
    @Test void explicitSuccessAcknowledgedWithSameControlId() throws Exception {
        result(true); assertAck(valid, "AA");
        verify(client, times(1)).postForObject(any(), any(), any(), eq(Object.class));
    }
    @Test void failuresNeverBecomePositiveAck() throws Exception {
        result(false); assertAck(valid, "AE");
        result(null); assertAck(valid, "AE");
        result(java.util.Map.of("success", true)); assertAck(valid, "AE");
        when(client.postForObject(any(), any(), any(), eq(Object.class))).thenThrow(new IllegalStateException());
        assertAck(valid, "AE");
    }
    @Test void unsupportedEventAndMissingPatientRejectedBeforeDownstream() throws Exception {
        assertAck(valid.replace("ADT^A01", "ADT^A03"), "AR");
        assertAck(valid.substring(0, valid.indexOf("PID")), "AR");
        verifyNoInteractions(client);
    }
    @Test void badEnvelopeMissingIdFramingAndBatchRejected() {
        for (String input : new String[]{"nonsense", "", valid.replace("control-123", ""),
                "\u000b" + valid + "\u001c\r", valid + valid, valid.replace("\r", "\n")}) {
            assertEquals(400, assertThrows(ApiAccessFailure.class, () -> service.hl7(input)).getStatus());
        }
        verifyNoInteractions(client);
    }
    @Test void payloadLimitIsEnforced() {
        service = new HL7ServiceImpl(client, new MockEnvironment().withProperty("api.hl7.max-message-bytes", "10"));
        assertEquals(413, assertThrows(ApiAccessFailure.class, () -> service.hl7(valid)).getStatus());
        verifyNoInteractions(client);
    }
    @Test void singleWordAddressDoesNotCrash() throws Exception {
        String input = valid.replace("|M\r", "|M|||Rome^^^^00100^^M\r");
        result(true); assertAck(input, "AA");
    }
    @Test void legacyMllpCannotBeEnabledOrInvokeRules() {
        assertDoesNotThrow(() -> new MllpConfig(false));
        assertThrows(IllegalStateException.class, () -> new MllpConfig(true));
        assertEquals(403, assertThrows(ApiAccessFailure.class, () -> service.hl7mllp(valid)).getStatus());
        verifyNoInteractions(client);
    }
}