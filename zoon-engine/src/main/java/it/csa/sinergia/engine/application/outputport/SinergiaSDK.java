package it.csa.sinergia.engine.application.outputport;

import it.csa.sinergia.engine.domain.model.*;
import it.csa.sinergia.engine.domain.model.search.SearchCriteria;
import org.codehaus.commons.compiler.CompileException;
import org.slf4j.Logger;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Map;

public interface SinergiaSDK {

    String READ_ONLY_TEST_ERROR_PREFIX = "Janino rule test is read-only: operation '%s' was blocked; no data was changed.";

    Item save(Item item, Map<String, Object> parameters);

    /**
     * Salva l'item eseguendo esattamente i passi della persistenza built-in dell'azione SALVA:
     * regola di validazione, merge dei soli campi editabili sul documento persistito (preserva
     * {@code taskSummary} e metadati), conferma degli asset caricati e non ancora committati,
     * utente/data di modifica e allineamento di {@code itemId} / {@code jcrUUID}.
     *
     * <p>È il metodo da usare in una regola di creazione/salvataggio che sostituisce il
     * salvataggio built-in: a differenza di {@link #save(Item, Map)} non avvia il workflow e
     * non sovrascrive il documento persistito con il solo payload della richiesta.</p>
     *
     * @param item item da salvare (nuovo se privo di id, altrimenti aggiornamento)
     * @return item come risulta dopo la scrittura
     */
    Item saveItem(Item item);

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

    SinergiaProfileModel getCurrentProfile(Item item);

    void setCurrentProfile(String profileId, Item item);

    String getCurrentProfileName(Item item);

    GroupModel getCurrentGroup(Item item);

    RoleModel getCurrentRole(Item item);

    SinergiaApplicationRole getCurrentApplicationRole(Item item);

    void loggerStartRule(Map parameters, Logger logger, String ruleName);

    List<Item> search(SearchCriteria criteria, String collectionName, Map parameters);
}
