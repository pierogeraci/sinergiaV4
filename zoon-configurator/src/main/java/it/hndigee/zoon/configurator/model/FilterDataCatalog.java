package it.hndigee.zoon.configurator.model;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_FILTER_DATA}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "ana_dto_flt_tab")
public class FilterDataCatalog {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_dto_flt", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_DATA_KEY)
    @Column(name = "key", nullable = false, length = 10)
    private String key;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LABEL_FILTER_MULTILINGUAL)
    @Column(name = "lbl_flt_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelDataMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA_ACTIVE)
    @Column(name = "flg_att", nullable = false, length = 1)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA_SELECTED)
    @Column(name = "flg_sel", nullable = false, length = 1)
    private String selected;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RSQL_FILTER_DATA)
    @Column(name = "rsql")
    private String rsql;

}
