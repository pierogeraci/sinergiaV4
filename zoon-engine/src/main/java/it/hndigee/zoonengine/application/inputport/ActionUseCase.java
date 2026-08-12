package it.hndigee.zoonengine.application.inputport;

import it.hndigee.zoonengine.domain.model.Item;
import it.hndigee.zoonengine.infrastructure.rest.data.request.wsimpl.RuleBean;
import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedHashMap;
import java.util.List;

public interface ActionUseCase {

    Object executeSingleAction(String actionName, Item item) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeEntityAction(String actionName, String entityType, LinkedHashMap<String, Object> parameters, String tenantId) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    List<LinkedHashMap<String, Object>> getEntityActions(String entityType, String tenantId);

    Object executeMultiAction(String actionName, List<String> itemIdList, String tenantId, String collectionName) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeRule(RuleBean ruleBean, String tenantId) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;
}
