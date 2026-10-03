package it.csa.sinergia.engine.domain.service;


import it.csa.sinergia.engine.application.inputport.ItemSaveUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Component
@RequiredArgsConstructor
public class SinergiaSDKImpl implements SinergiaSDK {

    private final SinergiaSDKUseCase zoonSDKUseCase;
    private final ItemSaveUseCase itemSaveUseCase;
    private boolean readOnly;

    /**
     * Creates a copy that preserves read access to the SDK while rejecting
     * operations with persistent or external side effects.
     */
    public SinergiaSDKImpl readOnlyCopy() {
        SinergiaSDKImpl copy = new SinergiaSDKImpl(zoonSDKUseCase, itemSaveUseCase);
        copy.readOnly = true;
        return copy;
    }

    private void ensureWritable(String operation) {
        if (readOnly) {
            throw new IllegalStateException(String.format(READ_ONLY_TEST_ERROR_PREFIX, operation));
        }
    }

    @Override
    public Item save(Item item, Map<String, Object> parameters) {
        ensureWritable("save");
        if (item.getId() == null) {
            return zoonSDKUseCase.createItem(item, parameters);
        } else {
            return zoonSDKUseCase.updateItem(item);
        }
    }

    @Override
    public Item saveItem(Item item) {
        ensureWritable("saveItem");
        return itemSaveUseCase.save(item);
    }

    @Override
    public Item getItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        return zoonSDKUseCase.getItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID));
    }

    @Override
    public boolean deleteItemById(String itemId, String collectionName, Map<String, Object> parameters) {
        ensureWritable("deleteItemById");
        return zoonSDKUseCase.deleteItemById(new ObjectId(itemId), collectionName, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public boolean deleteItem(Item item) {
        ensureWritable("deleteItem");
        return zoonSDKUseCase.deleteItem(item, item.getCurrentUserInfo());
    }

    @Override
    public void deleteItems(List<Item> items, Map<String, Object> parameters) {
        ensureWritable("deleteItems");
        zoonSDKUseCase.deleteItems(items, (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void deleteItemsByIds(List<String> listIds, String collectionName, Map<String, Object> parameters) {
        ensureWritable("deleteItemsByIds");
        zoonSDKUseCase.deleteItemByIdS(listIds.stream().map(ObjectId::new).collect(Collectors.toList()), collectionName,
                (String) parameters.get(TENANT_ID), (Map<String, Object>) parameters.get(CURRENT_USER_INFO));
    }

    @Override
    public void signal(Item item) {
        ensureWritable("signal");

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        zoonSDKUseCase.signal(item, profileId, Map.of());
    }

    @Override
    public void signal(Item item, Map<String, Object> workflowParams) {
        ensureWritable("signal");

        if (item.getCurrentUserInfo().get(CURRENT_PROFILE) == null) {
            throw new IllegalArgumentException("Current profile info is required to signal a task");
        }

        String profileId = (String) item.getCurrentUserInfo().get(CURRENT_PROFILE);

        zoonSDKUseCase.signal(item, profileId, workflowParams);
        //zoonSDKUseCase.signal(item.getId(), item.getTenantId(), item.getCollectionName(), item.getContainerId(), item.getProcessId(), item.getWorkflowInstanceId(), item.getWorkflowTaskId(), USER_ADMIN_ID, workflowParams);
    }

    @Override
    public void assignTask(Item item, String profileId) {
        ensureWritable("assignTask");
        zoonSDKUseCase.assignTask(item, profileId, item.getTenantId());
    }

    @Override
    public Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        if (!readOnly) {
            return zoonSDKUseCase.executeRule(name, params);
        }

        Map<String, Object> safeParameters = new LinkedHashMap<>(params);
        safeParameters.put(ZOON_SDK, this);
        return zoonSDKUseCase.executeRule(name, safeParameters);
    }

    @Override
    public Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException {
        ensureWritable("executeAction");
        return zoonSDKUseCase.executeAction(name, item, parameters);
    }

    @Override
    public void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments) {
        ensureWritable("sendFullMail");
        zoonSDKUseCase.sendFullMail(emailAddress, language, templateName, mapTemplateMail, cc, bcc, subject, tpl_inv_cfz, attachments);
    }

    @Override
    public void notify(String userSenderId, String profileReceiverId, String text) {
        ensureWritable("notify");
        zoonSDKUseCase.notify(userSenderId, profileReceiverId, text);
    }

    @Override
    public void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item) {
        ensureWritable("notifyLinkItem");
        zoonSDKUseCase.notifyLinkItem(userSenderId, profileReceiverId, text, item);
    }

    @Override
    public void sendGenericMail(UserModel userReciver, String testo) {
        ensureWritable("sendGenericMail");
        zoonSDKUseCase.sendGenericMail(userReciver, testo);
    }

    @Override
    public void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName) {
        ensureWritable("sendMailTextAndTemplate");
        zoonSDKUseCase.sendMailTextAndTemplate(userReciver, testo, templateName);
    }

    @Override
    public void sendMailTextAndTemplate(String emailReciver, String testo, String templateName) {
        ensureWritable("sendMailTextAndTemplate");
        zoonSDKUseCase.sendMailTextAndTemplate(emailReciver, testo, templateName);
    }

    @Override
    public void sendMailTemplate(UserModel userReciver, String templateName) {
        ensureWritable("sendMailTemplate");
        zoonSDKUseCase.sendMailTemplate(userReciver, templateName);
    }

    @Override
    public void sendMailTemplate(String emailReciver, String templateName) {
        ensureWritable("sendMailTemplate");
        zoonSDKUseCase.sendMailTemplate(emailReciver, templateName);
    }

    @Override
    public void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName) {
        ensureWritable("sendApprovalMail");
        zoonSDKUseCase.sendApprovalMail(userSender, userReciver, entityName);
    }

    @Override
    public void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate) {
        ensureWritable("sendMailMapTemplate");
        zoonSDKUseCase.sendMailMapTemplate(userReciver, templateName, mapTemplate);
    }

    @Override
    public UserModel getCurrentUser(Item item) {
        return zoonSDKUseCase.getUser(item.getTenantId(), item.getCurrentUserInfo());
    }

    @Override
    public SinergiaProfileModel getCurrentProfile(Item item) {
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
    public SinergiaApplicationRole getCurrentApplicationRole(Item item) {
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
