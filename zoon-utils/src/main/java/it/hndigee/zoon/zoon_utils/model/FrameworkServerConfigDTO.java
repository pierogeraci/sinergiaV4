package it.hndigee.zoon.zoon_utils.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FrameworkServerConfigDTO {

    private Long idOrganization;
    private String serverNameAddress;
    private Integer serverPort;
    private String webUrl;
    private String frameworkUrl;
    private String domainUrl;
    private String usernameAdmin;
    private String passwordAdmin;
    private String usernameSystemAdministrator;
    private String passwordSystemAdministrator;
}
