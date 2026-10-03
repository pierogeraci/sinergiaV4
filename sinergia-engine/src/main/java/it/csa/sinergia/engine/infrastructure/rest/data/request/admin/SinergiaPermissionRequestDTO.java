package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import it.csa.sinergia.engine.infrastructure.rest.data.response.admin.SinergiaPropertyResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SinergiaPermissionRequestDTO {

    private String id;
    private String name;
    private String label;
    private List<SinergiaPropertyResponseDTO> readableProperties;
    private List<SinergiaPropertyResponseDTO> writableProperties;
    private List<SinergiaPropertyResponseDTO> addableProperties;
    private List<SinergiaPropertyResponseDTO> removableProperties;
}
