package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleDTO {

    @NotEmpty(message = "NOT_EMPTY")
    private String id;
    @NotEmpty(message = "NOT_EMPTY")
    private String name;
    // Campo facoltativo: descrizione libera della regola, mostrata anche nella lista regole
    private String description;
    @NotEmpty(message = "NOT_EMPTY")
    private String code;
    @NotEmpty(message = "NOT_EMPTY")
    private String language;
    private String usage;
    private Date creationDate;
    private String creationUser;
    private Date modificationDate;
    private String modificationUser;
}
