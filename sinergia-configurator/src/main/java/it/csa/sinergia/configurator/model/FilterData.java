package it.csa.sinergia.configurator.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_FILTER_DATA_CATALOG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "dto_flt_tab")
@IdClass(IdFilterDataCatalog.class)
public class FilterData {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @Column(name = "ide_cfz_flt", unique = true, nullable = false)
    private Long idFilterConfig;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @Column(name = "ide_dto_flt", unique = true, nullable = false)
    @JsonIgnore
    private Long idFilterDataCatalog;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA)
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_dto_flt", nullable = false, insertable = false, updatable = false)
    private FilterDataCatalog filterDataCatalog;

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public FilterData() {
        super();
    }

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR_DATA}
     *
     * @param idFilterConfig      {@value ConstantsSwagger#SWAGGER_FIELD_ID}
     * @param idFilterDataCatalog {@value ConstantsSwagger#SWAGGER_FIELD_ID}
     */
    public FilterData(Long idFilterConfig, Long idFilterDataCatalog) {
        super();
        this.idFilterConfig = idFilterConfig;
        this.idFilterDataCatalog = idFilterDataCatalog;
    }

}
