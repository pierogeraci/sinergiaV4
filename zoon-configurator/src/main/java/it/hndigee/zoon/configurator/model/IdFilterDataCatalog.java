package it.hndigee.zoon.configurator.model;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.Column;
import javax.persistence.Id;
import java.io.Serializable;

/**
 * {@value ConstantsDoc#DOC_CLASS_ID_FILTER_DATA_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class IdFilterDataCatalog implements Serializable {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @Column(name = "ide_cfz_flt", unique = true, nullable = false)
    private Long idFilterConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @Column(name = "ide_dto_flt", unique = true, nullable = false)
    private Long idFilterDataCatalog;

}
