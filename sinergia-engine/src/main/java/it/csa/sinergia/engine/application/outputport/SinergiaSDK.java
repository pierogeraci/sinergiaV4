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

    /**
     * Invia un segnale BPMN alla sola istanza di workflow dell'item (mai globale) e riallinea l'item.
     * Diverso da {@link #signal(Item)}, che completa il task corrente. Il payload ammette solo valori scalari.
     */
    void sendSignal(Item item, String signalName, Map<String, Object> data);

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

    // ---------- File e allegati ----------

    /**
     * Carica un file su GridFS (stesso percorso di {@code POST /ws-impl/upload}).
     *
     * @return mappa con {@code upload} e {@code resources}, pronta da inserire nell'asset
     */
    Map<String, Object> uploadFile(String name, String extension, byte[] content, Map<String, Object> parameters);

    /**
     * Crea un allegato tecnico e lo collega all'item indicato (stesso percorso del pannello
     * «Note ed Allegati» del Client).
     *
     * @return true se l'allegato è stato creato e collegato
     */
    boolean addAttachment(String itemId, String collectionName, String name, String extension, byte[] content, Map<String, Object> parameters);

    /**
     * Contenuto binario del file {@code fileId} (id del file GridFS o dell'item a cui è associato).
     * Con {@code version} null o vuota restituisce l'ultima versione.
     */
    byte[] getFileContent(String fileId, String version, Map<String, Object> parameters);

    /**
     * Elimina un allegato dell'item. La collection è obbligatoria: dal solo itemId non è
     * possibile risalire in modo univoco alla collection dell'item.
     */
    boolean deleteAttachment(String itemId, String collectionName, String attachmentId, Map<String, Object> parameters);

    /** Allegati dell'item (non le note), come righe con itemId, nome file e metadati. */
    List<Map<String, Object>> listAttachments(String itemId, String collectionName, Map<String, Object> parameters);

    // ---------- Definizione entità e lookup ----------

    /**
     * Definizione corrente (ultima versione) dell'entità: etichette, proprietà con tipo, widget
     * e opzioni delle tendine.
     */
    Map<String, Object> getEntityDefinition(String entityName, Map<String, Object> parameters);

    /**
     * Cerca un item per valore esatto di una proprietà. Restituisce null se non esiste; lancia
     * un'eccezione se i risultati sono più di uno (lookup ambiguo). Il nome del campo può essere
     * indicato con o senza il prefisso {@code data.}.
     */
    Item getItemByField(String collectionName, String fieldName, Object value, Map<String, Object> parameters);

    /**
     * Aggiorna solo le proprietà indicate di un item esistente, con validazione, titolo e
     * audit del salvataggio standard. I valori null non sono ammessi.
     */
    Item updateItem(String itemId, String collectionName, Map<String, Object> fields, Map<String, Object> parameters);

    // ---------- Gerarchia a cartelle: collegamenti a più cartelle ----------

    /**
     * Collega un item (non cartella) a un'altra cartella, senza cambiare il padre principale.
     * Applica gli stessi controlli dell'operazione del Client, con il profilo indicato in
     * {@code parameters} (tenantId e currentUserInfo obbligatori): cartella esistente e di tipo
     * cartella, tipo ammesso, permesso di aggiungere contenuto, accesso all'item, limite di
     * collegamenti. Idempotente. Non disponibile nelle regole con uso API.
     */
    Item linkItemToFolder(String itemId, String folderId, Map<String, Object> parameters);

    /**
     * Rimuove il collegamento fra l'item e la cartella, con i controlli di accesso del profilo
     * indicato in {@code parameters}. Idempotente. Non disponibile nelle regole con uso API.
     */
    Item unlinkItemFromFolder(String itemId, String folderId, Map<String, Object> parameters);

    /**
     * Altre cartelle in cui l'item è presente oltre a quella principale: solo le cartelle
     * visibili al profilo indicato in {@code parameters}. Ogni riga contiene {@code id},
     * {@code entityName}, {@code title} e {@code sinergiaFolder}. Non disponibile nelle regole
     * con uso API.
     */
    List<Map<String, Object>> getLinkedFolders(String itemId, Map<String, Object> parameters);

    // ---------- Regole con uso API (sinergia-api) ----------
    //
    // Disponibili solo quando la regola è eseguita da sinergia-api con una chiave di integrazione:
    // l'identità è quella della chiave e non si indica. Policy/ACE, campi scrivibili e contenuti
    // aggiungibili del profilo di servizio sono applicati dal servizio di acquisizione. Nell'uso
    // API tutti gli altri metodi di questa interfaccia sono disattivati.

    /** Tenant, username e profileId della chiave di integrazione (sola lettura). */
    Map<String, String> getCaller();

    /**
     * Crea un item con la bozza e il Salva standard. Le chiavi non scrivibili o sconosciute sono
     * scartate e restituite in {@code discardedKeys}; chiave esterna duplicata = 409.
     */
    Map<String, Object> createItem(String entityName, String keyProperty, Map<String, Object> fields);

    /**
     * Aggiunge al contenuto {@code contentName} dell'item il file caricato con la richiesta
     * ({@code fileId}). Dimensione e impronta devono coincidere con le proprietà dell'item indicate.
     * {@code titleProperty} può essere null.
     */
    Map<String, Object> attachFile(String fileId, String entityName, String keyProperty, String keyValue,
                                   String contentName, String sizeProperty, String hashProperty,
                                   String hashAlgorithmProperty, String titleProperty);

    /** Metadati visibili al profilo e allegati del contenuto. Item non visibile = 404. */
    Map<String, Object> readItem(String entityName, String keyProperty, String keyValue, String contentName);

    /**
     * Sceglie come risposta l'ultima versione dell'allegato {@code assetId}: con esito 2xx
     * sinergia-api restituisce il file binario. Ritorna nome e dimensione del file.
     */
    Map<String, Object> downloadFile(String entityName, String keyProperty, String keyValue,
                                     String contentName, String assetId);

    /** Nome originale del file caricato con la richiesta. */
    String getUploadedFileName(String fileId);

    /** Dimensione in byte del file caricato con la richiesta. */
    long getUploadedFileSize(String fileId);
}
