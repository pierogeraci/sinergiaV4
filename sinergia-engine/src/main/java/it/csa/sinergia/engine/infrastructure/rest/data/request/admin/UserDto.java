package it.csa.sinergia.engine.infrastructure.rest.data.request.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class UserDto {
    private String id;
    private String firstName;
    private String lastName;
    private String username;
    private String email;
    private Boolean enabled;
    private Boolean searchable;
    private String tenantId;
    private String keycloakId;
    private List<String> roleList;
    private List<ProfileDto> profileList;
    private ProfileDto defaultProfile;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String creationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date creationDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String modificationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date modificationDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String cancellationUser;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date cancellationDate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Date endDate;
    private String password;
}
