import {InjectionToken} from '@angular/core';
import {OverlayConfig} from '@angular/cdk/overlay';

// lookup types
export const LOOKUP_TYPES_SET_FV = ['lookupSingle', 'lookupSingleCopy', 'lookupMultiple', 'lookupMultipleCopy'];
// lookup types  // TODO Alex & Virginia - da verificare se non servono quelli multiply
export const LOOKUP_TYPES = ['lookupSingle', 'lookupSingleCopy'];

export const Z_CONFIRM_DIALOG_CONFIG = {
  panelClass: 'sinergia-widget-confirm-dialog__container',
  id: 'zw-confirm',
  ariaLabel: 'ConfirmPassord',
  disableClose: true,
  autoFocus: true,
  data: {
    title: null,
    message: null,
    labelButtonConfim: null,
    styleButtonConfim: ''
  }
};

// configuration for info dialog
export const ZW_INFO_DIALOG_CONFIG = {
  id: 'zw-info',
  panelClass: 'sinergia-widget-info-dialog__container',
  ariaLabel: 'ConfirmPassord',
  disableClose: true,
  autoFocus: true,
  data: {
    title: null,
    message: null,
    labelButtonConfim: null,
    styleButtonConfim: ''
  }
};

// configuration error code message
export const ERROR_CODE = {
  code401: 401,         // unauthorized access
  code403: 403,         // expired password
  code404: 404,         // not found generic
  code406: 406,         // expired session
  code409: 409,         // already logged
  code400001: 400001,   // old password is wrong
  code400002: 400002,   // new password and confirm password is not equal
  code500: 500          // generic error
};

// Value for General Language
export const CONFIGURATION_LANGUAGE = [
  {
    id: 'it-IT',
    labelMultilingual: {it: 'Italiano', en: 'Italian'},
    image: 'assets/images/it.jpg',
    lang: 'it'
  },
  {
    id: 'en-GB',
    labelMultilingual: {it: 'Inglese', en: 'English'},
    image: 'assets/images/en.jpg',
    lang: 'en'
  }
];

export const CONFIGURATION_LANGUAGE_COMBOBOX = {
  entityComponentFormConfig: {
    labelMultilingual: {it: 'Selezionare la lingua', en: 'Select language'},
    placeholderMultilingual: {it: 'Selezionare la lingua', en: 'Select language'},
  }
}

// value for error message for not validate required
export const FAIL_ERROR_EXECUTE_ACTIONS = {
  it: 'Non è stato possibile eseguire l\'azione {action}. Si prega di controllare i dati mancanti o non corretti.',
  en: 'The action {action} could not be performed. Please check the missing data.'
};

// value for error message for in FormControl all fields are present
export const FAIL_ERROR_DISCREPANCY_CONFIGURATION = {
  it: 'Non è possibile eseguire l’azione, prego controllare l\'accesso dei dati!',
  en: 'The action cannot be performed, please check data access!'
};

// value for error message for unauthorized
export const FAIL_ERROR_UNAUTHORIZED_GET_ITEM = {
  it: 'Formato del file non supportato',
  en: 'Unsupported file format'
};

// value for error message for unauthorized for create new lookup
export const FAIL_ERROR_UNAUTHORIZED_GET_ITEM_NEW_LOOKUP = {
  it: 'Non si hanno i permessi per poter aggiungere l\'item nel campo selezionato.',
  en: 'You do not have the permissions to add the item in the selected field.'
};

// value for error message for not validate filed on Structured
export const FAIL_ERROR_VALIDATE_STRUCTURED_DATA = {
  it: 'Si prega di controllare i dati mancanti o non corretti.',
  en: 'Please check the missing data.'
};

// value for error message for not validate required
export const FAIL_ERROR_ADD_NEW_CUSTOM_FILTER = {
  it: 'Non è stato possibile aggiungere il nuovo filtro. Si prega di controllare i dati mancanti o non corretti.',
  en: 'The new filter could not be added. Please check the missing data.'
};

// value for error message for not validate required
export const ERROR_DUPLICATE_NEW_CUSTOM_FILTER = {
  it: 'Non è stato possibile aggiungere il nuovo filtro. Filtro con questi parametri già esiste.',
  en: 'The new filter could not be added. Filter with these parameters already exists.'
};

// value for success message for new custom filter
export const SUCCESS_ADD_NEW_CUSTOM_FILTER = {
  it: 'Filtro aggiunto con successo.',
  en: 'Filter added successfully.'
};

// value for success message for delete custom filter
export const SUCCESS_DELETE_CUSTOM_FILTER = {
  it: 'Filtro rimosso con successo.',
  en: 'Filter removed successfully.'
};

// value for success message for delete filters
export const SUCCESS_DELETE_FILTERS = {
  it: 'Filtri rimossi con successo.',
  en: 'Filters removed successfully.'
};

// notice shown when changing folder removes a custom filter that does not apply to the newly
// selected folder's content (folder-tree list only)
export const NOTICE_FILTERS_REMOVED_ON_FOLDER_CHANGE = {
  it: 'Alcuni filtri non applicabili al contenuto della cartella selezionata sono stati rimossi.',
  en: 'Some filters that do not apply to the selected folder\'s content have been removed.'
};

// value for success message for new custom filter
export const SUCCESS_UPDATED_ITEMS_LIST = {
  it: 'Lista aggiornata.',
  en: 'Updated list.'
};

// value for error message for not validate note
export const FAIL_ERROR_SAVE_NOTE = {
  it: 'Non è stato possibile eseguire l\'azione. Si prega di controllare i dati mancanti o non corretti.',
  en: 'The action could not be performed. Please check the missing data.'
};


// value for error message for not permissions item
export const FAIL_ERROR_PERMISSION_ITEM = {
  it: 'Non è stato possibile inserire l\'item perchè non si hanno i permessi per visualizzarlo.',
  en: 'It was not possible to insert the item because you do not have the permissions to view it.'
};

// Const for error parameters send by importedCode js message
export const ERROR_MESSAGE_PARAMETER_IMPORTED_CODE = {
  it: 'I dati di navigazione non sono corretti. Si prega di contattare l\'amministratore di sistema.',
  en: 'The navigation data is not correct. Please contact the system administrator.'
}

// Const for not permissions for create new item by importedCode js error message
export const ERROR_MESSAGE_NOT_PERMISSION_FOR_NEW_ITEM = {
  it: 'Non si hanno i permessi per creare l’item. Si prega di contattare l\'amministratore di sistema.',
  en: 'You do not have the permissions to create the item. Please contact the system administrator.'
}

// Const error message fo discrepancy data
export const ERROR_MESSAGE_DISCREPANCY_DATA = {
  it: 'Errore, incongruenza dei dati. Si prega di contattare l\'amministratore di sistema.',
  en: 'Error, data inconsistency. Please contact the system administrator.'
}

// Overlay default config
export const OVERLAY_DEFAULT_CONFIG: OverlayConfig = {
  hasBackdrop: true,
  backdropClass: null,
  panelClass: ['zs-overlay__panel', 'rounded-bottom', 'zs-animation-fade-in--ease05']
}

// Overlay panel injection TOKEN
export const OVERLAY_PANEL_DATA = new InjectionToken<{}>('OVERLAY_PANEL_DATA');

// const for info message of version column
export const INFO_MESSAGE_VERSION_COLUMN = {
  it: 'Puoi cambiare la versione di un <strong>asset in Minor</strong> dove cambi la cifra dopo il punto (esempio da 1.0 a 1.1). Oppure cambiare la versione di un <strong>asset in Major</strong> dove cambi la cifra prima del punto (esempio da 1.0 a 2.0)',
  en: 'You can change the version of an <strong> asset to Minor </strong> where you change the digit after the dot (example from 1.0 to 1.1). Or change the version of an <strong>asset to Major</strong> where you change the digit before the dot (example from 1.0 to 2.0)'
};

// Message for error load from wsrest available value of form
export const AVAILABLE_VALUE_FORM_ERROR = {
  it: 'E\' stato riscontrato un errore nel caricamento dei dati disponibili di una lista. Si prega di aggiornare la pagina. Se l\'errore persiste contattare l\'amministratore di sistema.',
  en: 'An error was encountered in loading the available data from a list. Please refresh the page. If the error persists, please contact system administrator'
};
