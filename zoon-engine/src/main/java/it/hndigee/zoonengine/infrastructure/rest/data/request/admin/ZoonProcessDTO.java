package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonProcessDTO {

    private String id;
    private String jbpmId;
    private String container;
    private List<ZoonNodeDTO> nodes;
}
