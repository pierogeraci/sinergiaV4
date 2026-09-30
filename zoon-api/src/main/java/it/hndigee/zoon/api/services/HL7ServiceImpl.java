package it.hndigee.zoon.api.services;

import ca.uhn.hl7v2.DefaultHapiContext;
import ca.uhn.hl7v2.HL7Exception;
import ca.uhn.hl7v2.model.Message;
import ca.uhn.hl7v2.model.Segment;
import ca.uhn.hl7v2.parser.EncodingCharacters;
import ca.uhn.hl7v2.parser.GenericModelClassFactory;
import ca.uhn.hl7v2.parser.ParserConfiguration;
import ca.uhn.hl7v2.parser.PipeParser;
import ca.uhn.hl7v2.validation.impl.ValidationContextFactory;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.api.utils.ConstantsParameters;
import it.hndigee.zoon.api.utils.ConstantsUrl;
import it.hndigee.zoon.api.utils.RestTemplateB2B;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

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
    private DefaultHapiContext defaultHapiContext;

    @Override
    public Object hl7(String hl7Message) throws HL7Exception {
        HttpHeaders requestHeaders = new HttpHeaders();
        LinkedHashMap<String, Object> map = parseHL7Message(hl7Message);
        LinkedHashMap<String, Object> ruleDTO = getHL7RuleDTO(map);
        return restTemplate.postForObject(ConstantsUrl.Core.EXECUTE_RULE, ruleDTO, requestHeaders, Object.class);
    }

    @Override
    public Object hl7mllp(String hl7Message) throws HL7Exception {
        RestTemplate restTemplate = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        String url = ConstantsParameters.URL_RULES;
        headers.add(ConstantsParameters.KEY_API, environment.getProperty(ConstantsParameters.KEY_APY_VALUE));
        headers.add(ConstantsParameters.KEY_SESSION, environment.getProperty(ConstantsParameters.KEY_APY_VALUE));
        headers.add(ConstantsParameters.DOMAIN_URL, environment.getProperty(ConstantsParameters.DOMAIN_URL_VALUE));
        headers.add(ConstantsParameters.ID_ORGANIZATION, ConstantsParameters.ID_ORGANIZATION_VALUE);
        LinkedHashMap<String, Object> map = parseHL7Message(hl7Message);
        LinkedHashMap<String, Object> ruleDTO = getHL7RuleDTO(map);
        return restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(ruleDTO, headers), Object.class).getBody();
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
            PipeParser pipeParser = new PipeParser();
            defaultHapiContext = new DefaultHapiContext(
                    new ParserConfiguration(),
                    ValidationContextFactory.noValidation(),
                    new GenericModelClassFactory());

            Message message = pipeParser.parse(hl7Message);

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
                String identificativoPersona = clean(getValue(pidSegment, 3, 0), 2);
                String cognomeValue = getValue(pidSegment, 5, 0);
                String cognome = getSplitValue(cognomeValue, 0);
//                String nome = getValue(pidSegment, 5, 1);
                String nome = getSplitValue(cognomeValue, 1);
                String sesso = getValue(pidSegment, 8, 0);
                String dataDiNascita = getValue(pidSegment, 7, 0);
                String codiceFiscale = clean(getValue(pidSegment, 3, 1), 2);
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
                if (!indirizzoResidenza.isEmpty()) {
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

    private String getSplitValue(String addressLine, int index) {
        String[] split = addressLine.split("\\^");
        if (split.length > index) {
            return split[index];
        } else {
            return "";
        }
    }

    private String clean(String value, int nrLastCharRemove) {
        if (value.length() > nrLastCharRemove) {
            return value.substring(0, value.length() - nrLastCharRemove).replaceAll("\\^", "");
        } else {
            return value;
        }
    }

    private String getValue(Segment segment, int i, int i1) throws HL7Exception {
        return defaultHapiContext.getPipeParser().doEncode(segment.getField(i, i1), EncodingCharacters.defaultInstance());
    }

}
