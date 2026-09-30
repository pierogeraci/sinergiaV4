package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.User;

public class TestRegisterUserEvent extends ZoonEvent<User> {

    public TestRegisterUserEvent(Object source, User user, String sourceUri, String type, String tenantId, String userId) {
        super(source, user, sourceUri, type, tenantId, userId);
    }
}
