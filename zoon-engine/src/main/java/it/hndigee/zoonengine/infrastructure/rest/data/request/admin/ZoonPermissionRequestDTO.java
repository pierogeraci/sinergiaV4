package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import it.hndigee.zoonengine.infrastructure.rest.data.response.admin.ZoonPropertyResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonPermissionRequestDTO {

    private String id;
    private String name;
    private String label;
    private List<ZoonPropertyResponseDTO> readableProperties;
    private List<ZoonPropertyResponseDTO> writableProperties;
    private List<ZoonPropertyResponseDTO> addableProperties;
    private List<ZoonPropertyResponseDTO> removableProperties;
}
