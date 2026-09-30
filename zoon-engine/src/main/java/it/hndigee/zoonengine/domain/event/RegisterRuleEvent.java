package it.hndigee.zoonengine.domain.event;

import it.hndigee.zoonengine.domain.model.Rule;

public class RegisterRuleEvent extends ZoonEvent {

    public RegisterRuleEvent(Object source, Rule rule, String sourceUri, String type, String tenantId, String username) {
        super(source, rule, sourceUri, type, tenantId, username);
    }
}
