package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaProcessDTO {

    private String id;
    private String jbpmId;
    private String container;
    private List<SinergiaNodeDTO> nodes;
}
