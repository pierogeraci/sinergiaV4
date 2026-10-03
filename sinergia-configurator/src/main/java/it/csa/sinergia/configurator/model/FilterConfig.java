package it.csa.sinergia.configurator.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;
import it.csa.sinergia.configurator.utils.ConstantsDoc;
import it.csa.sinergia.configurator.utils.ConstantsSwagger;
import lombok.Data;

import javax.persistence.*;
import javax.validation.constraints.Pattern;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * {@value ConstantsDoc#DOC_CLASS_BEAN_FILTER_CONFIG}
 *
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Data
@Entity
@Table(name = "cfz_flt_tab")
public class FilterConfig implements Comparator<FilterConfig> {

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID)
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ide_cfz_flt", unique = true, nullable = false)
    private Long id;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ID_ORGANIZATION)
    @Column(name = "ide_ppo")
    private Long idOrganization;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_NAME)
    @Column(name = "nom_flt", nullable = false, length = 100)
    private String filterName;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_LABEL_MULTILINGUAL)
    @Column(name = "lbl_mul_lng", nullable = false, columnDefinition = "json")
    @JsonRawValue
    private String labelMultilingual;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ACTIVE_FILTER)
    @Pattern(regexp = "0|1", flags = Pattern.Flag.CASE_INSENSITIVE)
    @Column(name = "flg_att", nullable = false, length = 1)
    private String active;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_GROUPED_FILTER)
    @Pattern(regexp = "0|1", flags = Pattern.Flag.CASE_INSENSITIVE)
    @Column(name = "flg_rag", nullable = false, length = 1)
    private String grouped;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_TIPOLOGY_FILTER)
    @Column(name = "tpl", nullable = false, length = 20)
    private String type;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_ORDER_FILTER)
    @Column(name = "ord_vsb", nullable = false)
    private Long order;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_RSQL_FILTER)
    @Column(name = "rsql", nullable = false)
    private String rsql;

    @Schema(description = ConstantsSwagger.SWAGGER_FIELD_FILTER_DATA)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    @OneToMany(fetch = FetchType.LAZY, cascade = {CascadeType.ALL})
    @JoinColumn(foreignKey = @ForeignKey(value = ConstraintMode.NO_CONSTRAINT, name = "none"), name = "ide_cfz_flt", insertable = false, updatable = false)
    private List<FilterData> filterDataList = new ArrayList<>(0);

    /**
     * {@value ConstantsDoc#DOC_CONSTRUCTOR}
     */
    public FilterConfig() {
        super();
    }

    /**
     * {@value ConstantsDoc#DOC_ORDER_DATA}
     */
    public int compare(FilterConfig a, FilterConfig b) {
        return a.order.intValue() - b.order.intValue();
    }

}
