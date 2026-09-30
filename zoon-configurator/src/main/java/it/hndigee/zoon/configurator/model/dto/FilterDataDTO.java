package it.hndigee.zoon.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.hndigee.zoon.configurator.utils.ConstantsDoc;
import it.hndigee.zoon.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.validation.constraints.Positive;

/**
 * {@value ConstantsDoc#DOC_CLASS_DTO_FILTER_DATA_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
public class FilterDataDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Positive()
    private Long idFilterConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Positive()
    private Long idFilterDataCatalog;

}
