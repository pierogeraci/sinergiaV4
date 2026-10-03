package it.csa.sinergia.engine.domain.model;

import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.FileDTO;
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
