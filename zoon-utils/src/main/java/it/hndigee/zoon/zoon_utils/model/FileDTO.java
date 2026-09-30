package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FileDTO {

    private byte[] fileContent;
    private String extension;
    private String name;
    private String contentType;
}
