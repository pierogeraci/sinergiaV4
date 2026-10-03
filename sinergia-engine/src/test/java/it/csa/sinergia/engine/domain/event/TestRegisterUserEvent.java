package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.User;

public class TestRegisterUserEvent extends SinergiaEvent<User> {

    public TestRegisterUserEvent(Object source, User user, String sourceUri, String type, String tenantId, String userId) {
        super(source, user, sourceUri, type, tenantId, userId);
    }
}
