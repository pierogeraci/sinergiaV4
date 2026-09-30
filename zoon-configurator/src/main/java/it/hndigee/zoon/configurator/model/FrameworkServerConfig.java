package it.hndigee.zoon.configurator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_FRAMEWORK_SERVER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cfz_sis_fwk_tab")
public class FrameworkServerConfig {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_sis_fwk", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    @Column(name = "ide_ppo")
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_NAME_ADDRESS)
    @Column(name = "idz_nom_srv", nullable = false, length = 100)
    private String serverNameAddress;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_PORT)
    @Column(name = "prt_srv", nullable = false, length = 10)
    private String serverPort;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_WEB_URL)
    @Column(name = "url_web", nullable = false, length = 100)
    private String webUrl;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_WEB_URL)
    @Column(name = "url_dom", nullable = false, length = 100)
    private String domainUrl;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME_ADMIN)
    @Column(name = "usd_utn_adm", nullable = false, length = 250)
    private String usernameAdmin;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD_ADMIN)
    @Column(name = "pwd_utn_adm", nullable = false, length = 250)
    private String passwordAdmin;

}
