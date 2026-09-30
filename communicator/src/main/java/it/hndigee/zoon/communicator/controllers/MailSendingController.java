package it.hndigee.zoon.communicator.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.hndigee.zoon.communicator.aop.annotations.TrackTime;
import it.hndigee.zoon.communicator.model.dto.MailDTO;
import it.hndigee.zoon.communicator.services.SendMailService;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsSwagger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * {@value ConstantsDoc#DOC_CLASS_CONTROLLER_MAIL_SEND}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */

@RestController
@Slf4j
@RequestMapping("/mails")
@Tag(name = ConstantsSwagger.SWAGGER_CONTROLLER_MAIL_SENDING)
public class MailSendingController {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param sendMailService {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public MailSendingController(SendMailService sendMailService) {
        this.sendMailService = sendMailService;
    }

    private final SendMailService sendMailService;

    /**
     * {@value ConstantsDoc#DOC_SAVE}
     *
     * @param mailDTO {@value ConstantsDoc#DOC_USED_POST_DATA}
     * @return ResponseEntity
     */
    @TrackTime
    @PostMapping(value = "/send/")
    @Operation(description = ConstantsSwagger.SWAGGER_SEND_MAIL)
    public ResponseEntity<Boolean> mailSending(@Parameter(description = ConstantsDoc.MAIL_DTO, required = true) @Valid @RequestBody MailDTO mailDTO) {
        return new ResponseEntity<>(sendMailService.sendMail(mailDTO), HttpStatus.OK);
    }

}

