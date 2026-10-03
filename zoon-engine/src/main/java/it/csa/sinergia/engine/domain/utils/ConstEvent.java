package it.csa.sinergia.engine.domain.utils;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConfigurationProperties(prefix = "microservice")
public class ConstEvent {

    @Value("${microservice.core}")
    private String hostCore;
    @Value("${microservice.entity}")
    private String hostEntity;

    public static final String ZOON_APPLICATION_ROLE_CREATED = "ZoonApplicationRoleCreated";
    public static final String ZOON_APPLICATION_ROLE_UPDATED = "ZoonApplicationRoleUpdated";
    public static final String ZOON_APPLICATION_ROLE_DELETED = "ZoonApplicationRoleDeleted";
    public static final String ZOON_ENTITY_CREATED = "ZoonEntityCreated";
    public static final String ZOON_ENTITY_UPDATED = "ZoonEntityUpdated";
    public static final String ZOON_ENTITY_DELETED = "ZoonEntityDeleted";
    public static final String CREATE = "CREATE";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";

    public String getUrlCoreUsers() {
        return this.hostCore + "/core/users/";
    }

    public String getUrlCoreGroups() {
        return this.hostCore + "/core/groups/";
    }

    public String getUrlCoreRoles() {
        return this.hostCore + "/core/roles/";
    }

    public String getUrlCoreRoleDefinition() {
        return this.hostCore + "/core/roleDefinitions/";
    }

    public String getUrlEntityZoonEntity() {
        return this.hostEntity + "/sync/entity/";
    }


}
