package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.infrastructure.rest.data.request.wsimpl.RuleBean;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;

public interface ActionUseCase {

    Object executeSingleAction(String actionName, Item item) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeEntityAction(String actionName, String entityType, LinkedHashMap<String, Object> parameters, String tenantId) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    List<LinkedHashMap<String, Object>> getEntityActions(String entityType, String tenantId);

    Object executeMultiAction(String actionName, List<String> itemIdList, String tenantId, String collectionName, java.util.Map<String, Object> currentUserInfo) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeRule(RuleBean ruleBean, String tenantId) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;
}
