package it.csa.sinergia.engine.application.outputport;

import java.util.Map;

public interface CommunicationOutputPort {

    void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, Map<String, Object> objectMap);

    void sendGenericMail(String emailAdress, String firstName, String lastName, String testo);

    void sendApprovalMail(String userSenderName, String userReciverName, String entityName, String emailRevicer);

    void sendMailTextAndTemplate(String emailReciver, String testo, String templateName);

    void sendMailTemplate(String emailReciver, String templateName);

    void sendMailMapTemplate(String userReciverName, String emailRevicer, String templateName, Map<String, Object> mapTemplate);

    void notify(String userSenderId, String profileReceiverId, String text);

    void notifyLinkItem(String userSenderId, String profileReceiverId, String text, String itemId, String itemTitle, String itemEntityType);

    void sendMailTextAndTemplate(String userReciverName, String emailRevicer, String testo, String templateName);
}
