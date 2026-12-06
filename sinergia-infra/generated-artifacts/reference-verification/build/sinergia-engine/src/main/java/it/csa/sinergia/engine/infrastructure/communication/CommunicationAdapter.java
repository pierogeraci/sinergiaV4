package it.csa.sinergia.engine.infrastructure.communication;

//import it.csa.sinergia.api.Configuration;

import it.csa.sinergia.engine.application.outputport.CommunicationOutputPort;
import it.csa.sinergia.engine.application.outputport.RestTemplateOutputPort;
import it.csa.sinergia.engine.domain.model.UserProfileNotificationDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;


@Slf4j
@Component
@RequiredArgsConstructor
public class CommunicationAdapter implements CommunicationOutputPort {

    /**
     * Header condiviso con zoon-core per riconoscere le chiamate interne fra microservizi.
     */
    public static final String INTERNAL_API_KEY_HEADER = "x-internal-api-key";

    @Value("${microservice.core}")
    private String hostCore;

    /**
     * Chiave interna B2B: se valorizzata viene inviata a zoon-core sugli endpoint interni.
     */
    @Value("${security.internal.api-key:}")
    private String internalApiKey;

    private final RestTemplateOutputPort restTemplateOutputPort;

    /**
     * Costruisce l'URL di zoon-core evitando doppie barre quando la proprietà termina con "/".
     */
    private String coreUrl(String path) {
        String base = hostCore == null ? "" : hostCore.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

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
        restTemplateOutputPort.post(coreUrl("/core/fullMail/"), headers, objectMap, Boolean.class);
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
        validateNotificationInput(userSenderId, profileReceiverId, text);
        sendRestTemplateNotify(new UserProfileNotificationDTO(userSenderId, profileReceiverId, text));
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, String itemId, String itemTitle, String itemEntityType) {
        validateNotificationInput(userSenderId, profileReceiverId, text);
        if (isBlank(itemId)) {
            throw new IllegalArgumentException("notifyLinkItem: itemId obbligatorio per collegare la notifica a un item");
        }
        sendRestTemplateNotify(new UserProfileNotificationDTO(userSenderId, profileReceiverId, text, itemId, itemTitle, itemEntityType));
    }

    /**
     * Fallisce subito con un messaggio chiaro invece di lasciare che zoon-user-manager
     * risponda con un 412 incapsulato in più livelli di errore fra i microservizi.
     */
    private void validateNotificationInput(String userSenderId, String profileReceiverId, String text) {
        if (isBlank(userSenderId)) {
            throw new IllegalArgumentException("notify: userSenderId (jcrUUID utente mittente) obbligatorio");
        }
        if (isBlank(profileReceiverId)) {
            throw new IllegalArgumentException("notify: profileReceiverId (jcrUUID profilo destinatario) obbligatorio");
        }
        if (isBlank(text)) {
            throw new IllegalArgumentException("notify: il testo della notifica non può essere vuoto");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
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
        if (!isBlank(internalApiKey)) {
            headers.put(INTERNAL_API_KEY_HEADER, internalApiKey);
        }
        // headers.put("idOrganization", String.valueOf(Configuration.getIdOrganization()));
        String url = coreUrl("/core/notifications/");
        try {
            restTemplateOutputPort.post(url, headers, userProfileNotificationDTO, Boolean.class);
            log.info("[Notify] Notifica inviata a zoon-core: destinatario={} item={} entita={}",
                    userProfileNotificationDTO.getUserProfileJcrUUID(),
                    userProfileNotificationDTO.getItemJcrUUID(),
                    userProfileNotificationDTO.getEntityJcrName());
        } catch (RuntimeException ex) {
            log.error("[Notify] Invio notifica fallito su {} - mittente={} destinatario={} item={}: {}",
                    url,
                    userProfileNotificationDTO.getUserJcrUUIDNotificationSender(),
                    userProfileNotificationDTO.getUserProfileJcrUUID(),
                    userProfileNotificationDTO.getItemJcrUUID(),
                    ex.getMessage(), ex);
            throw ex;
        }
    }


    private void sendRestTemplate(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail) {
        Map<String, String> headers = new HashMap<>();
        headers.put("emailAddress", emailAddress);
        headers.put("language", language);
        headers.put("templateName", templateName);
        // headers.put("idOrganization", Configuration.getIdOrganization().toString());

        restTemplateOutputPort.post(coreUrl("/core/mail/"), headers, mapTemplateMail, Boolean.class);
    }

}
