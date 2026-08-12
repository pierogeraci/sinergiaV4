package it.hndigee.zoon.api.controllers;

import ca.uhn.hl7v2.HL7Exception;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.api.aop.annotations.TrackTime;
import it.hndigee.zoon.api.services.HL7Service;
import it.hndigee.zoon.api.utils.ConstantsDoc;
import it.hndigee.zoon.zoon_utils.utils.ResultResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * {@value ConstantsDoc#CLASS_HL7}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@RestController
@Slf4j
@RequestMapping("/v1/api/hl7")
@Tag(name = ConstantsDoc.CLASS_HL7)
public class HL7Controller {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param service {@value ConstantsDoc#OTHER_PARAM_SERVICE}
     */
    @Autowired
    public HL7Controller(HL7Service service) {
        this.service = service;
    }

    private final HL7Service service;

    /**
     * {@value ConstantsDoc#METHOD_HL7}
     *
     * @param messageHL7 {@value ConstantsDoc#FIELD_GENERIC_OBJECT}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/postMessageHL7/")
    @Operation(description = ConstantsDoc.METHOD_HL7)
    public ResponseEntity<ResultResponse> hl7(@Parameter(description = ConstantsDoc.FIELD_GENERIC_OBJECT, required = true) @RequestBody() String messageHL7) throws HL7Exception, InterruptedException {
        return new ResponseEntity<>(new ResultResponse(null, service.hl7(messageHL7)), HttpStatus.OK);
    }


}
