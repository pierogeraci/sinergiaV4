package it.hndigee.zoonengine.infrastructure.communication;

//import it.hndigee.zoon.api.Configuration;

import it.hndigee.zoonengine.application.outputport.CommunicationOutputPort;
import it.hndigee.zoonengine.application.outputport.RestTemplateOutputPort;
import it.hndigee.zoonengine.domain.model.UserProfileNotificationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;


@Component
@RequiredArgsConstructor
public class CommunicationAdapter implements CommunicationOutputPort {

    @Value("microservice.core")
    private String hostCore;
    private final RestTemplateOutputPort restTemplateOutputPort;

    @Override
    public void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, Map<String, Object> objectMap) {
        Map<String, String> headers = new HashMap<>();
        headers.put("emailAddress", emailAddress);
        headers.put("language", language);
        headers.put("cc", cc);
        headers.put("bcc", bcc);
        headers.put("subject", subject);
        headers.put("tpl_inv_cfz", tpl_inv_cfz);
        headers.put("templateName", templateName);
        // headers.put("idOrganization", Configuration.getIdOrganization().toString());
        restTemplateOutputPort.post(hostCore + "/core/fullMail/", headers, objectMap, Boolean.class);
    }


    @Override
    public void sendGenericMail(String emailAdress, String firstName, String lastName, String testo) {
        String userReciverName = firstName + " " + lastName;
        Map<String, Object> mapTemplateMail = new HashMap<>();
        mapTemplateMail.put("destinatario", userReciverName);
        mapTemplateMail.put("text", testo);

        sendRestTemplate(emailAdress, "it", "GENERIC", mapTemplateMail);

    }

    @Override
    public void sendApprovalMail(String userSenderName, String userReciverName, String entityName, String emailRevicer) {
        Map<String, Object> mapTemplateMail = new HashMap<>();
        mapTemplateMail.put("destinatario", userReciverName);
        mapTemplateMail.put("mittente", userSenderName);
        mapTemplateMail.put("entity", entityName);

        sendRestTemplate(emailRevicer, "it", "APPROVAL", mapTemplateMail);
    }

    @Override
    public void sendMailTextAndTemplate(String emailReciver, String testo, String templateName) {
        Map<String, Object> mapTemplateMail = new HashMap<>();
        mapTemplateMail.put("destinatario", emailReciver);
        mapTemplateMail.put("text", testo);
        sendRestTemplate(emailReciver, "it", templateName, mapTemplateMail);
    }

    @Override
    public void sendMailTemplate(String emailReciver, String templateName) {

        Map<String, Object> mapTemplateMail = new HashMap<>();
        mapTemplateMail.put("destinatario", emailReciver);

        sendRestTemplate(emailReciver, "it", templateName, mapTemplateMail);
    }

    @Override
    public void sendMailMapTemplate(String userReciverName, String emailRevicer, String templateName, Map<String, Object> mapTemplate) {
        mapTemplate.put("destinatario", userReciverName);
        sendRestTemplate(emailRevicer, "it", templateName, mapTemplate);
    }

    @Override
    public void notify(String userSenderId, String profileReceiverId, String text) {
        UserProfileNotificationDTO UserProfileNotificationDTO = new UserProfileNotificationDTO(userSenderId, profileReceiverId, text);
        sendRestTemplateNotify(UserProfileNotificationDTO);
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, String itemId, String itemTitle, String itemEntityType) {
        UserProfileNotificationDTO UserProfileNotificationDTO = new UserProfileNotificationDTO(userSenderId, profileReceiverId, text, itemId, itemTitle, itemEntityType);
        sendRestTemplateNotify(UserProfileNotificationDTO);
    }

    @Override
    public void sendMailTextAndTemplate(String userReciverName, String emailRevicer, String testo, String templateName) {

        Map<String, Object> mapTemplateMail = new HashMap<>();
        mapTemplateMail.put("destinatario", userReciverName);
        mapTemplateMail.put("text", testo);

        sendRestTemplate(emailRevicer, "it", templateName, mapTemplateMail);
    }


    private void sendRestTemplateNotify(UserProfileNotificationDTO userProfileNotificationDTO) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "application/json");
        // headers.put("idOrganization", String.valueOf(Configuration.getIdOrganization()));
        restTemplateOutputPort.post(hostCore + "/core/notifications/", headers, userProfileNotificationDTO, Boolean.class);
    }


    private void sendRestTemplate(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail) {
        Map<String, String> headers = new HashMap<>();
        headers.put("emailAddress", emailAddress);
        headers.put("language", language);
        headers.put("templateName", templateName);
        // headers.put("idOrganization", Configuration.getIdOrganization().toString());

        restTemplateOutputPort.post(hostCore + "/core/mail/", headers, mapTemplateMail, Boolean.class);
    }

}
