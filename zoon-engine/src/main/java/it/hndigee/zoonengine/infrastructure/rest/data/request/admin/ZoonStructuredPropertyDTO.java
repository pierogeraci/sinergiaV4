package it.hndigee.zoonengine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZoonStructuredPropertyDTO {

    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String name;
    private String labelIT;
    private String labelEN;
    private String placeholderIT;
    private String placeholderEN;
    @NotEmpty(message = "NOT_EMPTY")
    private String entityId;
    private String entityDisplayName;
    private String addRowListener;
    private String removeRowListener;
    private List<ZoonPropertyDTO> properties;
}
