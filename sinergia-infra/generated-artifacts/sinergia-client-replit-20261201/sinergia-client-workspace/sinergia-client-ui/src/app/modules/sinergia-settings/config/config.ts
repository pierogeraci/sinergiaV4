import {
  SETTINGS_CHANGE_PASSWORD_PATH,
  SETTINGS_GENERAL_PATH,
  SETTINGS_NOTIFICATIONS_PATH,
  SETTINGS_PROFILE_PATH,
  SETTINGS_TAG_PATH
} from '../../../config/config';

// Path
export const GENERAL_PATH_ID = 'general/:id';
export const USER_PROFILE_PATH_ID = 'user-profile/:id';
export const CHANGE_PASSWORD_PATH_ID = 'change-password/:id';
export const NOTIFICATION_PATH_ID = 'notifications/:id';
export const TAG_PATH_ID = 'tag/:id';

// tabs of the setings
export const SETTINGS_TABS = [
  {
    id: null,
    name: null,
    labelMultilingual: {it: 'sinergia-settings.general-tab', en: 'sinergia-settings.general-tab'},
    path: SETTINGS_GENERAL_PATH
  },
  {
    id: null,
    name: null,
    labelMultilingual: {it: 'sinergia-settings.profile-tab', en: 'sinergia-settings.profile-tab'},
    path: SETTINGS_PROFILE_PATH
  },
  {
    id: null,
    name: null,
    labelMultilingual: {it: 'sinergia-settings.change-password-tab', en: 'sinergia-settings.change-password-tab'},
    path: SETTINGS_CHANGE_PASSWORD_PATH
  },
  {
    id: null,
    name: null,
    labelMultilingual: {it: 'sinergia-settings.notifications-tab', en: 'sinergia-settings.notifications-tab'},
    path: SETTINGS_NOTIFICATIONS_PATH
  },
  {
    id: null,
    name: null,
    labelMultilingual: {it: 'sinergia-settings.tags-tab', en: 'sinergia-settings.tags-tab'},
    path: SETTINGS_TAG_PATH
  }
];

// configuration for User Profile Form
export const SETTING_CHANGEPASSWORD_FIELDS = [
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      type: 'string',
      validator: 'required',
      placeholderMultilingual: {
        it: 'Vecchia Password',
        en: 'Old Password'
      },
    },
    name: 'passwordOld',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Vecchia Password *',
      en: 'Old Password *'
    },
    inputType: 'password'

  },
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      type: 'string',
      validator: 'required',
      placeholderMultilingual: {
        it: 'Nuova Password',
        en: 'New Password'
      },
    },
    name: 'passwordNew',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Nuova Password *',
      en: 'New Password *'
    },
    inputType: 'password'

  },
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      type: 'string',
      validator: 'required',
      placeholderMultilingual: {
        it: 'Conferma Password',
        en: 'Confirm Password'
      },
    },
    name: 'passwordConfirm',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Conferma Password *',
      en: 'Confirm Password *'
    },
    inputType: 'password',

  },
];

// Message error for User Profile Form
export const USERPROFILE_ERROR_FORM =
  {
    invalidInformation: {it: 'Informazione non valida', en: 'Invalid information'},
    newPasswordMatch: {it: 'Le password devono coincidere', en: 'Passwords must match'},
    requiredField: {it: 'Campo obbligatorio', en: 'Required field'}
  };

// configuration for Notifications Form
export const SETTING_NOTIFICATIONS_FIELDS = [
  {
    type: 'select',
    name: 'notificationQuantityMax',
    entityComponentFormConfig: {validator: ''},
    permissions: {writable: true},
    entityComponentWidget: {type: 'select'}
  },
  {
    type: 'select',
    name: 'notificationQuantityValidity',
    entityComponentFormConfig: {validator: ''},
    permissions: {writable: true},
    entityComponentWidget: {type: 'select'}
  }
];

// Value for Notifications quantity
export const SETTINGS_NOTIFICATIONS_QUANTITY = [100, 300, 500, 1000];

// Value for config Notifications quantity
export const CONFIG_SETTINGS_NOTIFICATION = {
  entityComponentFormConfig: {
    labelMultilingual: {
      it: "Selezionare la quantità",
      en: "Select quantity"
    },
    placeholderMultilingual: {
      it: "Selezionare la quantità",
      en: "Select quantity"
    }
  }
}

// Value for Notifications expiration
export const SETTINGS_NOTIFICATIONS_EXPIRATION = [1, 3, 6];

// configuration for General Form
export const SETTING_GENERAL_FIELDS = [
  {
    type: 'select',
    name: 'language',
    entityComponentFormConfig: {validator: ''},
    entityComponentWidget: {type: 'select'},
    permissions: {writable: true}
  }
];

export const POST_TAG_ERROR_MESSAGE = {it: 'Non è possibile aggiungere questo tag. Per inserire un favorito utilizzare l\'apposita funzionalità.', en: 'It is not possible to add this tag. To insert a favorite use the appropriate function.'};

// table configuration of settings tag
export const TAG_TABLE_CONFIG = {
    name: {
    name: 'name',
      id: 3759,
      order: 100,
      type: 'string',
      sortable: '1',
      visible: '1',
      hidden: '1',
      entityTableColumn: '1',
      lookupTableColumn: '0',
      labelMultilingual: {
      it: 'Nome TAG',
        en: 'TAG name'
    },
    style: 'sinergia-col-lg',
      fixedPosition: null
  }
};

// new tag config
export const NEW_TAG_CONFIG = [
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      type: 'string',
      validator: 'required',
      placeholderMultilingual: {
        it: 'Nome Tag',
        en: 'Name Tag'
      },
    },
    name: 'nomeTag',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Nome Tag',
      en: 'Name Tag'
    },
    inputType: 'text',

  },
];

// error message unsupported file
export const ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED = {
  it: 'Si prega di inserire formato di file accettato.',
  en: 'Please enter accepted file format.'
}

// error message unsupported file
export const ERROR_MESSAGE_SIZE_ACCEPTED = {
  it: 'Si prega di inserire file con dimensione massima 2MB.',
  en: 'Please insert files with a maximum size of 2MB.'
}

// error message unsupported file
export const ERROR_MESSAGE_SIZE_78_PX = {
  it: 'Si prega di inserire file con della grandezza di 78 * 78 px.',
  en: 'Please insert the file with the size of 78 * 78 px.'
}

// max size avatar 2MB
export const MAX_SIZE_AVATAR = 2097152;

// accepted format avatar
export const ACCEPTED_FORMAT_AVATAR = [
  "image/jpeg",
  "image/png",
  "image/.JPG"
];
