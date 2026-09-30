package it.hndigee.zoonengine.domain.model;

import it.hndigee.zoonengine.infrastructure.rest.data.request.wsimpl.FileDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Asset {
    private String originalFileName;
    private FileDTO fileDTO;

}
