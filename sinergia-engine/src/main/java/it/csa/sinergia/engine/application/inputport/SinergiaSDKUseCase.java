package it.csa.sinergia.engine.application.inputport;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import org.bson.types.ObjectId;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;

public interface SinergiaSDKUseCase {

    void signal(Item item, String userAdminId, Map<String, Object> params);

    void sendSignal(Item item, String profileId, String signalName, Map<String, Object> data);

    void assignTask(Item item, String profileId, String tenantId);

    Item createItem(Item item, Map<String, Object> parameters);

    Item getItemById(ObjectId id, String collectionName, String tenantId);

    Item updateItem(Item item);

    boolean deleteItemById(ObjectId id, String collectionName, String tenantId, Map<String, Object> currentUserInfo);

    Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    boolean deleteItem(Item item, Map<String, Object> currentUserInfo);

    void deleteItemByIdS(List<ObjectId> ids, String collectionName, String tenantId, Map<String, Object> currentUserInfo);

    void deleteItems(List<Item> items, String tenantId, Map<String, Object> currentUserInfo);

    void notify(String userSenderId, String profileReceiverId, String text);

    void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item);

    void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments);

    void sendGenericMail(UserModel userReciver, String testo);

    void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName);

    void sendMailTextAndTemplate(String emailReciver, String testo, String templateName);

    void sendMailTemplate(UserModel userReciver, String templateName);

    void sendMailTemplate(String emailReciver, String templateName);

    void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName);

    void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate);

    UserModel getUser(String tenantId, Map<String, Object> currentUserInfo);

    GroupModel getGroup(String groupId, String tenantId);

    RoleModel getRole(String roleId, String tenantId);

    SinergiaApplicationRole getApplicationRole(String roleId, String tenantId);

    SinergiaProfileModel getProfile(String profileId, String tenantId);

    void setProfile(String profileId, Map<String, Object> currentUserInfo);

    void loggerStartRule(Map parameters, Logger logger, String ruleName);

    List<Item> search(SearchCriteria criteria, String collectionName, Map parameters, Map<String, Object> currentUserInfo);
}