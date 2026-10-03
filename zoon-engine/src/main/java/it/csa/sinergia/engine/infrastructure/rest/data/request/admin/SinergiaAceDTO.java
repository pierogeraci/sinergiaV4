package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaAceDTO {

    private String id;
    private String principalType;
    private String principalSourceType;
    private String principalValueId;
    private String principalValueName;
    private List<SinergiaJobDTO> jobs;
}
