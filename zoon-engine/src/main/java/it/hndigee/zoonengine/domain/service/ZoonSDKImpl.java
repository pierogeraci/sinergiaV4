package it.hndigee.zoonengine.domain.service;


import it.hndigee.zoonengine.application.inputport.ItemSaveUseCase;
import it.hndigee.zoonengine.application.inputport.ZoonSDKUseCase;
import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import it.hndigee.zoonengine.domain.model.*;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Component
@RequiredArgsConstructor
public class ZoonSDKImpl implements ZoonSDK {

    private final ZoonSDKUseCase zoonSDKUseCase;
    private final ItemSaveUseCase itemSaveUseCase;

    @Override
    public Item save(Item item, Map<String, Object> parameters) {
        if (item.getId() == null) {
            return zoonSDKUseCase.createItem(item, parameters);
        } else {
            return zoonSDKUseCase.updateItem(item);
        }
    }

    @Override
    public Item saveItem(Item item) {
        return itemSaveUseCase.save(item);
    }

    @Override
    public Item getItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        return zoonSDKUseCase.getItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID));
    }

    @Override
    public boolean deleteItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        return zoonSDKUseCase.deleteItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public boolean deleteItem(Item item) {
        return zoonSDKUseCase.deleteItem(item, item.getCurrentUserInfo());
    }

    @Override
    public void deleteItems(List<Item> items, Map<String, Object> parameters) {
        zoonSDKUseCase.deleteItems(items, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void deleteItemsByIds(List<String> listIds, String collectionName, Map<String, Object> parameters) {
        zoonSDKUseCase.deleteItemByIdS(listIds.stream().map(ObjectId::new).collect(Collectors.toList()), collectionName,
                (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void signal(Item item) {

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        zoonSDKUseCase.signal(item, profileId, Map.of());
    }

    @Override
    public void signal(Item item, Map<String, Object> workflowParams) {

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        zoonSDKUseCase.signal(item, profileId, workflowParams);
        //zoonSDKUseCase.signal(item.getId(), item.getTenantId(), item.getCollectionName(), item.getContainerId(), item.getProcessId(), item.getWorkflowInstanceId(), item.getWorkflowTaskId(), USER_ADMIN_ID, workflowParams);
    }

    @Override
    public void assignTask(Item item, String profileId) {
        zoonSDKUseCase.assignTask(item, profileId, item.getTenantId());
    }

    @Override
    public Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        return zoonSDKUseCase.executeRule(name, params);
    }

    @Override
    public Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        return zoonSDKUseCase.executeAction(name, item, parameters);
    }

    @Override
    public void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments) {
        zoonSDKUseCase.sendFullMail(emailAddress, language, templateName, mapTemplateMail, cc, bcc, subject, tpl_inv_cfz, attachments);
    }

    @Override
    public void notify(String userSenderId, String profileReceiverId, String text) {
        zoonSDKUseCase.notify(userSenderId, profileReceiverId, text);
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item) {
        zoonSDKUseCase.notifyLinkItem(userSenderId, profileReceiverId, text, item);
    }

    @Override
    public void sendGenericMail(UserModel userReciver, String testo) {
        zoonSDKUseCase.sendGenericMail(userReciver, testo);
    }

    @Override
    public void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName) {
        zoonSDKUseCase.sendMailTextAndTemplate(userReciver, testo, templateName);
    }

    @Override
    public void sendMailTextAndTemplate(String emailReciver, String testo, String templateName) {
        zoonSDKUseCase.sendMailTextAndTemplate(emailReciver, testo, templateName);
    }

    @Override
    public void sendMailTemplate(UserModel userReciver, String templateName) {
        zoonSDKUseCase.sendMailTemplate(userReciver, templateName);
    }

    @Override
    public void sendMailTemplate(String emailReciver, String templateName) {
        zoonSDKUseCase.sendMailTemplate(emailReciver, templateName);
    }

    @Override
    public void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName) {
        zoonSDKUseCase.sendApprovalMail(userSender, userReciver, entityName);
    }

    @Override
    public void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate) {
        zoonSDKUseCase.sendMailMapTemplate(userReciver, templateName, mapTemplate);
    }

    @Override
    public UserModel getCurrentUser(Item item) {
        return zoonSDKUseCase.getUser(item.getTenantId(), item.getCurrentUserInfo());
    }

    @Override
    public ZoonProfileModel getCurrentProfile(Item item) {
        return zoonSDKUseCase.getProfile(String.valueOf(item.getCurrentUserInfo().get(CURRENT_PROFILE)), item.getTenantId());
    }

    @Override
    public void setCurrentProfile(String profileId, Item item) {
        zoonSDKUseCase.setProfile(profileId, item.getCurrentUserInfo());
    }

    @Override
    public String getCurrentProfileName(Item item) {
        return getCurrentProfile(item).getLabel();
    }

    @Override
    public GroupModel getCurrentGroup(Item item) {
        return zoonSDKUseCase.getGroup(String.valueOf(item.getCurrentUserInfo().get(CURRENT_GROUP)), item.getTenantId());
    }

    @Override
    public RoleModel getCurrentRole(Item item) {
        return zoonSDKUseCase.getRole(String.valueOf(item.getCurrentUserInfo().get(CURRENT_ROLE)), item.getTenantId());
    }

    @Override
    public ZoonApplicationRole getCurrentApplicationRole(Item item) {
        return zoonSDKUseCase.getApplicationRole(String.valueOf(item.getCurrentUserInfo().get(CURRENT_ROLE)), item.getTenantId());
    }

    @Override
    public void loggerStartRule(Map parameters, Logger logger, String ruleName) {
        zoonSDKUseCase.loggerStartRule(parameters, logger, ruleName);
    }

    @Override
    public List<Item> search(SearchCriteria criteria, String collectionName, Map parameters) {
        return zoonSDKUseCase.search(criteria, collectionName, parameters, (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

}
