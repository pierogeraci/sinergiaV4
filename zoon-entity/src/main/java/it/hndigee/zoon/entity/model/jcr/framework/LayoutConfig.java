package it.hndigee.zoon.entity.model.jcr.framework;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.google.gson.Gson;
import lombok.Data;


@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class LayoutConfig {

    private String code;

    public LayoutDTO getLayout() {
        Gson gson = new Gson();
        return gson.fromJson(code, LayoutDTO.class);
    }
}
