package it.csa.sinergia.engine.infrastructure.mapper;

import it.csa.sinergia.engine.application.mapper.InputObj2DomainObjMapper;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.UserDto;
import org.keycloak.representations.idm.UserRepresentation;

import java.util.Collections;

public class UserDtoToKeycloakMapper implements InputObj2DomainObjMapper<UserDto, UserRepresentation> {

    @Override
    public UserRepresentation inputRequestObj2DomainObj(UserDto inputRequest) {
        UserRepresentation userRep = new UserRepresentation();

        if (inputRequest.getId() != null) {
            userRep.setId(inputRequest.getId());
        }

        userRep.setUsername(inputRequest.getUsername());
        userRep.setEmail(inputRequest.getEmail());
        userRep.setEnabled(inputRequest.getEnabled());
        userRep.setAttributes(Collections.singletonMap("searchable", Collections.singletonList(String.valueOf(inputRequest.getSearchable()))));

        return userRep;
    }

    @Override
    public UserDto domainObj2InputRequestObj(UserRepresentation domainObject) {
        UserDto userDto = new UserDto();
        userDto.setId(domainObject.getId());
        userDto.setFirstName(domainObject.getFirstName());
        userDto.setLastName(domainObject.getLastName());
        userDto.setUsername(domainObject.getUsername());
        userDto.setEmail(domainObject.getEmail());
        userDto.setEnabled(domainObject.isEnabled());
        userDto.setKeycloakId(domainObject.getId());
        userDto.setSearchable(Boolean.parseBoolean(
                domainObject.getAttributes().getOrDefault("searchable", Collections.singletonList("true")).get(0) // metto 0 perchè di custom attribute c'e' solo quello
        ));
        return userDto;
    }
}
