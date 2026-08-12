package it.hndigee.zoon.core.model.dto;

import lombok.Data;

@Data
public class MailAttachmentDTO {

    private String name;

    private byte[] file;

}
