package it.hndigee.zoonengine.application.outputport;

import it.hndigee.zoonengine.domain.model.*;
import it.hndigee.zoonengine.domain.model.search.SearchCriteria;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;

public interface ZoonSDK {

    Item save(Item item, Map<String, Object> parameters);

    Item getItemById(String itemId, String collectionName, Map<String, Object> parameters);

    boolean deleteItemById(String itemId, String collectionName, Map<String, Object> parameters);

    boolean deleteItem(Item item);

    void deleteItems(List<Item> items, Map<String, Object> parameters);

    void deleteItemsByIds(List<String> listIds, String collectionName, Map<String, Object> parameters);

    void signal(Item item);

    void signal(Item item, Map<String, Object> workflowParams);

    void assignTask(Item item, String userId);

    Object executeRule(String name, Map<String, Object> params) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    Object executeAction(String name, Item item, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, InvocationTargetException, NoSuchMethodException, InstantiationException, IllegalAccessException;

    void sendFullMail(String emailAddress, String language, String templateName, Map<String, Object> mapTemplateMail, String cc, String bcc, String subject, String tpl_inv_cfz, List<Asset> attachments);


    void notify(String userSenderId, String profileReceiverId, String text) throws Exception;

    void notifyLinkItem(String userSenderId, String profileReceiverId, String text, Item item);

    void sendGenericMail(UserModel userReciver, String testo);

    void sendMailTextAndTemplate(UserModel userReciver, String testo, String templateName);

    void sendMailTextAndTemplate(String emailReciver, String testo, String templateName);

    void sendMailTemplate(UserModel userReciver, String templateName);

    void sendMailTemplate(String emailReciver, String templateName);

    void sendApprovalMail(UserModel userSender, UserModel userReciver, String entityName);

    void sendMailMapTemplate(UserModel userReciver, String templateName, Map<String, Object> mapTemplate);

    UserModel getCurrentUser(Item item);

    ZoonProfileModel getCurrentProfile(Item item);

    void setCurrentProfile(String profileId, Item item);

    String getCurrentProfileName(Item item);

    GroupModel getCurrentGroup(Item item);

    RoleModel getCurrentRole(Item item);

    ZoonApplicationRole getCurrentApplicationRole(Item item);

    void loggerStartRule(Map parameters, Logger logger, String ruleName);

    List<Item> search(SearchCriteria criteria, String collectionName, Map parameters);
}
