package it.hndigee.zoon.entity.utils;

import it.hndigee.zoon.zoon_utils.utils.Multilingual;

public interface ConstantsMultilingual {

    Multilingual MSG_LOG_ACTION_SUCCESS = new Multilingual(
            "L'azione '?0' è stata eseguita correttamente",
            "Action '?0' was successful execute");
    Multilingual MSG_LOG_GENERIC_ACTION_SUCCESS = new Multilingual(
            "Azione eseguita",
            "Action performed");
    Multilingual MSG_LOG_POST_NOTE = new Multilingual(
            "Aggiunta una nuova nota all'Item",
            "Added a new note to the Item");
    Multilingual MSG_LOG_PUT_NOTE = new Multilingual(
            "Modificata una nota dell'Item",
            "Changed an item note");
    Multilingual MSG_LOG_DELETE_NOTE = new Multilingual(
            "Eliminata una nota dall'Item",
            "Deleted a note from the Item");
    Multilingual MSG_LOG_POST_ATTACHMENT = new Multilingual(
            "Aggiunto un allegato all'Item",
            "Added an attachment to the Item");
    Multilingual MSG_LOG_DELETE_ATTACHMENT = new Multilingual(
            "Eliminato un allegato dall'Item",
            "Deleted an attachment from the Item");
    Multilingual MSG_LOG_ADD_COLLABORATOR = new Multilingual(
            "Invito di collaborazione sull'Item per il profilo: '?0'",
            "Profile Item Collaboration Invitation: '?0'");
    Multilingual MSG_LOG_REMOVE_COLLABORATOR = new Multilingual(
            "Revoca di collaborazione sull'Item per il profilo: '?0'",
            "Revocation of collaboration on the Item for the profile: '?0'");
    Multilingual MSG_PARTIAL_MULTI_ACTION = new Multilingual(
            "Errore durante l esecuzione dell Azione in alcuni Items. Dati non corretti, prego controllare!",
            "Error while performing the Action on some Items. Incorrect data, please check!");
    Multilingual MSG_LOG_DELETE_ASSET = new Multilingual(
            "Eliminato asset dell'Item",
            "Eliminated Item Asset");
    Multilingual MSG_LOG_GET_ITEM_DETAILS = new Multilingual(
            "Visualizzazione dati dell'Item",
            "Item data display");
}
