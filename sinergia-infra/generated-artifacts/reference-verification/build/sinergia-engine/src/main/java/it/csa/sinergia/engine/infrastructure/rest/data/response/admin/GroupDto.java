package it.csa.sinergia.engine.infrastructure.rest.data.response.admin;

import lombok.Data;
import java.time.Instant;
import java.util.Date;
import java.util.List;

@Data
public class GroupDto {

    private String _id;
    private String containerGroup;
    private String keycloakId;
    private String label;
    private String name;
    private boolean enabled;
    private boolean searchable;
    private String creator;
    private Date creationDate;
    private Date lastModifiedDate;
    private String lastModifiedAuthor;
    private List<GroupDto> childrenGroups;
    private String parentId;

}
