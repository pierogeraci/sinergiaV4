package it.csa.sinergia.engine.domain.event;

import it.csa.sinergia.engine.domain.model.Rule;

public class RegisterRuleEvent extends SinergiaEvent {

    public RegisterRuleEvent(Object source, Rule rule, String sourceUri, String type, String tenantId, String username) {
        super(source, rule, sourceUri, type, tenantId, username);
    }
}
