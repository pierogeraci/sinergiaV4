package it.hndigee.zoon.communicator.services;

import com.sun.mail.smtp.SMTPMessage;
import com.sun.mail.smtp.SMTPSSLTransport;
import freemarker.template.Template;
import it.hndigee.zoon.communicator.exceptions.TechnicalException;
import it.hndigee.zoon.communicator.model.MailAttachment;
import it.hndigee.zoon.communicator.model.MailCatalog;
import it.hndigee.zoon.communicator.model.MailSendingQueue;
import it.hndigee.zoon.communicator.model.dto.MailAttachmentDTO;
import it.hndigee.zoon.communicator.model.dto.MailDTO;
import it.hndigee.zoon.communicator.repository.MailSendingQueueRepository;
import it.hndigee.zoon.communicator.utils.Constants;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;
import it.hndigee.zoon.communicator.utils.ConstantsParameters;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.freemarker.FreeMarkerTemplateUtils;
import org.springframework.web.servlet.view.freemarker.FreeMarkerConfigurer;

import javax.mail.Authenticator;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

/**
 * {@value ConstantsDoc#DOC_CLASS_SERVICE_SEND_MAIL}
 *
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
@Service
@Transactional
public class SendMailServiceImpl implements SendMailService {

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param mylog                   {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailSendingQueueService {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailCatalogService      {@value ConstantsDoc#DOC_USED_SERVICE}
     * @param mailAttachmentService   {@value ConstantsDoc#DOC_USED_SERVICE}
     */
    @Autowired
    public SendMailServiceImpl(FreeMarkerConfigurer freemarkerConfigurer, MailSendingQueueRepository mailSendingQueueRepository, LogService mylog, MailSendingQueueService mailSendingQueueService, MailCatalogService mailCatalogService, MailAttachmentService mailAttachmentService) {
        this.freemarkerConfigurer = freemarkerConfigurer;
        this.mailSendingQueueRepository = mailSendingQueueRepository;
        this.mylog = mylog;
        this.mailSendingQueueService = mailSendingQueueService;
        this.mailCatalogService = mailCatalogService;
        this.mailAttachmentService = mailAttachmentService;
    }

    private final FreeMarkerConfigurer freemarkerConfigurer;

    private final MailSendingQueueRepository mailSendingQueueRepository;

    private final LogService mylog;

    private final MailSendingQueueService mailSendingQueueService;

    private final MailCatalogService mailCatalogService;

    private final MailAttachmentService mailAttachmentService;

    /**
     * {@value ConstantsDoc#DOC_SEND_MAIL_FROM_QUEUE}
     */
    @Override
    @Transactional
    public void sendMailFromQueue() {
        try {
            // Recupero tutti gli invii presenti nella Coda con data di invio uguale o minore al momento
            List<MailSendingQueue> mailSendingQueues = mailSendingQueueService.getAllBySendingDateIsLessThanEqual(LocalDateTime.now());
            for (MailSendingQueue mailSendingQueue : mailSendingQueues) {
                try {
                    int port = 0;
                    if (mailSendingQueue.getServerOutputPort().chars().allMatch(Character::isDigit)) {
                        port = Integer.parseInt(mailSendingQueue.getServerOutputPort());
                    }
                    MailCatalog mailCatalog = mailCatalogService.getMailCatalogByPK(mailSendingQueue.getIdMail());
                    assert mailCatalog != null;
                    // Invio in base alla Tipologia email e PEC
                    if (mailCatalog.getType().equals(Constants.EMAIL_TYPE.getValue())) {
                        sendEmail(mailSendingQueue, mailCatalog, port);
                    } else {
                        sendPec(mailSendingQueue, mailCatalog, port);
                    }
                    // Setto la data di invio nell'anagrafica mail
                    mailCatalog.setSendingDate(LocalDateTime.now());
                    // Registro i dati aggiornati
                    mailCatalogService.saveMailCatalog(mailCatalog);
                    // Elimino l'invio dalla Coda
                    mailSendingQueueService.deleteMailSendingQueue(mailSendingQueue);
                } catch (Exception e) {
                    log.error(e.getMessage());
                    mylog.saveLogSystemCritical("sendMailFromQueue", "DOC_SEND_MAIL_FROM_QUEUE", e.getMessage());
                }
            }
        } catch (Exception ex) {
            log.info("Another process is already running!!!");
            ex.printStackTrace();
        }
    }

    private void sendEmail(MailSendingQueue mailSendingQueue, MailCatalog mailCatalog, int port) throws Exception {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        Properties props = mailSender.getJavaMailProperties();
        props.put(ConstantsParameters.MAIL_TRANSPORT_PROTOCOL, mailSendingQueue.getServerProtocol());
        props.put(ConstantsParameters.MAIL_SMTP_AUTH, ConstantsParameters.TRUE);
        props.put(ConstantsParameters.MAIL_SMTP_STARTTLS_ENABLE, mailSendingQueue.getActiveTls().equals(Constants.IS_ACTIVE.getValue()) ? ConstantsParameters.TRUE : ConstantsParameters.FALSE);
        mailSender.setHost(mailSendingQueue.getServerOutputAddressName());
        mailSender.setPort(port);
        mailSender.setUsername(mailSendingQueue.getUsername());
        mailSender.setPassword(mailSendingQueue.getPassword());
        MimeMessage message = mailSender.createMimeMessage();
        setMimeMessageHelper(mailCatalog, mailSendingQueue.getSenderMailAddress(), message);
        mailSender.send(message);
    }

    @Override
    public Boolean sendMail(MailDTO mailDTO) {
        try {
            Template templateZoon = new Template(mailDTO.getNameTemplate(), new StringReader(mailDTO.getBody()), freemarkerConfigurer.getConfiguration());
            String templateString = FreeMarkerTemplateUtils.processTemplateIntoString(templateZoon, mailDTO.getContentTemplate());
            sendHtmlMessage(mailDTO, mailDTO.getRecipientMailAddress(), mailDTO.getSubject(), templateString);
            return Boolean.TRUE;
        } catch (Exception ex) {
            ex.printStackTrace();
            throw new TechnicalException();
        }

    }

    private void sendHtmlMessage(MailDTO mailDTO, String to, String subject, String htmlBody) throws MessagingException, IOException {
        JavaMailSender mailSender = getJavaMailSender(mailDTO);
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        //FIXME invio email a piu' utenti in cc
        //String[] arrayEmails = to.toArray(new String[0]);

        String[] toEmails = to != null ? to.split(";") : new String[0];
        String cc = mailDTO.getCc();
        if (cc != null && !cc.isEmpty()) {
            String[] ccEmails = cc.split(";");
            helper.setCc(ccEmails);
        }

        String bcc = mailDTO.getBcc();
        if (bcc != null && !bcc.isEmpty()) {
            String[] bccEmails = bcc.split(";");
            helper.setBcc(bccEmails);
        }
        helper.setFrom(mailDTO.getSenderMailAddress());
        helper.setTo(toEmails);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);


        for (MailAttachmentDTO item : mailDTO.getAttachmentList()) {
            File tempFile = File.createTempFile("attachment_", "_" + item.getName());
            try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                fos.write(item.getFile());
            }
            helper.addAttachment(item.getName(), tempFile);
        }
        mailSender.send(message);
//        Transport.send(message);
    }

    private JavaMailSender getJavaMailSender(MailDTO mailDTO) {

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        String serverOutputAddressName = mailDTO.getServerOutputAddressName();
        mailSender.setHost(serverOutputAddressName);
        mailSender.setPort(Integer.parseInt(mailDTO.getServerOutputPort()));
        mailSender.setUsername(mailDTO.getUsername());
        mailSender.setPassword(mailDTO.getPassword());

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", mailDTO.getSenderServer());
        props.put("mail.smtp.starttls.enable", mailDTO.getActiveTls().equals("1") ? "true" : "false");

        //TODO - Configurazione aggiuntiva per server mail Google - Da spostare in zoon-configurator
        if (serverOutputAddressName.equals("smtp-relay.gmail.com")) {
            props.put("mail.debug", "true");
            props.put("mail.smtp.auth", "false");
        } else if (serverOutputAddressName.contains("cprapid") || serverOutputAddressName.contains("legalmail")) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.socketFactory.port", mailDTO.getServerOutputPort());
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.socketFactory.fallback", "false");
        }

        return mailSender;
    }

    private void setMimeMessageHelper(MailCatalog mailCatalog, String senderMailAddress, MimeMessage message) throws MessagingException, IOException {
        MimeMessageHelper messageMultipart = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());
        messageMultipart.setSubject(mailCatalog.getSubject());
        messageMultipart.setText(mailCatalog.getBody(), true);
        List<MailAttachment> mailAttachmentList = mailAttachmentService.getMailAttachmentsByIdMailEquals(mailCatalog.getId());
        for (MailAttachment mailAttachment : mailAttachmentList) {
            InputStream initialStream = new ByteArrayInputStream(mailAttachment.getFile());
            messageMultipart.addAttachment(mailAttachment.getName(), new ByteArrayResource(IOUtils.toByteArray(initialStream)));
        }
        messageMultipart.setFrom(senderMailAddress);
        messageMultipart.setTo(mailCatalog.getRecipientMailAddress());
    }

    private void sendPec(MailSendingQueue mailSendingQueue, MailCatalog mailCatalog, int port) throws Exception {
        JavaMailSenderImpl mailPECSender = new JavaMailSenderImpl();
        Properties props = mailPECSender.getJavaMailProperties();
        props.put(ConstantsParameters.MAIL_TRANSPORT_PROTOCOL, mailSendingQueue.getServerProtocol());
        props.put(ConstantsParameters.MAIL_SMTPS_AUTH, ConstantsParameters.TRUE);
        props.put(ConstantsParameters.MAIL_SMTPS_STARTTLS_ENABLE, mailSendingQueue.getActiveTls().equals(Constants.IS_ACTIVE.getValue()) ? ConstantsParameters.TRUE : ConstantsParameters.FALSE);
        mailPECSender.setHost(mailSendingQueue.getServerOutputAddressName());
        mailPECSender.setPort(port);
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            public PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(mailSendingQueue.getUsername(), mailSendingQueue.getPassword());
            }
        });
        MimeMessage message = new MimeMessage(session);
        setMimeMessageHelper(mailCatalog, mailSendingQueue.getSenderMailAddress(), message);
        message.saveChanges();
        SMTPMessage mex = new SMTPMessage(message);
        SMTPSSLTransport transport = (SMTPSSLTransport) session.getTransport(ConstantsParameters.SMTPS);
        transport.connect(mailSendingQueue.getServerOutputAddressName(), mailSendingQueue.getSenderMailAddress(), mailSendingQueue.getPassword());
        transport.sendMessage(mex, mex.getAllRecipients());
        transport.close();
    }

}
