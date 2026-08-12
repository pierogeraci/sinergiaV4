package it.hndigee.zoon.core.services;

import freemarker.template.Configuration;
import freemarker.template.Template;
import it.hndigee.zoon.core.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.core.model.dto.MailDTO;
import it.hndigee.zoon.core.utils.*;
import it.hndigee.zoon.zoon_utils.exceptions.TechnicalException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.ui.freemarker.FreeMarkerTemplateUtils;

import java.io.StringReader;
import java.util.*;

/**
 * {@value ConstantsDoc#CLASS_EMAIL}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    /**
     * {@value ConstantsDoc#OTHER_CONSTRUCTOR_PARAMETERS}
     *
     * @param restTemplate     {@value ConstantsDoc#OTHER_PARAM_REST_TEMPLATE}
     * @param freemarkerConfig {@value ConstantsDoc#DOC_USED_CONFIG_FREEMARKER}
     */
    public EmailServiceImpl(RestTemplateB2B restTemplate, Configuration freemarkerConfig) {
        this.restTemplate = restTemplate;
        this.freemarkerConfig = freemarkerConfig;
    }

    private final RestTemplateB2B restTemplate;

    private final Configuration freemarkerConfig;

    private Object getMailServerConfigByOrganizationAndType(String idOrganization, String senderTypeConfig, String typeConfig) {
        if (idOrganization != null) {
            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.set(ConstantsParameters.SENDER_TYPE_CONFIG, senderTypeConfig);
            requestHeaders.set(ConstantsParameters.TYPE_CONFIG, typeConfig);
            return restTemplate.getForObject(ConstantsUrl.Configurator.GET_ORGANIZATION_CONFIG_MAIL.replace("{idOrganization}", idOrganization), requestHeaders, Object.class);
        }
        return null;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public Boolean sendMailUser(Long idOrganization, String emailAddress, String language, String templateName, Map<String, Object> modelTemplate) {

        try {
            String templateBody = "";

            // Template DEFAULT
            ArrayList<MailAttachmentDTO> mailAttachmentDTOList = new ArrayList<>();

            String templateSubject = ConstantsParameters.APP_NAME;
            // Recupero dal configurator il template mail/allegati x new user x questo cliente (organization) con la lingua richiesta
            HttpHeaders requestHeadersTemplate = new HttpHeaders();
            requestHeadersTemplate.set(ConstantsParameters.TEMPLATE_NAME, templateName);
            requestHeadersTemplate.set(ConstantsParameters.LANGUAGE, language);
            LinkedHashMap templateFounded = restTemplate.getForObject(ConstantsUrl.Configurator.GET_TEMPLATE_MAIL.replace("{idOrganization}", String.valueOf(idOrganization)), requestHeadersTemplate, LinkedHashMap.class);
            if (templateFounded != null) {
                templateBody = (String) templateFounded.get("template");
                templateSubject = (String) templateFounded.get("templateSubject");
                List<LinkedHashMap> templateAttachmentList = (List<LinkedHashMap>) templateFounded.get("templateAttachmentList");
                if (templateAttachmentList != null && templateAttachmentList.size() > 0) {
                    for (var attachment : templateAttachmentList) {
                        MailAttachmentDTO mailAttachmentDTO = new MailAttachmentDTO();
                        mailAttachmentDTO.setName((String) attachment.get("name"));
                        mailAttachmentDTO.setFile(Base64.getDecoder().decode((String) attachment.get("file")));
                        mailAttachmentDTOList.add(mailAttachmentDTO);
                    }
                }
            }
            Template templateZoon = new Template(templateName, new StringReader(templateBody), freemarkerConfig);

            return this.sendMail(idOrganization, emailAddress, null, null, templateSubject, FreeMarkerTemplateUtils.processTemplateIntoString(templateZoon, modelTemplate), mailAttachmentDTOList, ConstantsParameters.EMAIL);
        } catch (Exception ex) {
            throw new TechnicalException(ex);
        }
    }

    public Boolean sendFullMail(Long idOrganization, String to, String cc, String bcc, String subject, String tpl_inv_cfz, String language, String templateName, Map<String, Object> mapTemplateMail) {

        try {
            // Recupero dal configurator il template mail/allegati x new user x questo cliente (organization) con la lingua richiesta
            HttpHeaders requestHeadersTemplate = new HttpHeaders();
            requestHeadersTemplate.set(ConstantsParameters.TEMPLATE_NAME, templateName);
            requestHeadersTemplate.set(ConstantsParameters.LANGUAGE, language);
            LinkedHashMap templateFounded = restTemplate.getForObject(ConstantsUrl.Configurator.GET_TEMPLATE_MAIL.replace("{idOrganization}", String.valueOf(idOrganization)), requestHeadersTemplate, LinkedHashMap.class);
            String templateBody = "";
            if (templateFounded != null) {
                templateBody = (String) templateFounded.get("template");
            }
            Template templateZoon = new Template(templateName, new StringReader(templateBody), freemarkerConfig);
            return this.sendMail(idOrganization, to, cc, bcc, subject, FreeMarkerTemplateUtils.processTemplateIntoString(templateZoon, mapTemplateMail.get("mapTemplateMail")), (ArrayList<MailAttachmentDTO>) mapTemplateMail.get("attachmentList"), tpl_inv_cfz);
        } catch (Exception ex) {
            throw new TechnicalException(ex);
        }
    }

    @SuppressWarnings("rawtypes")
    private Boolean sendMail(Long idOrganization, String to, String cc, String bcc, String subject, String mailBody, ArrayList<MailAttachmentDTO> mailAttachmentDTOList, String tpl_inv_cfz) throws Exception {
        var responseMap = (LinkedHashMap) this.getMailServerConfigByOrganizationAndType(String.valueOf(idOrganization), tpl_inv_cfz, ConstantsParameters.ALL);
        if (responseMap == null) {
            responseMap = (LinkedHashMap) this.getMailServerConfigByOrganizationAndType(String.valueOf(idOrganization), ConstantsParameters.ALL, ConstantsParameters.ALL);
        }
        String active = (String) responseMap.get("active");
        if (responseMap != null && active.equals("1")) {
            MailDTO mailDTO = new MailDTO();
            mailDTO.setNameTemplate(ConstantsParameters.TEMPLATE_NEW_USER);
            mailDTO.setRecipientMailAddress(to);
            mailDTO.setCc(cc);
            mailDTO.setBcc(bcc);
            mailDTO.setSubject(subject);
            mailDTO.setBody(mailBody);
            mailDTO.setTpl_inv_cfz(tpl_inv_cfz);
            mailDTO.setType(tpl_inv_cfz);
            mailDTO.setActiveTls((String) responseMap.get("activeTls"));
            mailDTO.setSenderMailAddress((String) responseMap.get("mailAddressSender"));

            mailDTO.setServerOutputPort((String) responseMap.get("serverOutputPort"));
            mailDTO.setSenderServer((String) responseMap.get("senderServer"));

            String serverOutputAddressName = (String) responseMap.get("serverOutputAddressName");
            mailDTO.setServerOutputAddressName(serverOutputAddressName);

            mailDTO.setUsername((String) responseMap.get("username"));
            String password;
            String passwordConfig = (String) responseMap.get("password");
            if (tpl_inv_cfz.equals(ConstantsParameters.PEC) && passwordConfig != null) {
                CryptUtils cryptUtils = CryptUtils.getInstance(AlgorithmName.AES, AlgorithmTypes.AES_EBC_PKCS5PADDING, null);
                password = cryptUtils.decrypt(passwordConfig);
            } else {
                password = passwordConfig;
            }
            mailDTO.setPassword(password);

            mailDTO.setSystem(ConstantsParameters.MS_NAME);
            mailDTO.setAttachmentList(mailAttachmentDTOList);

            //Chiamo il REST che fa l'invio effettivo dell'email nel Communicator
            restTemplate.postForObject(ConstantsUrl.Communicator.SEND_MAIL, mailDTO, new HttpHeaders(), Boolean.class);
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

}
