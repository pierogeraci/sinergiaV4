package it.hndigee.zoon.user.manager.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.user.manager.utils.ConstantsDoc;
import it.hndigee.zoon.user.manager.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_ORGANIZATION}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_ppo_tab")
public class Organization {

    /**
     * {@value ConstantsDoc#DOC_FIELD_ID}
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_ppo", unique = true, nullable = false)
    private Long id;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} customerName {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Column(name = "nom_ppo", nullable = false, length = 250)
    private String customerName;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} address {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Column(name = "idz_ppo", length = 250)
    private String address;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} phoneNumber {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Column(name = "num_tel", length = 20)
    private String phoneNumber;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} emailAddress {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Column(name = "idz_eml", nullable = false, length = 250)
    private String emailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} pecAddress {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_PEC_ADDRESS)
    @Column(name = "idz_pec", length = 250)
    private String pecAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} website {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_WEBSITE)
    @Column(name = "sit_web", length = 250)
    private String website;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} contactPerson {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_CONTACT_PERSON)
    @Column(name = "ref_nom", nullable = false, length = 250)
    private String contactPerson;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} contactPhoneNumber {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_CONTACT_PHONE_NUMBER)
    @Column(name = "ref_num_tel", length = 20)
    private String contactPhoneNumber;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} contactCellularNumber {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_CONTACT_CELLULAR_NUMBER)
    @Column(name = "ref_num_cel", length = 20)
    private String contactCellularNumber;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} contactEmailAddress {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_CONTACT_EMAIL_ADDRESS)
    @Column(name = "ref_idz_eml", length = 250)
    private String contactEmailAddress;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} active {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_ACTIVE)
    @Column(name = "flg_att", nullable = false, length = 1)
    private String active;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} internalContactPerson {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_INTERNAL_CONTACT_PERSON)
    @Column(name = "ref_nom_int", nullable = false, length = 250)
    private String internalContactPerson;

    /**
     * {@value ConstantsDoc#DOC_FIELD_ATTRIBUTE} fileLogo {@value ConstantsDoc#DOC_FIELD_ORGANIZATION}
     */
    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORGANIZATION_LOGO)
    @Column(name = "blb_fil_img")
    private String fileLogo;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public Organization() {
        super();
    }

}
