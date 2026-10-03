package it.csa.sinergia.configurator.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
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
