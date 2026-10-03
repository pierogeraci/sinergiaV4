package it.csa.sinergia.core.model.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.util.List;
import java.util.Map;

@Data
public class MailDTO {

    private Map<String, Object> contentTemplate;

    @NotNull()
    @NotBlank()
    @Size(max = 2000)
    private String recipientMailAddress;

    @NotNull()
    @NotBlank()
    @Size(max = 1000)
    private String subject;

    @NotNull()
    @NotBlank()
    @Size(max = 5000)
    private String body;

    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "email|pec", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String type;

    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String system;

    @Size(max = 100)
    private String nameTemplate;

    @NotNull()
    @NotBlank()
    @Size(max = 1)
    @Pattern(regexp = "1|0", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String activeTls;

    @NotNull()
    @NotBlank()
    @Size(max = 250)
    private String senderMailAddress;

    @NotNull()
    @NotBlank()
    @Size(max = 10)
    @Pattern(regexp = "smtp|smtps")
    private String senderServer;

    @NotNull()
    @NotBlank()
    @Size(max = 100)
    private String serverOutputAddressName;

    @Size(max = 10)
    private String serverOutputPort;

    @Size(max = 250)
    private String username;

    @Size(max = 250)
    private String password;

    private List<MailAttachmentDTO> attachmentList;

    @Size(max = 2000)
    private String cc;

    @Size(max = 2000)
    private String bcc;

    @Size(max = 100)
    private String tpl_inv_cfz;
}
