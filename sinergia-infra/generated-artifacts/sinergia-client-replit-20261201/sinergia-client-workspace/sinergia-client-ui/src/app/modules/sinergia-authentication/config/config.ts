// configuration for forgot password dialog
export const Z_FORGOT_PASSWORD_DIALOG_CONFIG = {
  id: 'zw-forgot-password',
  panelClass: 'sinergia-widget-forgot-password__container',
  hasBackdrop: true,
  backdropClass: 'cdk-overlay-transparent-backdrop',
  ariaLabel: 'ForgotPassword',
  disableClose: false,
  autoFocus: false
};

// configuration for authenticationForm
export const AUTH_FIELDS = [
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      validator: 'required',
      placeholderMultilingual: {
      it: 'Username',
      en: 'Username'
      },
    },
    name: 'email',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Username *',
      en: 'Username *'
    },
  },
  {
    entityComponentWidget: {type: 'text'},
    entityComponentFormConfig: {
      validator: 'required',
      placeholderMultilingual: {
        it: 'Password',
        en: 'Password'
      },
    },
    name: 'password',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Password *',
      en: 'Password *'
    },
    inputType: 'password'
  },
  {
    entityComponentWidget: {type: 'checkbox'},
    entityComponentFormConfig: {
      validator: null,
      labelMultilingual: {
        it: 'Remember me',
        en: 'Remember me'
      },
    },
    name: 'rememberMe',
    permissions: {writable: true},
    inputType: 'checkbox'
  }
];

// configuration for forgotPasswordForm
export const FORG_PASSW_FIELDS = [
  {
    entityComponentWidget: {type: 'input'},
    entityComponentFormConfig: {
      validator: 'required',
      placeholderMultilingual: {
        it: 'Password',
        en: 'Password'
      },
    },
    name: 'email',
    permissions: {writable: true},
    labelMultilingual: {
      it: 'Indirizzo email',
      en: 'Email address'
    },
  }
];

// configuration for changePasswordForm
export const CHANGE_PASSW_FIELDS = [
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

// Message error for change password Form
export const CHANGE_PASSW_ERROR_FORM =
  {
    requiredField: {it: 'Campo obbligatorio', en: 'Required field'},
    newPasswordMatch: {it: 'Le password devono coincidere', en: 'Passwords must match'}
  };

// Message for system error in change password
export const CHANGE_PASSW_SYSTEM_ERROR = {
  it: 'Errore, si prega di contattare l\'amministratore di sistema',
  en: 'Error, please contact system administrator'
};

// Message to view for reset password.
export const RESET_PASSW_MESSAGE = {
  it: 'Reset password in corso',
  en: 'Reset password in progress'
};
