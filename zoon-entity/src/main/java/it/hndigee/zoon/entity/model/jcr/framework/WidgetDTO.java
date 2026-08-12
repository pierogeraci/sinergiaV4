package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class WidgetDTO {

    private Object availableValuesRuleNode;

    private String availableValuesString;

    private String availableValuesType;

    private Long cols;

    private String customMarkerIconUrl;

    private String datePattern;

    private Long decimalDigits;

    private boolean enableGroupSeparators;

    private boolean enablePathToMarker;

    private Long mapHeight;

    private Object mask;

    private Long maxLength;

    private Long maxValue;

    private Long minQueryLengthForAutocomplete;

    private Long minValue;

    private String placeholder;

    private String richtextControls;

    private Long rows;

    private String type;

}
