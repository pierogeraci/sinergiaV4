package it.csa.sinergia.user.manager.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.user.manager.utils.ConstantsSwagger;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.List;


@Data
@Slf4j
public class AppUpdateClientDTO {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_DEFAULT)
    private Boolean flagDefault;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_APP_LIST_ENTITY)
    private List<String> entityList;
}


