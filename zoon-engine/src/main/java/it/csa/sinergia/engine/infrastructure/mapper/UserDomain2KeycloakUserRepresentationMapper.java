package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.domain.model.UserModel;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.PROFILE_ROLES_FIELD;
import static it.csa.sinergia.engine.infrastructure.persistence.PersistenceConstant.SEARCHABLE_FIELD;

@Slf4j
@Component
public class UserDomain2KeycloakUserRepresentationMapper implements DomainObj2OutputObjMapper<UserModel, UserRepresentation> {



    private Boolean extractSearchable(UserRepresentation userRep) {
        if (userRep.getAttributes() == null) return null;

        List<String> values = userRep.getAttributes().get("searchable");
        return (values != null && !values.isEmpty()) ? Boolean.parseBoolean(values.get(0)) : false;
    }

    private Instant extractExpirationDate(UserRepresentation userRep) {
        if (userRep.getAttributes() == null) return null;

        List<String> values = userRep.getAttributes().get("expirationDate");
        return (values != null && !values.isEmpty()) ? Instant.parse(values.get(0)) : Instant.now();
    }

    @Override
    public UserRepresentation domainObj2OutputObject(UserModel domain) {
        if (domain == null) {
            return null;
        }
        UserRepresentation userRep = new UserRepresentation();
        userRep.setId(domain.getKeycloakId());
        userRep.setFirstName(domain.getFirstName());
        userRep.setLastName(domain.getLastName());
        userRep.setUsername(domain.getUsername());
        userRep.setEmail(domain.getEmail());
        userRep.setEnabled(domain.getEnabled());
        // Proprietà custom
        if (domain.getSearchable() != null) {
            
            log.info("Set searchable: {}", domain.getSearchable());
            userRep.singleAttribute(SEARCHABLE_FIELD, domain.getSearchable().toString());
        }

        return userRep;
    }

    @Override
    public UserModel outputObj2DomainObj(UserRepresentation outputObject) {
        if (outputObject == null) {
            return null;
        }
        return UserModel.builder().
                id(outputObject.getId()).
                tenantId(outputObject.getId()).
                keycloakId(outputObject.getId()).
                username(outputObject.getUsername()).
                email(outputObject.getEmail()).
                firstName(outputObject.getFirstName()).
                lastName(outputObject.getLastName()).
                enabled(outputObject.isEnabled()).
                searchable(extractSearchable(outputObject)).
                build();
    }

    public String userRepresentationToString(UserRepresentation userRepresentation) {
        if (userRepresentation == null) {
            return "null";
        }
        return "UserRepresentation {" +
                "id='" + userRepresentation.getId() + '\'' +
                ", username='" + userRepresentation.getUsername() + '\'' +
                ", email='" + userRepresentation.getEmail() + '\'' +
                ", firstName='" + userRepresentation.getFirstName() + '\'' +
                ", lastName='" + userRepresentation.getLastName() + '\'' +
                ", enabled=" + userRepresentation.isEnabled() +
                ", attributes=" + attributesToString(userRepresentation) +
                '}';
    }

    private String attributesToString(UserRepresentation userRepresentation) {
        if (userRepresentation == null || userRepresentation.getAttributes() == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        userRepresentation.getAttributes().forEach((key, value) -> {
            sb.append(key).append("=").append(value).append(", ");
        });
        if (sb.length() > 1) {
            sb.setLength(sb.length() - 2); // Rimuovi l'ultima virgola e spazio
        }
        sb.append("}");
        return sb.toString();
    }
}
