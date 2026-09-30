package it.hndigee.zoonengine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonApplicationRoleResponseDTO {
    private String id;
    private String roleName;
}
