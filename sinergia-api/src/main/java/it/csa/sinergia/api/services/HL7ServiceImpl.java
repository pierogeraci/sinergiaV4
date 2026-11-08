package it.csa.sinergia.api.services;

import ca.uhn.hl7v2.AcknowledgmentCode;
import ca.uhn.hl7v2.HL7Exception;
import ca.uhn.hl7v2.model.Message;
import ca.uhn.hl7v2.model.Segment;
import ca.uhn.hl7v2.parser.PipeParser;
import ca.uhn.hl7v2.util.Terser;
import it.csa.sinergia.api.security.ApiAccessFailure;
import it.csa.sinergia.api.utils.ConstantsDoc;
import it.csa.sinergia.api.utils.ConstantsParameters;
import it.csa.sinergia.api.utils.ConstantsUrl;
import it.csa.sinergia.api.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * {@value ConstantsDoc#CLASS_HL7}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class HL7ServiceImpl implements HL7Service {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     */
    @Autowired
    public HL7ServiceImpl(RestTemplateB2B restTemplate, Environment environment) {
        this.restTemplate = restTemplate;
        this.environment = environment;
    }

    private final Environment environment;
    private final RestTemplateB2B restTemplate;

    @Override
    public Object hl7(String hl7Message) throws HL7Exception {
        Message message = parseEnvelope(hl7Message);
        final LinkedHashMap<String, Object> map;
        try {
            map = parseHL7Message(hl7Message);
        } catch (HL7Exception | IllegalArgumentException ex) {
            return ack(message, AcknowledgmentCode.AR, "Invalid or unsupported HL7 message");
        }
        try {
            Object result = restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_RULE,
                    getHL7RuleDTO(map), new HttpHeaders(), Object.class);
            // Only explicit success is acceptance, not a null/map/truthy payload.
            return Boolean.TRUE.equals(result)
                    ? ack(message, AcknowledgmentCode.AA, null)
                    : ack(message, AcknowledgmentCode.AE, "HL7 processing failed");
        } catch (RuntimeException ex) {
            return ack(message, AcknowledgmentCode.AE, "HL7 processing unavailable");
        }
    }

    @Override
    public Object hl7mllp(String hl7Message) throws HL7Exception {
        throw new ApiAccessFailure(403, "UNAUTHENTICATED_MLLP_DISABLED");
    }

    private String ack(Message message, AcknowledgmentCode code, String reason) throws HL7Exception {
        try {
            return message.generateACK(code, reason == null ? null : new HL7Exception(reason)).encode();
        } catch (java.io.IOException ex) {
            throw new ApiAccessFailure(503, "HL7_ACK_UNAVAILABLE");
        }
    }

    private Message parseEnvelope(String input) throws HL7Exception {
        int limit = environment.getProperty("api.hl7.max-message-bytes", Integer.class, 262144);
        if (input == null || input.isBlank()) throw new ApiAccessFailure(400, "INVALID_HL7_MESSAGE");
        if (limit <= 0 || input.length() > limit || input.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > limit)
            throw new ApiAccessFailure(413, "HL7_MESSAGE_TOO_LARGE");
        if (!input.startsWith("MSH|^~\\&|") || input.indexOf('\u000b') >= 0 || input.indexOf('\u001c') >= 0
                || input.indexOf('\u0000') >= 0 || input.indexOf('\n') >= 0
                || input.indexOf("\rMSH") >= 0 || input.contains("\rFHS") || input.contains("\rBHS"))
            throw new ApiAccessFailure(400, "INVALID_HL7_MESSAGE");
        try {
            Message message = new PipeParser().parse(input);
            if (new Terser(message).get("/MSH-10") == null || new Terser(message).get("/MSH-10").isBlank())
                throw new HL7Exception("Missing control ID");
            return message;
        } catch (HL7Exception ex) {
            throw new ApiAccessFailure(400, "INVALID_HL7_MESSAGE");
        }
    }

    private LinkedHashMap<String, Object> getHL7RuleDTO(LinkedHashMap<String, Object> map) {
        LinkedHashMap<String, Object> ruleDTO = new LinkedHashMap<>();
        ruleDTO.put(ConstantsParameters.NAME, ConstantsParameters.HL7);
        LinkedHashMap<String, Object> parameters = new LinkedHashMap<>();
        parameters.put(ConstantsParameters.MAP, map);
        ruleDTO.put(ConstantsParameters.PARAMETERS, parameters);
        ruleDTO.put(ConstantsParameters.ENTITY_ID_LIST, new ArrayList<>());
        return ruleDTO;
    }

    public LinkedHashMap<String, Object> parseHL7Message(String hl7Message) throws HL7Exception {
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        try {
            Message message = parseEnvelope(hl7Message);
            Terser fields = new Terser(message);
            String type = fields.get("/MSH-9-1") + "^" + fields.get("/MSH-9-2");
            java.util.Set<String> supported = java.util.Set.of("ADT^A01", "ADT^A04", "ADT^A08");
            if (!"2.5".equals(fields.get("/MSH-12")) || !supported.contains(type)
                    || !java.util.Arrays.asList("P", "T", "D").contains(fields.get("/MSH-11"))
                    || empty(fields.get("/MSH-3")) || empty(fields.get("/MSH-5"))
                    || empty(fields.get("/PID-3-1")) || empty(fields.get("/PID-5-1")))
                throw new HL7Exception("Unsupported message or missing required fields");

            Segment mshSegment = (Segment) message.get(ConstantsParameters.MSH);
            String sendingApplication = getValue(mshSegment, 3, 0);
            String receivingApplication = getValue(mshSegment, 5, 0);
            String messageType = getValue(mshSegment, 9, 0);
            String messageControlID = getValue(mshSegment, 10, 0);

            LinkedHashMap<String, Object> mshMap = new LinkedHashMap<>();
            mshMap.put("sendingApplication", sendingApplication);
            mshMap.put("receivingApplication", receivingApplication);
            mshMap.put("messageType", messageType);
            mshMap.put("messageControlID", messageControlID);
            map.put("msh", mshMap);

            Segment pidSegment = (Segment) message.get(ConstantsParameters.PID);
            if (pidSegment != null) {
                String identificativoPersona = getSplitValue(getValue(pidSegment, 3, 0), 0);
                String cognomeValue = getValue(pidSegment, 5, 0);
                String cognome = getSplitValue(cognomeValue, 0);
//                String nome = getValue(pidSegment, 5, 1);
                String nome = getSplitValue(cognomeValue, 1);
                String sesso = getValue(pidSegment, 8, 0);
                String dataDiNascita = getValue(pidSegment, 7, 0);
                String codiceFiscale = getSplitValue(getValue(pidSegment, 3, 1), 0);
                String numeroTelefono = getValue(pidSegment, 13, 0);

                String indirizzo1 = getValue(pidSegment, 11, 0);
                String indirizzo2 = getValue(pidSegment, 11, 1);
                String indirizzo3 = getValue(pidSegment, 11, 2);
                String addressLineBR = getAddressLineByCode(indirizzo1, indirizzo2, indirizzo3, "BR");
                String addressLineM = getAddressLineByCode(indirizzo1, indirizzo2, indirizzo3, "M");
//                String addressLineH = getAddressLineByCode(indirizzo1, indirizzo2, indirizzo3, "H");
                String dataDecesso = getValue(pidSegment, 29, 0);

                map.put("identificativoPersona", identificativoPersona);
                map.put("cognome", cognome);
                map.put("nome", nome);
                map.put("sesso", sesso);
                map.put("dataDiNascita", dataDiNascita);
                map.put("comuneNascita", getSplitValue(addressLineBR, 1));
                map.put("codiceFiscale", codiceFiscale);
                map.put("numeroTelefono", numeroTelefono);
                map.put("comune", getSplitValue(addressLineM, 1));

                String indirizzoResidenza = getSplitValue(addressLineM, 0);
                if (indirizzoResidenza.contains(" ")) {
                    map.put("toponimo", indirizzoResidenza.substring(0, indirizzoResidenza.indexOf(" ")));
                } else {
                    map.put("toponimo", "");
                }
                map.put("numeroCivico", indirizzoResidenza.substring(indirizzoResidenza.lastIndexOf(" ") + 1));
                map.put("cap", getSplitValue(addressLineM, 4));
                map.put("dataDecesso", dataDecesso);

//                map.put("certificatoDescrizione", certificatoDescrizione);
//                map.put("certificatoDataInizio", certificatoDataInizio);
//                map.put("codiceAssistito", codiceAssistito);
            }

        } catch (HL7Exception e) {
            log.error(ConstantsParameters.ERROR_PARSE_HL7);
            throw e;
        }

        return map;
    }

    private String getAddressLineByCode(String address1, String address2, String address3, String code) {
        if (address1.endsWith(code))
            return address1;

        if (address2.endsWith(code))
            return address2;

        if (address3.endsWith(code))
            return address3;

        return "";
    }

    private boolean empty(String value) { return value == null || value.isBlank(); }

    private String getSplitValue(String addressLine, int index) {
        String[] split = addressLine.split("\\^");
        if (split.length > index) {
            return split[index];
        } else {
            return "";
        }
    }

    private String getValue(Segment segment, int i, int i1) throws HL7Exception {
        if (segment.getField(i).length <= i1) return "";
        return segment.getField(i, i1).encode();
    }

}
