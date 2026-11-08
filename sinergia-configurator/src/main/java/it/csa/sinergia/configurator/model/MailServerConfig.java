package it.csa.sinergia.configurator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_CONFIG_MAIL_SERVER}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cfz_ser_eml_tab")
public class MailServerConfig {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_ser_eml", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    @Column(name = "ide_ppo")
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TYPE_CONFIG)
    @Column(name = "tpl_cfz", nullable = false, length = 100)
    private String typeConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_TYPE_CONFIG)
    @Column(name = "tpl_inv_cfz", nullable = false, length = 10)
    private String senderTypeConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_TLS)
    @Column(name = "flg_tls", nullable = false, length = 1)
    private String activeTls;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_MAIL_ADDRESS_SENDER)
    @Column(name = "idz_eml_mit", nullable = false, length = 250)
    private String mailAddressSender;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SENDER_SERVER)
    @Column(name = "tpl_srv_usc", nullable = false, length = 10)
    private String senderServer;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_ADDRESS_NAME)
    @Column(name = "idz_nom_srv_usc", nullable = false, length = 100)
    private String serverOutputAddressName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_SERVER_OUTPUT_PORT)
    @Column(name = "prt_srv_usc", length = 10)
    private String serverOutputPort;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_USERNAME)
    @Column(name = "usd_utn", length = 250)
    private String username;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_PASSWORD)
    @Column(name = "pwd_utn", length = 250)
    private String password;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_MAIL)
    @Column(name = "flg_att", nullable = false, length = 1)
    private String active;

}
