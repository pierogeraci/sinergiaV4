"use strict";
(self["webpackChunksinergia_client_ui_doc"] = self["webpackChunksinergia_client_ui_doc"] || []).push([["src_app_modules_sinergia-authentication_sinergia-authentication_module_ts"],{

/***/ 45910:
/*!********************************!*\
  !*** ./src/app/config/logo.ts ***!
  \********************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   ConfiguredLogo: () => (/* binding */ ConfiguredLogo),
/* harmony export */   DEFAULT_LOGO: () => (/* binding */ DEFAULT_LOGO),
/* harmony export */   FALLBACK_LOGO: () => (/* binding */ FALLBACK_LOGO)
/* harmony export */ });
// Logo configurabile per installazione: chiavi LOGO_LOGIN e LOGO_HEADER di
// assets/environment/environment.json (file conservato dagli aggiornamenti).
// Esempio: "LOGO_LOGIN": "/branding/cliente-logo.svg" (cartella del server fuori dalla release).
const DEFAULT_LOGO = 'assets/images/LogoSinergia.svg';
// Mostrato quando il file indicato manca o il nome e' sbagliato, invece di un'immagine rotta.
// LogoSinergia.svg: i file sinergia-logo* sono esclusi dalla build (ignore in angular.json).
const FALLBACK_LOGO = 'assets/images/LogoSinergia.svg';
class ConfiguredLogo {
  constructor(env, key) {
    const value = env?.[key];
    this.src = typeof value === 'string' && value.trim() ? value.trim() : DEFAULT_LOGO;
  }
  // Una sola sostituzione: se manca anche il logo di riserva non si genera un ciclo di errori.
  useFallback() {
    if (this.src !== FALLBACK_LOGO) {
      this.src = FALLBACK_LOGO;
    }
  }
}

/***/ }),

/***/ 94485:
/*!*******************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-recovery-password/sinergia-recovery-password.component.ts ***!
  \*******************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaRecoveryPasswordComponent: () => (/* binding */ SinergiaRecoveryPasswordComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../config/config */ 59225);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! rxjs/operators */ 89475);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../../services/sinergia-check-view-spinner-full-page.service */ 94577);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../services/sinergia-authentication-http.service */ 9478);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const


// ext lib












function SinergiaRecoveryPasswordComponent_div_11_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](0, "div", 7)(1, "div", 8)(2, "button", 9);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](3, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵlistener"]("click", function SinergiaRecoveryPasswordComponent_div_11_Template_button_click_2_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵresetView"](ctx_r1.goToLogin());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](4);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](5, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](3, 2, "sinergia-authentication.go-to-login.tooltip"));
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](5, 4, "sinergia-authentication.go-to-login"), " ");
  }
}
function SinergiaRecoveryPasswordComponent_div_12_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](0, "div")(1, "div", 10);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelement"](2, "mat-progress-spinner", 11);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaRecoveryPasswordComponent {
  /**
   * @constructor
   * @param {SinergiaAuthenticationHttpService} _zStoreSrv
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaAuthenticationHttpService} _zAuthHttpSrv
   */
  constructor(_zStoreSrv, _router, _route, _zCheckViewSpinner, _zLocaleSrv, _zAuthHttpSrv) {
    this._zStoreSrv = _zStoreSrv;
    this._router = _router;
    this._route = _route;
    this._zCheckViewSpinner = _zCheckViewSpinner;
    this._zLocaleSrv = _zLocaleSrv;
    this._zAuthHttpSrv = _zAuthHttpSrv;
    // init var
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.viewSpinner = true;
    this.messageToView = _config_config__WEBPACK_IMPORTED_MODULE_1__.RESET_PASSW_MESSAGE[this.language];
  }
  ngOnInit() {
    // set configuration for view spinner full page
    this.viewSpinner = true;
    this._zStoreSrv.initStore();
    if (!!this._route.snapshot?.params?.id) {
      this._zAuthHttpSrv.getConfirmPasswordRecovery(this._route.snapshot.params.id).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_7__.finalize)(() => {
        this.viewSpinner = false;
      })).subscribe(response => {
        this.messageToView = response.messageMultilingual[this.language];
      }, error => {
        this.messageToView = error.messageMultilingual[this.language];
      });
    }
  }
  /**
   * Navigate to Login Component
   */
  goToLogin() {
    this._router.navigate([_config_config__WEBPACK_IMPORTED_MODULE_0__.AUTH_LOGIN_PATH]);
  }
  static {
    this.ɵfac = function SinergiaRecoveryPasswordComponent_Factory(t) {
      return new (t || SinergiaRecoveryPasswordComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_8__.Router), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_8__.ActivatedRoute), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaCheckViewSpinnerFullPageService), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaAuthenticationHttpService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdefineComponent"]({
      type: SinergiaRecoveryPasswordComponent,
      selectors: [["sinergia-sinergia-recovery-password"]],
      decls: 13,
      vars: 8,
      consts: [[1, "container-fluid", "zs-align-items--center-o-v", "overflow-y-hidden"], [1, "row"], [1, "col-12"], [1, "px-3"], [1, "doc-login__heading"], ["class", "row mb-3", 4, "ngIf"], [4, "ngIf"], [1, "row", "mb-3"], [1, "col-12", "text-center"], ["type", "button", "mat-flat-button", "", "color", "primary", 1, "sinergia__color--white", "text-uppercase", "zs-letter-spacing--05", 3, "click", "matTooltip"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay", "zs-zindex__1010"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaRecoveryPasswordComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "div", 3)(4, "div", 4)(5, "h1");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](7, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](8, "p");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](9);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](10, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtemplate"](11, SinergiaRecoveryPasswordComponent_div_11_Template, 6, 6, "div", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtemplate"](12, SinergiaRecoveryPasswordComponent_div_12_Template, 3, 1, "div", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](7, 4, "sinergia-authentication.w-forgot-password.title"));
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](10, 6, ctx.messageToView));
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("ngIf", !ctx.viewSpinner);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("ngIf", ctx.viewSpinner);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_9__.NgIf, _angular_material_button__WEBPACK_IMPORTED_MODULE_10__.MatButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_11__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_12__.MatProgressSpinner, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_13__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 76883:
/*!*****************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-widget-change-password/sinergia-widget-change-password.component.ts ***!
  \*****************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetChangePasswordComponent: () => (/* binding */ SinergiaWidgetChangePasswordComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 59225);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! rxjs/operators */ 89475);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_3___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_3__);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-form-validation.service */ 72738);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../services/sinergia-authentication-http.service */ 9478);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ../../../../services/sinergia.service */ 6414);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_17__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_18__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_checkbox__WEBPACK_IMPORTED_MODULE_19__ = __webpack_require__(/*! @angular/material/checkbox */ 97024);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_20__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_21__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component */ 51682);
/* harmony import */ var _sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! ../sinergia-widget-recaptcha/sinergia-widget-recaptcha.component */ 3259);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const



// ext lib




















function SinergiaWidgetChangePasswordComponent_p_8_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](0, "p", 15);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtext"](1);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const ctx_r0 = _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtextInterpolate"](ctx_r0.messageValidatePassword);
  }
}
function SinergiaWidgetChangePasswordComponent_form_9_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](0, "form", 16);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelement"](1, "sinergia-input", 17)(2, "sinergia-input", 17)(3, "sinergia-input", 17);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const ctx_r0 = _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("formGroup", ctx_r0.sinergiaForm);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("language", ctx_r0.language)("formCtl", ctx_r0.sinergiaForm.get("passwordOld"))("config", ctx_r0.properties.passwordOld)("attributes", !!ctx_r0.hidePassword ? ctx_r0.properties.passwordOld : "text");
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("language", ctx_r0.language)("formCtl", ctx_r0.sinergiaForm.get("passwordNew"))("config", ctx_r0.properties.passwordNew)("attributes", !!ctx_r0.hidePassword ? ctx_r0.properties.passwordNew : "text");
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("language", ctx_r0.language)("formCtl", ctx_r0.sinergiaForm.get("passwordConfirm"))("config", ctx_r0.properties.passwordConfirm)("attributes", !!ctx_r0.hidePassword ? ctx_r0.properties.passwordConfirm : "text");
  }
}
function SinergiaWidgetChangePasswordComponent_div_30_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](0, "div")(1, "div", 18);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelement"](2, "mat-progress-spinner", 19);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaWidgetChangePasswordComponent {
  /**
   * Sinergia change password component
   * @constructor
   * @param {Router} _router
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
   * @param {SinergiaAuthenticationHttpService} zaHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(_router, _zUtilitiesSrv, _zFormValidationSrv, zLocaleSrv, zaHttpSrv, _zStoreSrv, matDialog, _sinergiaSrv) {
    this._router = _router;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._zFormValidationSrv = _zFormValidationSrv;
    this.zLocaleSrv = zLocaleSrv;
    this.zaHttpSrv = zaHttpSrv;
    this._zStoreSrv = _zStoreSrv;
    this.matDialog = matDialog;
    this._sinergiaSrv = _sinergiaSrv;
    // init variables
    this.subscriptionCollection = {};
    this.isRecaptchaValid = false;
    this.hidePassword = true;
    this.messageValidatePassword = '';
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get username value from store
    // @ts-ignore
    this.user = this._zStoreSrv.getAuth('user');
    if (!this.user || !this.user.emailAddress) {
      // view snackbar error and naviate to login
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_SYSTEM_ERROR);
      this.goToLogin();
    }
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // start view spinner
    this.viewSpinner = true;
    this.subscriptionCollection.getMessageValidatePassword = this.zaHttpSrv.getMessageValidatePassword().pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_13__.finalize)(() => {
      // stop view spinner
      this.viewSpinner = false;
      // initialize form
      this.initializeForm();
    })).subscribe(response => {
      this.messageValidatePassword = response[this.language];
    });
    // set fields' properties
    this.properties = (0,lodash__WEBPACK_IMPORTED_MODULE_3__.cloneDeep)((0,lodash__WEBPACK_IMPORTED_MODULE_3__.keyBy)(_config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_FIELDS, 'name'));
  }
  ngOnDestroy() {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Method for initialize Form
   */
  initializeForm() {
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_FIELDS);
  }
  /**
   * Method call service for change password
   */
  passwordChange() {
    // mark as touched controls of form
    this._zFormValidationSrv.markControlsAsTouched(this.sinergiaForm);
    // set form valid
    this._zFormValidationSrv.setFormAsValid(this.sinergiaForm);
    // validate form
    this.validateForm();
    if (this.sinergiaForm.valid) {
      // create payload to sent for change password
      const authDataChangePassword = {
        passwordOld: this.sinergiaForm.value.passwordOld,
        passwordNew: this.sinergiaForm.value.passwordNew,
        username: this.user.emailAddress
      };
      // start view spinner
      this.viewSpinner = true;
      this.subscriptionCollection.getPasswordChange = this.zaHttpSrv.getPasswordChange(authDataChangePassword).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_13__.finalize)(() => {
        // stop view spinner
        this.viewSpinner = false;
      })).subscribe(response => {
        this.goToLogin();
      }, err => {
        if (err.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_2__.ERROR_CODE.code400001) {
          // vecchia password errata
          this.sinergiaForm.get('passwordOld').setErrors({
            incorrect: true
          });
        }
        if (err.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_2__.ERROR_CODE.code400002) {
          //  nuova password errata
          this.sinergiaForm.get('passwordNew').setErrors({
            incorrect: true
          });
          this.sinergiaForm.get('passwordConfirm').setErrors({
            incorrect: true
          });
        }
      });
    }
  }
  /**
   * Method form validate form
   */
  validateForm() {
    let required = false;
    // Required passwordOld
    if (this.sinergiaForm.get('passwordOld').value === '') {
      this.sinergiaForm.get('passwordOld').setErrors({
        incorrect: true
      });
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // Required passwordNew
    if (this.sinergiaForm.get('passwordNew').value === '') {
      this.sinergiaForm.get('passwordNew').setErrors({
        incorrect: true
      });
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // Required passwordConfirm
    if (this.sinergiaForm.get('passwordConfirm').value === '') {
      this.sinergiaForm.get('passwordConfirm').setErrors({
        incorrect: true
      });
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_ERROR_FORM.requiredField);
      required = true;
    }
    // verify required
    if (!!required) {
      return;
    }
    // passwordNew !== passwordConfirm
    if (this.sinergiaForm.get('passwordNew').value !== this.sinergiaForm.get('passwordConfirm').value) {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.CHANGE_PASSW_ERROR_FORM.newPasswordMatch);
      this.sinergiaForm.get('passwordNew').setErrors({
        incorrect: true
      });
      this.sinergiaForm.get('passwordConfirm').setErrors({
        incorrect: true
      });
      return;
    }
    return;
  }
  /**
   * Method form navigate to Login component
   */
  goToLogin() {
    // navigate to authentication login
    this._router.navigate([_config_config__WEBPACK_IMPORTED_MODULE_1__.AUTH_LOGIN_PATH]);
  }
  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field) {
    return this.sinergiaForm.get(field).invalid;
  }
  /**
   * Metodo che inverte la variabile isRecaptchaValid ogni volta che cambia lo stato del recaptcha
   * @param {any} event
   */
  resolve(event) {
    this.isRecaptchaValid = event;
  }
  static {
    this.ɵfac = function SinergiaWidgetChangePasswordComponent_Factory(t) {
      return new (t || SinergiaWidgetChangePasswordComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_14__.Router), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaFormValidationService), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaAuthenticationHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_8__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_15__.MatDialog), _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdirectiveInject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_9__.SinergiaService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵdefineComponent"]({
      type: SinergiaWidgetChangePasswordComponent,
      selectors: [["sinergia-widget-change-password"]],
      decls: 31,
      vars: 25,
      consts: [[1, "container-fluid", "zs-align-items--center-o-v", "overflow-y-hidden"], [1, "row"], [1, "col-12"], [1, "px-3"], [1, "doc-login__heading"], ["class", "doc-change-password__rules", 4, "ngIf"], ["id", "sinergiaForm", "autocomplete", "off", 3, "formGroup", 4, "ngIf"], [1, "row", "mb-3"], [1, "col-12", "zs-text-color--carbongray", "text-start"], ["color", "primary", 1, "sinergia-custom__mat-checkbox", 3, "change", "ngModel"], [3, "resolved"], [1, "col-12", "text-center"], ["type", "button", "mat-flat-button", "", "color", "primary", 1, "sinergia__color--white", "text-uppercase", "zs-letter-spacing--05", 3, "click", "disabled", "matTooltip", "tabindex"], ["mat-button", "", "href", "javascript:void(0)", 1, "zs-letter-spacing--05", "text-uppercase", 3, "click", "matTooltip", "tabindex"], [4, "ngIf"], [1, "doc-change-password__rules"], ["id", "sinergiaForm", "autocomplete", "off", 3, "formGroup"], ["tabindex", "1", 3, "language", "formCtl", "config", "attributes"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay", "zs-zindex__1010"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaWidgetChangePasswordComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "div", 3)(4, "div", 4)(5, "h1");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtext"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](7, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtemplate"](8, SinergiaWidgetChangePasswordComponent_p_8_Template, 2, 1, "p", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtemplate"](9, SinergiaWidgetChangePasswordComponent_form_9_Template, 4, 13, "form", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](10, "div", 7)(11, "div", 8)(12, "mat-checkbox", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵlistener"]("change", function SinergiaWidgetChangePasswordComponent_Template_mat_checkbox_change_12_listener() {
            return ctx.hidePassword = !ctx.hidePassword;
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtext"](13);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](14, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](15, "div", 7)(16, "div", 2)(17, "sinergia-widget-recaptcha", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵlistener"]("resolved", function SinergiaWidgetChangePasswordComponent_Template_sinergia_widget_recaptcha_resolved_17_listener($event) {
            return ctx.resolve($event);
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](18, "div", 7)(19, "div", 11)(20, "button", 12);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](21, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵlistener"]("click", function SinergiaWidgetChangePasswordComponent_Template_button_click_20_listener() {
            return ctx.passwordChange();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtext"](22);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](23, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementStart"](24, "div", 1)(25, "div", 11)(26, "a", 13);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](27, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵlistener"]("click", function SinergiaWidgetChangePasswordComponent_Template_a_click_26_listener() {
            return ctx.goToLogin();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtext"](28);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipe"](29, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]()()()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtemplate"](30, SinergiaWidgetChangePasswordComponent_div_30_Template, 3, 1, "div", 14);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](7, 13, "sinergia-authentication.sinergia-widget-change-password.expired-password.label"));
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("ngIf", ctx.messageValidatePassword);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("ngIf", !!ctx.sinergiaForm);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("ngModel", !ctx.hidePassword);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](14, 15, "sinergia-authentication.w-change-password.view-password"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](7);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](21, 17, "sinergia-authentication.w-change-password.save.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("disabled", !ctx.isRecaptchaValid)("tabindex", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](23, 19, "sinergia-authentication.w-change-password.save"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](27, 21, "sinergia-authentication.w-change-password.cancel.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("tabindex", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵpipeBind1"](29, 23, "sinergia-authentication.w-change-password.cancel"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_12__["ɵɵproperty"]("ngIf", ctx.viewSpinner);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_16__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_17__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_17__.NgControlStatus, _angular_forms__WEBPACK_IMPORTED_MODULE_17__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_17__.NgModel, _angular_forms__WEBPACK_IMPORTED_MODULE_17__.FormGroupDirective, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatAnchor, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatButton, _angular_material_checkbox__WEBPACK_IMPORTED_MODULE_19__.MatCheckbox, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_20__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_21__.MatProgressSpinner, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_10__.SinergiaInputComponent, _sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_11__.SinergiaWidgetRecaptchaComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__.TranslatePipe],
      styles: [".doc-change-password__rules[_ngcontent-%COMP%] {\n  text-align: left;\n  line-height: 1.5;\n}\n/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbIndlYnBhY2s6Ly8uL3NyYy9hcHAvbW9kdWxlcy9zaW5lcmdpYS1hdXRoZW50aWNhdGlvbi9jb21wb25lbnRzL3NpbmVyZ2lhLXdpZGdldC1jaGFuZ2UtcGFzc3dvcmQvc2luZXJnaWEtd2lkZ2V0LWNoYW5nZS1wYXNzd29yZC5jb21wb25lbnQuc2NzcyJdLCJuYW1lcyI6W10sIm1hcHBpbmdzIjoiQUFDQTtFQUNFLGdCQUFBO0VBQ0EsZ0JBQUE7QUFBRiIsInNvdXJjZXNDb250ZW50IjpbIi8vIFJlZ29sZSBkZWxsYSBwYXNzd29yZDogdGVzdG8gbHVuZ28sIGFsbGluZWF0byBhIHNpbmlzdHJhIHNvdHRvIGlsIHRpdG9sby5cbi5kb2MtY2hhbmdlLXBhc3N3b3JkX19ydWxlcyB7XG4gIHRleHQtYWxpZ246IGxlZnQ7XG4gIGxpbmUtaGVpZ2h0OiAxLjU7XG59XG4iXSwic291cmNlUm9vdCI6IiJ9 */"]
    });
  }
}

/***/ }),

/***/ 6467:
/*!*****************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-widget-forgot-password/sinergia-widget-forgot-password.component.ts ***!
  \*****************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetForgotPasswordComponent: () => (/* binding */ SinergiaWidgetForgotPasswordComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 59225);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_1___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_1__);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! rxjs/operators */ 89475);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-form-validation.service */ 72738);
/* harmony import */ var _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../services/sinergia-authentication-http.service */ 9478);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../../services/sinergia.service */ 6414);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../../../services/sinergia-check-view-spinner-full-page.service */ 94577);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component */ 51682);
/* harmony import */ var _sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ../sinergia-widget-recaptcha/sinergia-widget-recaptcha.component */ 3259);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// consts

// ext lib
















class SinergiaWidgetForgotPasswordComponent {
  /**
   * Sinergia Login - dialog Forgot Password
   *
   * @constructor
   * @param {matDialogRef} matDialogRef
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaAuthenticationHttpService} _zAuthHttpSrv
   * @param {SinergiaService} _sinergiaSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zSpinnerSrv
   */
  constructor(matDialogRef, _zUtilitiesSrv, _zFormValidationSrv, _zAuthHttpSrv, _sinergiaSrv, zLocaleSrv, _zCheckViewSpinner) {
    this.matDialogRef = matDialogRef;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._zFormValidationSrv = _zFormValidationSrv;
    this._zAuthHttpSrv = _zAuthHttpSrv;
    this._sinergiaSrv = _sinergiaSrv;
    this.zLocaleSrv = zLocaleSrv;
    this._zCheckViewSpinner = _zCheckViewSpinner;
    // init variables
    this.subscriptionCollection = {};
    this.isRecaptchaValid = false;
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // initialize form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.FORG_PASSW_FIELDS);
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // set properties of input fields
    this.properties = (0,lodash__WEBPACK_IMPORTED_MODULE_1__.keyBy)(_config_config__WEBPACK_IMPORTED_MODULE_0__.FORG_PASSW_FIELDS, 'name');
  }
  ngOnDestroy() {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Method for close dialog forgot password
   */
  doCloseDialog() {
    this.matDialogRef.close(true);
  }
  /**
   * Method for send mail
   */
  doSendMail() {
    const fields = (0,lodash__WEBPACK_IMPORTED_MODULE_1__.keyBy)((0,lodash__WEBPACK_IMPORTED_MODULE_1__.cloneDeep)(_config_config__WEBPACK_IMPORTED_MODULE_0__.FORG_PASSW_FIELDS).map(elem => {
      elem.entityComponentFormConfig.validator = elem.entityComponentFormConfig.validator + ',email';
      return elem;
    }), 'name');
    // check required fields validity
    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, fields);
    // check form validity
    this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, fields);
    if (this.sinergiaForm.valid || !this.sinergiaForm.valid && !this.sinergiaForm.invalid) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);
      this.subscriptionCollection.setPasswordRecovery = this._zAuthHttpSrv.getPasswordRecovery(this.sinergiaForm.get('email').value).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_10__.finalize)(() => {
        // set configuration for view spinner full page
        this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
      })).subscribe(response => {
        // close dialog
        this.matDialogRef.close(true);
      });
    }
  }
  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field) {
    return this.sinergiaForm.get(field).invalid;
  }
  /**
   * Metodo che inverte la variabile isRecaptchaValid ogni volta che cambia lo stato del recaptcha
   * @param {any} event
   */
  resolve(event) {
    this.isRecaptchaValid = event;
  }
  /**
   * Disable submit button
   * @return boolean
   */
  isResolved() {
    return !this.isRecaptchaValid;
  }
  static {
    this.ɵfac = function SinergiaWidgetForgotPasswordComponent_Factory(t) {
      return new (t || SinergiaWidgetForgotPasswordComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_12__.MatDialogRef), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaFormValidationService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaAuthenticationHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaCheckViewSpinnerFullPageService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdefineComponent"]({
      type: SinergiaWidgetForgotPasswordComponent,
      selectors: [["sinergia-widget-forgot-password"]],
      decls: 19,
      vars: 21,
      consts: [[1, "d-flex", "align-items-center", "mt-4", "mb-2", "mx-4"], [1, "zs-font-size--16", "zs-font-weight--500", "mb-0"], [1, "px-4", "py-3"], ["autocomplete", "off", 3, "formGroup"], ["tabindex", "1", 3, "language", "formCtl", "config", "attributes"], [1, "row", "pt-3"], [1, "col-12", "d-flex", "justify-content-center"], ["tabindex", "1", 3, "resolved"], ["mat-dialog-actions", "", 1, "float-end", "p-2", "mb-0"], ["tabindex", "1", "type", "button", "mat-stroked-button", "", "color", "primary", 1, "text-uppercase", "zs-letter-spacing--05", 3, "click", "matTooltip"], ["tabindex", "1", "type", "button", "mat-flat-button", "", "color", "primary", 1, "text-uppercase", "zs-letter-spacing--05", "me-2", 3, "click", "disabled", "matTooltip"]],
      template: function SinergiaWidgetForgotPasswordComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 0)(1, "h2", 1);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](3, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](4, "div", 2)(5, "form", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](6, "sinergia-input", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](7, "div", 5)(8, "div", 6)(9, "sinergia-widget-recaptcha", 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("resolved", function SinergiaWidgetForgotPasswordComponent_Template_sinergia_widget_recaptcha_resolved_9_listener($event) {
            return ctx.resolve($event);
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](10, "div", 8)(11, "button", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](12, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaWidgetForgotPasswordComponent_Template_button_click_11_listener() {
            return ctx.doCloseDialog();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](13);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](14, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](15, "button", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](16, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaWidgetForgotPasswordComponent_Template_button_click_15_listener() {
            return ctx.doSendMail();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](17);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](18, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](3, 11, "sinergia-authentication.w-forgot-password.title"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("formGroup", ctx.sinergiaForm);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("language", ctx.language)("formCtl", ctx.sinergiaForm.get("email"))("config", ctx.properties.email)("attributes", null);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](5);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](12, 13, "sinergia-authentication.w-forgot-password.cancel.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](14, 15, "sinergia-authentication.w-forgot-password.cancel"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](16, 17, "sinergia-authentication.w-forgot-password.send.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("disabled", ctx.isResolved());
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](18, 19, "sinergia-authentication.w-forgot-password.send"), " ");
        }
      },
      dependencies: [_angular_forms__WEBPACK_IMPORTED_MODULE_13__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_13__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_13__.FormGroupDirective, _angular_material_button__WEBPACK_IMPORTED_MODULE_14__.MatButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_15__.MatTooltip, _angular_material_dialog__WEBPACK_IMPORTED_MODULE_12__.MatDialogActions, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_8__.SinergiaInputComponent, _sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_9__.SinergiaWidgetRecaptchaComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_16__.TranslatePipe],
      styles: [".sinergia-widget-forgot-password__title[_ngcontent-%COMP%] {\n  height: 64px;\n  padding-left: 24px;\n  padding-right: 8px;\n  margin-bottom: 0;\n}\n\n.sinergia-widget-forgot-password__content[_ngcontent-%COMP%] {\n  margin: 0;\n  padding: 16px 24px 20px 24px;\n}\n/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbIndlYnBhY2s6Ly8uL3NyYy9hcHAvbW9kdWxlcy9zaW5lcmdpYS1hdXRoZW50aWNhdGlvbi9jb21wb25lbnRzL3NpbmVyZ2lhLXdpZGdldC1mb3Jnb3QtcGFzc3dvcmQvc2luZXJnaWEtd2lkZ2V0LWZvcmdvdC1wYXNzd29yZC5jb21wb25lbnQuc2NzcyJdLCJuYW1lcyI6W10sIm1hcHBpbmdzIjoiQUFDQTtFQUNFLFlBQUE7RUFDQSxrQkFBQTtFQUNBLGtCQUFBO0VBQ0EsZ0JBQUE7QUFBRjs7QUFJQTtFQUNFLFNBQUE7RUFDQSw0QkFBQTtBQURGIiwic291cmNlc0NvbnRlbnQiOlsiLy8gc2V0IGNsYXNzIGZvciBtYXQtZGlhbG9nLXRpdGxlXG4uc2luZXJnaWEtd2lkZ2V0LWZvcmdvdC1wYXNzd29yZF9fdGl0bGUge1xuICBoZWlnaHQ6IDY0cHg7XG4gIHBhZGRpbmctbGVmdDogMjRweDtcbiAgcGFkZGluZy1yaWdodDogOHB4O1xuICBtYXJnaW4tYm90dG9tOiAwO1xufVxuXG4vLyBzZXQgY2xhc3MgZm9yIG1hdC1kaWFsb2ctY29udGVudFxuLnNpbmVyZ2lhLXdpZGdldC1mb3Jnb3QtcGFzc3dvcmRfX2NvbnRlbnQge1xuICBtYXJnaW46IDA7XG4gIHBhZGRpbmc6IDE2cHggMjRweCAyMHB4IDI0cHg7XG59XG4iXSwic291cmNlUm9vdCI6IiJ9 */"]
    });
  }
}

/***/ }),

/***/ 3355:
/*!*********************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-widget-login/sinergia-widget-login.component.ts ***!
  \*********************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetLoginComponent: () => (/* binding */ SinergiaWidgetLoginComponent)
/* harmony export */ });
/* harmony import */ var _sinergia_widget_forgot_password_sinergia_widget_forgot_password_component__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../sinergia-widget-forgot-password/sinergia-widget-forgot-password.component */ 6467);
/* harmony import */ var _sinergia_common_components_sinergia_confirm_dialog_sinergia_widget_confirm_dialog_component__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component */ 77505);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../config/config */ 59225);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_5___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_5__);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../services/sinergia-authentication-http.service */ 9478);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_17__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ../../../../services/sinergia-check-view-spinner-full-page.service */ 94577);
/* harmony import */ var _sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-form-validation.service */ 72738);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! ../../../../services/sinergia.service */ 6414);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_18__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_19__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_20__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_21__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_checkbox_sinergia_checkbox_component__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-checkbox/sinergia-checkbox.component */ 50142);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component */ 51682);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// components


// consts



// ext lib


















function SinergiaWidgetLoginComponent_div_23_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](0, "div", 1)(1, "div", 10)(2, "a", 13);
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](3, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵlistener"]("click", function SinergiaWidgetLoginComponent_div_23_Template_a_click_2_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵresetView"](ctx_r1.doViewForgotPassword());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtext"](4);
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](5, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]()()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](3, 3, "sinergia-authentication.w-login.forgot-password.tooltip"));
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("tabindex", 4);
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](5, 5, "sinergia-authentication.w-login.forgot-password"), " ");
  }
}
class SinergiaWidgetLoginComponent {
  /**
   * Sinergia Login component
   * @constructor
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaAuthenticationHttpService} zAuthHttpSrv
   * @param {MatDialog} matDialog
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaService} _zSrv
   */
  constructor(_router, _zStoreSrv, zAuthHttpSrv, matDialog, zLocaleSrv, _zUtilitiesSrv, _zCheckViewSpinner, _zFormValidationSrv, _zSrv) {
    this._router = _router;
    this._zStoreSrv = _zStoreSrv;
    this.zAuthHttpSrv = zAuthHttpSrv;
    this.matDialog = matDialog;
    this.zLocaleSrv = zLocaleSrv;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._zCheckViewSpinner = _zCheckViewSpinner;
    this._zFormValidationSrv = _zFormValidationSrv;
    this._zSrv = _zSrv;
    // init variables
    this.subscriptionCollection = {};
    this.language = this.zLocaleSrv.getCurrentLanguage();
    this.viewResetPassword = this._zSrv.getViewResetPassword();
    // initialize form
    this.initializeForm();
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    if (localStorage.getItem('email')) {
      this.sinergiaForm.patchValue({
        email: localStorage.getItem('email'),
        rememberMe: true
      });
    }
    // set properties of input and checkbox fields
    this.properties = (0,lodash__WEBPACK_IMPORTED_MODULE_5__.keyBy)(_config_config__WEBPACK_IMPORTED_MODULE_3__.AUTH_FIELDS, 'name');
  }
  ngOnDestroy() {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Method for initialize Form
   */
  initializeForm() {
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_3__.AUTH_FIELDS);
  }
  /**
   * Method for logIn
   */
  doSignin() {
    // set/remove email in localStorage
    if (this.sinergiaForm.value.rememberMe) {
      localStorage.setItem('email', this.sinergiaForm.value.email);
    } else {
      localStorage.removeItem('email');
    }
    // check validity of fields
    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, this.properties);
    if (this.sinergiaForm.valid || !this.sinergiaForm.valid && !this.sinergiaForm.invalid) {
      // set configuration for view spinner full page
      this._zCheckViewSpinner.setViewSpinnerFullPage$(true);
      // create payload to sent for login
      const authData = {
        language: this.zLocaleSrv.getCurrentLanguage(),
        username: this.sinergiaForm.value.email,
        password: this.sinergiaForm.value.password
      };
      this.zAuthHttpSrv.getLogin(authData).subscribe(response => {
        // save token in the store
        const token = 'Bearer ' + response.data;
        const refreshToken = response.refreshToken;
        // save tokens into store
        this._zStoreSrv.setAuth('access_token', token);
        if (refreshToken) {
          this._zStoreSrv.setAuth('refresh_token', refreshToken);
        }
        // save in store language
        this._zStoreSrv.setClientConfig('locale', this.zLocaleSrv.getCurrentLocale());
        // set configuration for view spinner full page
        this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
        // goto item if have item id (navigation by external link)
        let itemID = this._zStoreSrv.getItemState('id');
        if (!!itemID) {
          this._zStoreSrv.setCurrentStateProperty('activePath', _config_config__WEBPACK_IMPORTED_MODULE_2__.ITEM_PATH);
          // goto sinergia-client home
          this._router.navigate([_config_config__WEBPACK_IMPORTED_MODULE_2__.ROOT_PATH]);
        } else {
          // goto sinergia-client home
          this._router.navigate([_config_config__WEBPACK_IMPORTED_MODULE_2__.ROOT_PATH]);
        }
      }, err => {
        // l'errore arriva normalizzato dal servizio: `code` è sempre valorizzato.
        // Per gli altri codici (es. 401 credenziali errate) lo snackbar è già stato
        // mostrato dal servizio e l'utente resta sul form di login.
        // error code 409 open dialog for confirm  new authentication: User authenticated in another Client!
        if (err?.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_4__.ERROR_CODE.code409) {
          this.openConfirmNewAuthentication(authData);
        }
        // error code 403 go to change password for expired password
        if (err?.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_4__.ERROR_CODE.code403) {
          let user = {};
          user.emailAddress = this.sinergiaForm.value.email;
          // save token in the store
          this._zStoreSrv.setAuth('user', user);
          this._router.navigate([_config_config__WEBPACK_IMPORTED_MODULE_2__.AUTH_CHANGE_PASSW_PATH]);
        }
        // set configuration for view spinner full page
        this._zCheckViewSpinner.setViewSpinnerFullPage$(false);
      });
    }
  }
  /**
   * Method for open dialog Confirm New Authentication
   * @param {any} authData
   */
  openConfirmNewAuthentication(authData) {
    const config = _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_4__.Z_CONFIRM_DIALOG_CONFIG;
    config.data = {
      title: 'sinergia-authentication.confim-new-login.title',
      message: 'sinergia-authentication.confim-new-login.message',
      labelButtonConfim: null,
      styleButtonConfim: 'zs-bg-darkblue'
    };
    const confirmDialogRef = this.matDialog.open(_sinergia_common_components_sinergia_confirm_dialog_sinergia_widget_confirm_dialog_component__WEBPACK_IMPORTED_MODULE_1__.SinergiaWidgetConfirmDialogComponent, config);
    confirmDialogRef.afterClosed().subscribe(result => {
      if (!!result) {
        // logout old session
        this.subscriptionCollection.getlogout = this.zAuthHttpSrv.getLogout(authData).subscribe(response => {
          // new authentication
          this.doSignin();
        });
      }
    });
  }
  /**
   * Method for open forgot password dialog
   */
  doViewForgotPassword() {
    const forgotPasswordDialogRef = this.matDialog.open(_sinergia_widget_forgot_password_sinergia_widget_forgot_password_component__WEBPACK_IMPORTED_MODULE_0__.SinergiaWidgetForgotPasswordComponent, _config_config__WEBPACK_IMPORTED_MODULE_3__.Z_FORGOT_PASSWORD_DIALOG_CONFIG);
  }
  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return {boolean}
   */
  isInvalid(field) {
    return this.sinergiaForm.get(field).invalid;
  }
  static {
    this.ɵfac = function SinergiaWidgetLoginComponent_Factory(t) {
      return new (t || SinergiaWidgetLoginComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_16__.Router), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaAuthenticationHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_17__.MatDialog), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_8__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_9__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_10__.SinergiaCheckViewSpinnerFullPageService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_11__.SinergiaFormValidationService), _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdirectiveInject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_12__.SinergiaService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵdefineComponent"]({
      type: SinergiaWidgetLoginComponent,
      selectors: [["sinergia-widget-login"]],
      decls: 24,
      vars: 27,
      consts: [[1, "container-fluid", "zs-align-items--center-o-v", "overflow-y-hidden"], [1, "row"], [1, "col-12"], [1, "px-3"], [1, "doc-login__heading"], ["id", "sinergiaForm", "autocomplete", "off", 3, "formGroup"], ["tabindex", "1", 3, "keyup.enter", "language", "formCtl", "config", "attributes"], [1, "row", "mb-4"], [1, "col-12", "zs-text-color--carbongray", "text-start"], [1, "row", "mb-3"], [1, "col-12", "text-center"], ["type", "button", "color", "primary", "mat-flat-button", "", 1, "sinergia__color--white", "text-uppercase", "zs-letter-spacing--05", 3, "click", "tabindex", "matTooltip"], ["class", "row", 4, "ngIf"], ["mat-button", "", "href", "javascript:void(0)", 1, "zs-text-color--electricblue", "zs-letter-spacing--05", "text-uppercase", 3, "click", "tabindex", "matTooltip"]],
      template: function SinergiaWidgetLoginComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "div", 3)(4, "div", 4)(5, "h1");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtext"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](7, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](8, "p");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtext"](9);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](10, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](11, "form", 5)(12, "sinergia-input", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵlistener"]("keyup.enter", function SinergiaWidgetLoginComponent_Template_sinergia_input_keyup_enter_12_listener() {
            return ctx.doSignin();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](13, "sinergia-input", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵlistener"]("keyup.enter", function SinergiaWidgetLoginComponent_Template_sinergia_input_keyup_enter_13_listener() {
            return ctx.doSignin();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](14, "div", 7)(15, "div", 8)(16, "sinergia-checkbox", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵlistener"]("keyup.enter", function SinergiaWidgetLoginComponent_Template_sinergia_checkbox_keyup_enter_16_listener() {
            return ctx.doSignin();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementStart"](17, "div", 9)(18, "div", 10)(19, "button", 11);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](20, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵlistener"]("click", function SinergiaWidgetLoginComponent_Template_button_click_19_listener() {
            return ctx.doSignin();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtext"](21);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipe"](22, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtemplate"](23, SinergiaWidgetLoginComponent_div_23_Template, 6, 7, "div", 12);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵelementEnd"]()()()()();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](7, 19, "sinergia-authentication.doc.welcome.title"));
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](10, 21, "sinergia-authentication.doc.welcome.hint"));
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("formGroup", ctx.sinergiaForm);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("language", ctx.language)("formCtl", ctx.sinergiaForm.get("email"))("config", ctx.properties.email)("attributes", null);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("language", ctx.language)("formCtl", ctx.sinergiaForm.get("password"))("config", ctx.properties.password)("attributes", ctx.properties.password);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("language", ctx.language)("formCtl", ctx.sinergiaForm.get("rememberMe"))("config", ctx.properties.rememberMe)("attributes", null);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](20, 23, "sinergia-authentication.w-login.login.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("tabindex", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵpipeBind1"](22, 25, "sinergia-authentication.w-login.login"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_15__["ɵɵproperty"]("ngIf", ctx.viewResetPassword);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_18__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_19__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_19__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_19__.FormGroupDirective, _angular_material_button__WEBPACK_IMPORTED_MODULE_20__.MatAnchor, _angular_material_button__WEBPACK_IMPORTED_MODULE_20__.MatButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_21__.MatTooltip, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_checkbox_sinergia_checkbox_component__WEBPACK_IMPORTED_MODULE_13__.SinergiaCheckboxComponent, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_14__.SinergiaInputComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 3259:
/*!*****************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-widget-recaptcha/sinergia-widget-recaptcha.component.ts ***!
  \*****************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetRecaptchaComponent: () => (/* binding */ SinergiaWidgetRecaptchaComponent)
/* harmony export */ });
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../../services/sinergia.service */ 6414);
/* harmony import */ var ng_recaptcha__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ng-recaptcha */ 65981);




class SinergiaWidgetRecaptchaComponent {
  /**
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(_sinergiaSvr) {
    this._sinergiaSvr = _sinergiaSvr;
    /**
     * Variabile EventEmitter che passa al padre l'esito delle verifica della reCAPTCHA
     */
    this.resolved = new _angular_core__WEBPACK_IMPORTED_MODULE_1__.EventEmitter();
    this.siteKey = this._sinergiaSvr.getBuildCongif().siteKey;
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {}
  ngOnChanges() {}
  // ngOnDestroy(): void {
  //   // effettuare .unsubscribe
  // }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Metodo che imette verso padre l'esito della reCAPTCHA
   * @param {string} captchaResponse
   */
  resolve(captchaResponse) {
    this.resolved.emit(captchaResponse);
  }
  static {
    this.ɵfac = function SinergiaWidgetRecaptchaComponent_Factory(t) {
      return new (t || SinergiaWidgetRecaptchaComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵdirectiveInject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_0__.SinergiaService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵdefineComponent"]({
      type: SinergiaWidgetRecaptchaComponent,
      selectors: [["sinergia-widget-recaptcha"]],
      outputs: {
        resolved: "resolved"
      },
      features: [_angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵNgOnChangesFeature"]],
      decls: 1,
      vars: 1,
      consts: [[3, "resolved", "siteKey"]],
      template: function SinergiaWidgetRecaptchaComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵelementStart"](0, "re-captcha", 0);
          _angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵlistener"]("resolved", function SinergiaWidgetRecaptchaComponent_Template_re_captcha_resolved_0_listener($event) {
            return ctx.resolve($event);
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_1__["ɵɵproperty"]("siteKey", ctx.siteKey);
        }
      },
      dependencies: [ng_recaptcha__WEBPACK_IMPORTED_MODULE_2__.RecaptchaComponent],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 17091:
/*!*************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/components/sinergia-widget-welcome/sinergia-widget-welcome.component.ts ***!
  \*************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetWelcomeComponent: () => (/* binding */ SinergiaWidgetWelcomeComponent)
/* harmony export */ });
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! @angular/core */ 37580);

class SinergiaWidgetWelcomeComponent {
  constructor() {}
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {}
  static {
    this.ɵfac = function SinergiaWidgetWelcomeComponent_Factory(t) {
      return new (t || SinergiaWidgetWelcomeComponent)();
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineComponent"]({
      type: SinergiaWidgetWelcomeComponent,
      selectors: [["sinergia-widget-welcome"]],
      decls: 5,
      vars: 0,
      consts: [[1, "sinergia-welcome__background", "img-fluid"], [1, "row", "p-0", "m-0"], [1, "col-10", "mx-auto", "sinergia-container__welcome-content"], ["src", "assets/images/sinergia-welcome-title.png", "alt", "Ambienti intelligenti", 1, "sinergia-image__welcome-logo"], [1, "col-12", "text-center", "zs-bg-granite"]],
      template: function SinergiaWidgetWelcomeComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2);
          _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵelement"](3, "img", 3)(4, "div", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵelementEnd"]()()();
        }
      },
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 59225:
/*!******************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/config/config.ts ***!
  \******************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   AUTH_FIELDS: () => (/* binding */ AUTH_FIELDS),
/* harmony export */   CHANGE_PASSW_ERROR_FORM: () => (/* binding */ CHANGE_PASSW_ERROR_FORM),
/* harmony export */   CHANGE_PASSW_FIELDS: () => (/* binding */ CHANGE_PASSW_FIELDS),
/* harmony export */   CHANGE_PASSW_SYSTEM_ERROR: () => (/* binding */ CHANGE_PASSW_SYSTEM_ERROR),
/* harmony export */   FORG_PASSW_FIELDS: () => (/* binding */ FORG_PASSW_FIELDS),
/* harmony export */   RESET_PASSW_MESSAGE: () => (/* binding */ RESET_PASSW_MESSAGE),
/* harmony export */   Z_FORGOT_PASSWORD_DIALOG_CONFIG: () => (/* binding */ Z_FORGOT_PASSWORD_DIALOG_CONFIG)
/* harmony export */ });
// configuration for forgot password dialog
const Z_FORGOT_PASSWORD_DIALOG_CONFIG = {
  id: 'zw-forgot-password',
  panelClass: 'sinergia-widget-forgot-password__container',
  hasBackdrop: true,
  backdropClass: 'cdk-overlay-transparent-backdrop',
  ariaLabel: 'ForgotPassword',
  disableClose: false,
  autoFocus: false
};
// configuration for authenticationForm
const AUTH_FIELDS = [{
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    validator: 'required',
    placeholderMultilingual: {
      it: 'Username',
      en: 'Username'
    }
  },
  name: 'email',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Username *',
    en: 'Username *'
  }
}, {
  entityComponentWidget: {
    type: 'text'
  },
  entityComponentFormConfig: {
    validator: 'required',
    placeholderMultilingual: {
      it: 'Password',
      en: 'Password'
    }
  },
  name: 'password',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Password *',
    en: 'Password *'
  },
  inputType: 'password'
}, {
  entityComponentWidget: {
    type: 'checkbox'
  },
  entityComponentFormConfig: {
    validator: null,
    labelMultilingual: {
      it: 'Remember me',
      en: 'Remember me'
    }
  },
  name: 'rememberMe',
  permissions: {
    writable: true
  },
  inputType: 'checkbox'
}];
// configuration for forgotPasswordForm
const FORG_PASSW_FIELDS = [{
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    validator: 'required',
    placeholderMultilingual: {
      it: 'Password',
      en: 'Password'
    }
  },
  name: 'email',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Indirizzo email',
    en: 'Email address'
  }
}];
// configuration for changePasswordForm
const CHANGE_PASSW_FIELDS = [{
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    type: 'string',
    validator: 'required',
    placeholderMultilingual: {
      it: 'Vecchia Password',
      en: 'Old Password'
    }
  },
  name: 'passwordOld',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Vecchia Password *',
    en: 'Old Password *'
  },
  inputType: 'password'
}, {
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    type: 'string',
    validator: 'required',
    placeholderMultilingual: {
      it: 'Nuova Password',
      en: 'New Password'
    }
  },
  name: 'passwordNew',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Nuova Password *',
    en: 'New Password *'
  },
  inputType: 'password'
}, {
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    type: 'string',
    validator: 'required',
    placeholderMultilingual: {
      it: 'Conferma Password',
      en: 'Confirm Password'
    }
  },
  name: 'passwordConfirm',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Conferma Password *',
    en: 'Confirm Password *'
  },
  inputType: 'password'
}];
// Message error for change password Form
const CHANGE_PASSW_ERROR_FORM = {
  requiredField: {
    it: 'Campo obbligatorio',
    en: 'Required field'
  },
  newPasswordMatch: {
    it: 'Le password devono coincidere',
    en: 'Passwords must match'
  }
};
// Message for system error in change password
const CHANGE_PASSW_SYSTEM_ERROR = {
  it: 'Errore, si prega di contattare l\'amministratore di sistema',
  en: 'Error, please contact system administrator'
};
// Message to view for reset password.
const RESET_PASSW_MESSAGE = {
  it: 'Reset password in corso',
  en: 'Reset password in progress'
};

/***/ }),

/***/ 99755:
/*!*************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/containers/sinergia-authentication/sinergia-authentication.component.ts ***!
  \*************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaAuthenticationComponent: () => (/* binding */ SinergiaAuthenticationComponent)
/* harmony export */ });
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var _config_logo__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../../config/logo */ 45910);
/* harmony import */ var _environment_environment_token__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../../../environment/environment.token */ 5898);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _angular_material_core__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/material/core */ 74646);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _sinergia_common_services_sinergia_common_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-common.service */ 55157);
/* harmony import */ var _services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../../../services/sinergia-check-view-spinner-full-page.service */ 94577);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_material_icon__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/icon */ 93840);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @ngx-translate/core */ 597);

// consts

















function SinergiaAuthenticationComponent_button_26_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "button", 17);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵlistener"]("click", function SinergiaAuthenticationComponent_button_26_Template_button_click_0_listener() {
      const lang_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵrestoreView"](_r1).$implicit;
      const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵresetView"](ctx_r2.changeLanguage(lang_r2.id));
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelement"](1, "img", 18);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const lang_r2 = ctx.$implicit;
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpropertyInterpolate"]("src", lang_r2.image, _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵsanitizeUrl"]);
  }
}
function SinergiaAuthenticationComponent_div_42_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "div")(1, "div", 19);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelement"](2, "mat-progress-spinner", 20);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaAuthenticationComponent {
  /**
   * Authentication module container
   * @constructor
   * @param {Router} _router - Angular Router
   * @param {ActivatedRoute} _activatedRoute - Angular ActivatedRoute
   * @param {DateAdapter<Date>} _adapter - Angular Material date adapter
   * @param {SinergiaLocaleService} _zLocaleServ - Translate service of Sinergia app
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaCommonService} _zCommonSrv  - Common service
   * @param {SinergiaCheckViewSpinnerFullPageService} _zCheckViewSpinner  - Check view spinner full page
   */
  constructor(_router, _activatedRoute, _adapter, _zLocaleServ, _zStoreSrv, _zCommonSrv, _zCheckViewSpinner) {
    this._router = _router;
    this._activatedRoute = _activatedRoute;
    this._adapter = _adapter;
    this._zLocaleServ = _zLocaleServ;
    this._zStoreSrv = _zStoreSrv;
    this._zCommonSrv = _zCommonSrv;
    this._zCheckViewSpinner = _zCheckViewSpinner;
    this.languages = _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_3__.CONFIGURATION_LANGUAGE;
    this.appVersion = _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_CLIENT_UI_VERSION;
    // logo della login: chiave LOGO_LOGIN di environment.json
    this.logo = new _config_logo__WEBPACK_IMPORTED_MODULE_1__.ConfiguredLogo((0,_angular_core__WEBPACK_IMPORTED_MODULE_8__.inject)(_environment_environment_token__WEBPACK_IMPORTED_MODULE_2__.ENV), 'LOGO_LOGIN');
    // init var
    this.subscriptionCollection = {};
    this.viewSpinner = false;
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // sottoscrizione per visualizzazione dello spinner di caricamento full page
    this.subscriptionCollection.getViewSpinner = this._zCheckViewSpinner.getViewSpinnerFullPage$().subscribe(spinner => {
      this.viewSpinner = spinner;
    });
    let keySession = this._zStoreSrv.getAuth('keySession');
    // set key session in store
    if (!keySession) {
      // generate key session
      keySession = this._zCommonSrv.generateKeySession();
      this._zStoreSrv.setAuth('keySession', keySession);
    }
  }
  ngOnDestroy() {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Change language
   * @param {string} lang - linguage to set
   */
  changeLanguage(lang) {
    this._zLocaleServ.setLocale(lang);
    const currentLang = lang.substr(0, 2);
    this._adapter.setLocale(currentLang);
  }
  /**
   * Open in _blanck privacy-policy page of CSA S.c.p.a.
   */
  doViewPrivacy() {
    window.open('https://www.csadocuments.com/privacy-policy/', '_blank');
  }
  static {
    this.ɵfac = function SinergiaAuthenticationComponent_Factory(t) {
      return new (t || SinergiaAuthenticationComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_9__.Router), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_9__.ActivatedRoute), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_angular_material_core__WEBPACK_IMPORTED_MODULE_10__.DateAdapter), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_common_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaCommonService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_check_view_spinner_full_page_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaCheckViewSpinnerFullPageService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdefineComponent"]({
      type: SinergiaAuthenticationComponent,
      selectors: [["sinergia-authentication"]],
      decls: 43,
      vars: 31,
      consts: [[1, "doc-login", "vh-100", "position-relative"], [1, "doc-login__brand"], [1, "doc-login__brand-in"], ["alt", "Eutalia", 1, "doc-login__logo", 3, "error", "src"], [1, "doc-login__brand-text"], [1, "doc-login__lead"], [1, "doc-login__form"], [1, "doc-login__form-in"], [1, "zs-scrollbar", "overflow-x-hidden"], [1, "doc-login__langs"], ["role", "button", "mat-button", "", "class", "zs-size--48", 3, "click", 4, "ngFor", "ngForOf"], [1, "doc-login__footer"], [1, "d-flex", "justify-content-center", "align-items-center"], ["role", "button", "mat-icon-button", "", 3, "click"], ["color", "primary", 3, "matTooltip"], [1, "doc-login__version"], [4, "ngIf"], ["role", "button", "mat-button", "", 1, "zs-size--48", 3, "click"], ["alt", "", 1, "sinergia-image__medium", 3, "src"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay", "zs-zindex__1010"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaAuthenticationComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "div", 0)(1, "aside", 1)(2, "div", 2)(3, "img", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵlistener"]("error", function SinergiaAuthenticationComponent_Template_img_error_3_listener() {
            return ctx.logo.useFallback();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](4, "div", 4)(5, "h2");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](7, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](8, "p", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](9);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](10, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](11, "ul")(12, "li");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](13);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](14, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](15, "li");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](16);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](17, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](18, "li");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](19);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](20, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](21, "main", 6)(22, "div", 7)(23, "div", 8);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelement"](24, "router-outlet");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](25, "div", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtemplate"](26, SinergiaAuthenticationComponent_button_26_Template, 2, 1, "button", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](27, "div", 11)(28, "div", 12)(29, "span");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](30);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](31, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](32, "button", 13);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵlistener"]("click", function SinergiaAuthenticationComponent_Template_button_click_32_listener() {
            return ctx.doViewPrivacy();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](33, "mat-icon", 14);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](34, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](35, "policy");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](36, "div");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](37);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](38, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](39, "div", 15);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](40);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](41, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtemplate"](42, SinergiaAuthenticationComponent_div_42_Template, 3, 1, "div", 16);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("src", ctx.logo.src, _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵsanitizeUrl"]);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](7, 13, "sinergia-authentication.doc.brand.title"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](10, 15, "sinergia-authentication.doc.brand.subtitle"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](14, 17, "sinergia-authentication.doc.brand.point.1"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](17, 19, "sinergia-authentication.doc.brand.point.2"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](20, 21, "sinergia-authentication.doc.brand.point.3"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](7);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("ngForOf", ctx.languages);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](31, 23, "sinergia-authentication.copyright.1"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](34, 25, "sinergia-authentication.policy-privacy.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](38, 27, "sinergia-authentication.copyright.2"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate2"]("", _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](41, 29, "sinergia-authentication.version"), "", ctx.appVersion, "");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("ngIf", ctx.viewSpinner);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_11__.NgForOf, _angular_common__WEBPACK_IMPORTED_MODULE_11__.NgIf, _angular_router__WEBPACK_IMPORTED_MODULE_9__.RouterOutlet, _angular_material_icon__WEBPACK_IMPORTED_MODULE_12__.MatIcon, _angular_material_button__WEBPACK_IMPORTED_MODULE_13__.MatButton, _angular_material_button__WEBPACK_IMPORTED_MODULE_13__.MatIconButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_14__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_15__.MatProgressSpinner, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_16__.TranslatePipe],
      styles: [".doc-login[_ngcontent-%COMP%] {\n  display: flex;\n  font-family: \"Inter\", \"Segoe UI\", system-ui, -apple-system, sans-serif;\n  color: #1f2937;\n}\n.doc-login__brand[_ngcontent-%COMP%] {\n  flex: 0 0 46%;\n  display: flex;\n  align-items: center;\n  justify-content: center;\n  padding: 48px 56px;\n  background: linear-gradient(160deg, #ffffff 0%, #f4f7fa 55%, #e8f1fa 100%);\n  border-right: 1px solid #e5e7eb;\n  position: relative;\n  overflow: hidden;\n}\n.doc-login__brand[_ngcontent-%COMP%]::after {\n  content: \"\";\n  position: absolute;\n  top: 0;\n  bottom: 0;\n  right: -1px;\n  width: 4px;\n  background: linear-gradient(180deg, #c99700, #005aa9);\n}\n.doc-login__brand-in[_ngcontent-%COMP%] {\n  width: 100%;\n  max-width: 460px;\n}\n.doc-login__logo[_ngcontent-%COMP%] {\n  display: block;\n  width: 280px;\n  max-width: 100%;\n  height: auto;\n  margin-bottom: 56px;\n}\n.doc-login__brand-text[_ngcontent-%COMP%]   h2[_ngcontent-%COMP%] {\n  font-size: 34px;\n  font-weight: 800;\n  letter-spacing: -0.02em;\n  color: #002f87;\n  margin: 0 0 12px;\n}\n.doc-login__brand-text[_ngcontent-%COMP%]   .doc-login__lead[_ngcontent-%COMP%] {\n  font-size: 16px;\n  line-height: 1.5;\n  color: #6b7280;\n  margin: 0 0 28px;\n}\n.doc-login__brand-text[_ngcontent-%COMP%]   ul[_ngcontent-%COMP%] {\n  list-style: none;\n  margin: 0;\n  padding: 0;\n  display: flex;\n  flex-direction: column;\n  gap: 12px;\n}\n.doc-login__brand-text[_ngcontent-%COMP%]   li[_ngcontent-%COMP%] {\n  position: relative;\n  padding-left: 22px;\n  font-size: 14px;\n  font-weight: 600;\n  color: #003f77;\n}\n.doc-login__brand-text[_ngcontent-%COMP%]   li[_ngcontent-%COMP%]::before {\n  content: \"\";\n  position: absolute;\n  left: 0;\n  top: 7px;\n  width: 8px;\n  height: 8px;\n  border-radius: 50%;\n  background: #c99700;\n}\n.doc-login__form[_ngcontent-%COMP%] {\n  flex: 1 1 auto;\n  display: flex;\n  align-items: center;\n  justify-content: center;\n  background: #ffffff;\n  overflow-y: auto;\n  padding: 32px 24px;\n}\n.doc-login__form-in[_ngcontent-%COMP%] {\n  width: 100%;\n  max-width: 400px;\n}\n.doc-login__langs[_ngcontent-%COMP%] {\n  display: flex;\n  justify-content: center;\n  gap: 8px;\n  margin: 20px 0 12px;\n}\n.doc-login__footer[_ngcontent-%COMP%] {\n  text-align: center;\n  font-size: 12px;\n  color: #6b7280;\n  line-height: 1.5;\n}\n.doc-login__version[_ngcontent-%COMP%] {\n  margin-top: 8px;\n  font-size: 12px;\n  color: #6b7280;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__heading {\n  margin-bottom: 24px;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__heading h1 {\n  font-size: 26px;\n  font-weight: 800;\n  letter-spacing: -0.01em;\n  color: #002f87;\n  margin: 0 0 6px;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__heading p {\n  margin: 0;\n  font-size: 14px;\n  color: #6b7280;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__form .mat-mdc-unelevated-button.mat-primary {\n  --mdc-filled-button-container-color: #003f77;\n  --mdc-filled-button-label-text-color: #fff;\n  width: 100%;\n  height: 44px;\n  border-radius: 6px;\n  font-weight: 700;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__form .mat-mdc-unelevated-button.mat-primary:hover {\n  --mdc-filled-button-container-color: #002f5c;\n}\n.doc-login[_ngcontent-%COMP%]     .doc-login__form a.mat-mdc-button {\n  color: #005aa9;\n  font-weight: 600;\n}\n@media (max-width: 900px) {\n  .doc-login[_ngcontent-%COMP%] {\n    flex-direction: column;\n    height: auto !important;\n    min-height: 100vh;\n  }\n  .doc-login__brand[_ngcontent-%COMP%] {\n    flex: none;\n    padding: 20px 24px;\n    border-right: 0;\n    border-bottom: 1px solid #e5e7eb;\n  }\n  .doc-login__brand[_ngcontent-%COMP%]::after {\n    top: auto;\n    left: 0;\n    right: 0;\n    bottom: -1px;\n    width: auto;\n    height: 4px;\n  }\n  .doc-login__logo[_ngcontent-%COMP%] {\n    width: 200px;\n    margin: 0;\n  }\n  .doc-login__brand-text[_ngcontent-%COMP%] {\n    display: none;\n  }\n  .doc-login__form[_ngcontent-%COMP%] {\n    align-items: flex-start;\n    padding-top: 32px;\n  }\n}\n/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbIndlYnBhY2s6Ly8uL3NyYy9hcHAvbW9kdWxlcy9zaW5lcmdpYS1hdXRoZW50aWNhdGlvbi9jb250YWluZXJzL3NpbmVyZ2lhLWF1dGhlbnRpY2F0aW9uL3NpbmVyZ2lhLWF1dGhlbnRpY2F0aW9uLmNvbXBvbmVudC5zY3NzIl0sIm5hbWVzIjpbXSwibWFwcGluZ3MiOiJBQVVBO0VBQ0UsYUFBQTtFQUNBLHNFQUFBO0VBQ0EsY0FORztBQUhMO0FBV0U7RUFDRSxhQUFBO0VBQ0EsYUFBQTtFQUNBLG1CQUFBO0VBQ0EsdUJBQUE7RUFDQSxrQkFBQTtFQUNBLDBFQUFBO0VBQ0EsK0JBQUE7RUFDQSxrQkFBQTtFQUNBLGdCQUFBO0FBVEo7QUFZSTtFQUNFLFdBQUE7RUFDQSxrQkFBQTtFQUNBLE1BQUE7RUFDQSxTQUFBO0VBQ0EsV0FBQTtFQUNBLFVBQUE7RUFDQSxxREFBQTtBQVZOO0FBY0U7RUFDRSxXQUFBO0VBQ0EsZ0JBQUE7QUFaSjtBQWVFO0VBQ0UsY0FBQTtFQUNBLFlBQUE7RUFDQSxlQUFBO0VBQ0EsWUFBQTtFQUNBLG1CQUFBO0FBYko7QUFpQkk7RUFDRSxlQUFBO0VBQ0EsZ0JBQUE7RUFDQSx1QkFBQTtFQUNBLGNBckRDO0VBc0RELGdCQUFBO0FBZk47QUFrQkk7RUFDRSxlQUFBO0VBQ0EsZ0JBQUE7RUFDQSxjQXZEQTtFQXdEQSxnQkFBQTtBQWhCTjtBQW1CSTtFQUNFLGdCQUFBO0VBQ0EsU0FBQTtFQUNBLFVBQUE7RUFDQSxhQUFBO0VBQ0Esc0JBQUE7RUFDQSxTQUFBO0FBakJOO0FBb0JJO0VBQ0Usa0JBQUE7RUFDQSxrQkFBQTtFQUNBLGVBQUE7RUFDQSxnQkFBQTtFQUNBLGNBL0VHO0FBNkRUO0FBb0JNO0VBQ0UsV0FBQTtFQUNBLGtCQUFBO0VBQ0EsT0FBQTtFQUNBLFFBQUE7RUFDQSxVQUFBO0VBQ0EsV0FBQTtFQUNBLGtCQUFBO0VBQ0EsbUJBdkZEO0FBcUVQO0FBdUJFO0VBQ0UsY0FBQTtFQUNBLGFBQUE7RUFDQSxtQkFBQTtFQUNBLHVCQUFBO0VBQ0EsbUJBQUE7RUFDQSxnQkFBQTtFQUNBLGtCQUFBO0FBckJKO0FBd0JFO0VBQ0UsV0FBQTtFQUNBLGdCQUFBO0FBdEJKO0FBeUJFO0VBQ0UsYUFBQTtFQUNBLHVCQUFBO0VBQ0EsUUFBQTtFQUNBLG1CQUFBO0FBdkJKO0FBMEJFO0VBQ0Usa0JBQUE7RUFDQSxlQUFBO0VBQ0EsY0FqSEU7RUFrSEYsZ0JBQUE7QUF4Qko7QUEyQkU7RUFDRSxlQUFBO0VBQ0EsZUFBQTtFQUNBLGNBeEhFO0FBK0ZOO0FBOEJJO0VBQ0UsbUJBQUE7QUE1Qk47QUE4Qk07RUFDRSxlQUFBO0VBQ0EsZ0JBQUE7RUFDQSx1QkFBQTtFQUNBLGNBeklEO0VBMElDLGVBQUE7QUE1QlI7QUErQk07RUFDRSxTQUFBO0VBQ0EsZUFBQTtFQUNBLGNBM0lGO0FBOEdOO0FBaUNJO0VBQ0UsNENBQUE7RUFDQSwwQ0FBQTtFQUNBLFdBQUE7RUFDQSxZQUFBO0VBQ0Esa0JBQUE7RUFDQSxnQkFBQTtBQS9CTjtBQWlDTTtFQUNFLDRDQUFBO0FBL0JSO0FBbUNJO0VBQ0UsY0FwS0M7RUFxS0QsZ0JBQUE7QUFqQ047QUFzQ0U7RUFqS0Y7SUFrS0ksc0JBQUE7SUFDQSx1QkFBQTtJQUNBLGlCQUFBO0VBbkNGO0VBcUNFO0lBQ0UsVUFBQTtJQUNBLGtCQUFBO0lBQ0EsZUFBQTtJQUNBLGdDQUFBO0VBbkNKO0VBcUNJO0lBQ0UsU0FBQTtJQUNBLE9BQUE7SUFDQSxRQUFBO0lBQ0EsWUFBQTtJQUNBLFdBQUE7SUFDQSxXQUFBO0VBbkNOO0VBdUNFO0lBQ0UsWUFBQTtJQUNBLFNBQUE7RUFyQ0o7RUF3Q0U7SUFDRSxhQUFBO0VBdENKO0VBeUNFO0lBQ0UsdUJBQUE7SUFDQSxpQkFBQTtFQXZDSjtBQUNGIiwic291cmNlc0NvbnRlbnQiOlsiLy8gTG9naW4gXCJEb2N1bWVudGFsZVwiOiBzY2hlcm1hdGEgZGl2aXNhLCBtYXJjaGlvIGUgdGVzdG8gYSBzaW5pc3RyYSwgZm9ybSBhIGRlc3RyYS5cbiRibHVlOiAjMDA1YWE5O1xuJGJsdWUtZDogIzAwM2Y3NztcbiRuYXZ5OiAjMDAyZjg3O1xuJGdvbGQ6ICNjOTk3MDA7XG4kYmc6ICNmNGY3ZmE7XG4kbGluZTogI2U1ZTdlYjtcbiR0eDogIzFmMjkzNztcbiR0eDI6ICM2YjcyODA7XG5cbi5kb2MtbG9naW4ge1xuICBkaXNwbGF5OiBmbGV4O1xuICBmb250LWZhbWlseTogJ0ludGVyJywgJ1NlZ29lIFVJJywgc3lzdGVtLXVpLCAtYXBwbGUtc3lzdGVtLCBzYW5zLXNlcmlmO1xuICBjb2xvcjogJHR4O1xuXG4gICZfX2JyYW5kIHtcbiAgICBmbGV4OiAwIDAgNDYlO1xuICAgIGRpc3BsYXk6IGZsZXg7XG4gICAgYWxpZ24taXRlbXM6IGNlbnRlcjtcbiAgICBqdXN0aWZ5LWNvbnRlbnQ6IGNlbnRlcjtcbiAgICBwYWRkaW5nOiA0OHB4IDU2cHg7XG4gICAgYmFja2dyb3VuZDogbGluZWFyLWdyYWRpZW50KDE2MGRlZywgI2ZmZmZmZiAwJSwgJGJnIDU1JSwgI2U4ZjFmYSAxMDAlKTtcbiAgICBib3JkZXItcmlnaHQ6IDFweCBzb2xpZCAkbGluZTtcbiAgICBwb3NpdGlvbjogcmVsYXRpdmU7XG4gICAgb3ZlcmZsb3c6IGhpZGRlbjtcblxuICAgIC8vIGZpbG8gb3JvIHN1bCBib3JkbywgcmljaGlhbW8gZGVsbCdhY2NlbnRvIGRlbCBtb2NrLXVwXG4gICAgJjo6YWZ0ZXIge1xuICAgICAgY29udGVudDogJyc7XG4gICAgICBwb3NpdGlvbjogYWJzb2x1dGU7XG4gICAgICB0b3A6IDA7XG4gICAgICBib3R0b206IDA7XG4gICAgICByaWdodDogLTFweDtcbiAgICAgIHdpZHRoOiA0cHg7XG4gICAgICBiYWNrZ3JvdW5kOiBsaW5lYXItZ3JhZGllbnQoMTgwZGVnLCAkZ29sZCwgJGJsdWUpO1xuICAgIH1cbiAgfVxuXG4gICZfX2JyYW5kLWluIHtcbiAgICB3aWR0aDogMTAwJTtcbiAgICBtYXgtd2lkdGg6IDQ2MHB4O1xuICB9XG5cbiAgJl9fbG9nbyB7XG4gICAgZGlzcGxheTogYmxvY2s7XG4gICAgd2lkdGg6IDI4MHB4O1xuICAgIG1heC13aWR0aDogMTAwJTtcbiAgICBoZWlnaHQ6IGF1dG87XG4gICAgbWFyZ2luLWJvdHRvbTogNTZweDtcbiAgfVxuXG4gICZfX2JyYW5kLXRleHQge1xuICAgIGgyIHtcbiAgICAgIGZvbnQtc2l6ZTogMzRweDtcbiAgICAgIGZvbnQtd2VpZ2h0OiA4MDA7XG4gICAgICBsZXR0ZXItc3BhY2luZzogLTAuMDJlbTtcbiAgICAgIGNvbG9yOiAkbmF2eTtcbiAgICAgIG1hcmdpbjogMCAwIDEycHg7XG4gICAgfVxuXG4gICAgLmRvYy1sb2dpbl9fbGVhZCB7XG4gICAgICBmb250LXNpemU6IDE2cHg7XG4gICAgICBsaW5lLWhlaWdodDogMS41O1xuICAgICAgY29sb3I6ICR0eDI7XG4gICAgICBtYXJnaW46IDAgMCAyOHB4O1xuICAgIH1cblxuICAgIHVsIHtcbiAgICAgIGxpc3Qtc3R5bGU6IG5vbmU7XG4gICAgICBtYXJnaW46IDA7XG4gICAgICBwYWRkaW5nOiAwO1xuICAgICAgZGlzcGxheTogZmxleDtcbiAgICAgIGZsZXgtZGlyZWN0aW9uOiBjb2x1bW47XG4gICAgICBnYXA6IDEycHg7XG4gICAgfVxuXG4gICAgbGkge1xuICAgICAgcG9zaXRpb246IHJlbGF0aXZlO1xuICAgICAgcGFkZGluZy1sZWZ0OiAyMnB4O1xuICAgICAgZm9udC1zaXplOiAxNHB4O1xuICAgICAgZm9udC13ZWlnaHQ6IDYwMDtcbiAgICAgIGNvbG9yOiAkYmx1ZS1kO1xuXG4gICAgICAmOjpiZWZvcmUge1xuICAgICAgICBjb250ZW50OiAnJztcbiAgICAgICAgcG9zaXRpb246IGFic29sdXRlO1xuICAgICAgICBsZWZ0OiAwO1xuICAgICAgICB0b3A6IDdweDtcbiAgICAgICAgd2lkdGg6IDhweDtcbiAgICAgICAgaGVpZ2h0OiA4cHg7XG4gICAgICAgIGJvcmRlci1yYWRpdXM6IDUwJTtcbiAgICAgICAgYmFja2dyb3VuZDogJGdvbGQ7XG4gICAgICB9XG4gICAgfVxuICB9XG5cbiAgJl9fZm9ybSB7XG4gICAgZmxleDogMSAxIGF1dG87XG4gICAgZGlzcGxheTogZmxleDtcbiAgICBhbGlnbi1pdGVtczogY2VudGVyO1xuICAgIGp1c3RpZnktY29udGVudDogY2VudGVyO1xuICAgIGJhY2tncm91bmQ6ICNmZmZmZmY7XG4gICAgb3ZlcmZsb3cteTogYXV0bztcbiAgICBwYWRkaW5nOiAzMnB4IDI0cHg7XG4gIH1cblxuICAmX19mb3JtLWluIHtcbiAgICB3aWR0aDogMTAwJTtcbiAgICBtYXgtd2lkdGg6IDQwMHB4O1xuICB9XG5cbiAgJl9fbGFuZ3Mge1xuICAgIGRpc3BsYXk6IGZsZXg7XG4gICAganVzdGlmeS1jb250ZW50OiBjZW50ZXI7XG4gICAgZ2FwOiA4cHg7XG4gICAgbWFyZ2luOiAyMHB4IDAgMTJweDtcbiAgfVxuXG4gICZfX2Zvb3RlciB7XG4gICAgdGV4dC1hbGlnbjogY2VudGVyO1xuICAgIGZvbnQtc2l6ZTogMTJweDtcbiAgICBjb2xvcjogJHR4MjtcbiAgICBsaW5lLWhlaWdodDogMS41O1xuICB9XG5cbiAgJl9fdmVyc2lvbiB7XG4gICAgbWFyZ2luLXRvcDogOHB4O1xuICAgIGZvbnQtc2l6ZTogMTJweDtcbiAgICBjb2xvcjogJHR4MjtcbiAgfVxuXG4gIC8vIEVsZW1lbnRpIGRlbCBmb3JtIChjb21wb25lbnRlIGxvZ2luIGUgY2FtcGkgTWF0ZXJpYWwgZmlnbGkpXG4gIDo6bmctZGVlcCB7XG4gICAgLmRvYy1sb2dpbl9faGVhZGluZyB7XG4gICAgICBtYXJnaW4tYm90dG9tOiAyNHB4O1xuXG4gICAgICBoMSB7XG4gICAgICAgIGZvbnQtc2l6ZTogMjZweDtcbiAgICAgICAgZm9udC13ZWlnaHQ6IDgwMDtcbiAgICAgICAgbGV0dGVyLXNwYWNpbmc6IC0wLjAxZW07XG4gICAgICAgIGNvbG9yOiAkbmF2eTtcbiAgICAgICAgbWFyZ2luOiAwIDAgNnB4O1xuICAgICAgfVxuXG4gICAgICBwIHtcbiAgICAgICAgbWFyZ2luOiAwO1xuICAgICAgICBmb250LXNpemU6IDE0cHg7XG4gICAgICAgIGNvbG9yOiAkdHgyO1xuICAgICAgfVxuICAgIH1cblxuICAgIC5kb2MtbG9naW5fX2Zvcm0gLm1hdC1tZGMtdW5lbGV2YXRlZC1idXR0b24ubWF0LXByaW1hcnkge1xuICAgICAgLS1tZGMtZmlsbGVkLWJ1dHRvbi1jb250YWluZXItY29sb3I6ICN7JGJsdWUtZH07XG4gICAgICAtLW1kYy1maWxsZWQtYnV0dG9uLWxhYmVsLXRleHQtY29sb3I6ICNmZmY7XG4gICAgICB3aWR0aDogMTAwJTtcbiAgICAgIGhlaWdodDogNDRweDtcbiAgICAgIGJvcmRlci1yYWRpdXM6IDZweDtcbiAgICAgIGZvbnQtd2VpZ2h0OiA3MDA7XG5cbiAgICAgICY6aG92ZXIge1xuICAgICAgICAtLW1kYy1maWxsZWQtYnV0dG9uLWNvbnRhaW5lci1jb2xvcjogIzAwMmY1YztcbiAgICAgIH1cbiAgICB9XG5cbiAgICAuZG9jLWxvZ2luX19mb3JtIGEubWF0LW1kYy1idXR0b24ge1xuICAgICAgY29sb3I6ICRibHVlO1xuICAgICAgZm9udC13ZWlnaHQ6IDYwMDtcbiAgICB9XG4gIH1cblxuICAvLyBUYWJsZXQvbW9iaWxlOiBpbCBtYXJjaGlvIGRpdmVudGEgdW5hIHRlc3RhdGFcbiAgQG1lZGlhIChtYXgtd2lkdGg6IDkwMHB4KSB7XG4gICAgZmxleC1kaXJlY3Rpb246IGNvbHVtbjtcbiAgICBoZWlnaHQ6IGF1dG8gIWltcG9ydGFudDtcbiAgICBtaW4taGVpZ2h0OiAxMDB2aDtcblxuICAgICZfX2JyYW5kIHtcbiAgICAgIGZsZXg6IG5vbmU7XG4gICAgICBwYWRkaW5nOiAyMHB4IDI0cHg7XG4gICAgICBib3JkZXItcmlnaHQ6IDA7XG4gICAgICBib3JkZXItYm90dG9tOiAxcHggc29saWQgJGxpbmU7XG5cbiAgICAgICY6OmFmdGVyIHtcbiAgICAgICAgdG9wOiBhdXRvO1xuICAgICAgICBsZWZ0OiAwO1xuICAgICAgICByaWdodDogMDtcbiAgICAgICAgYm90dG9tOiAtMXB4O1xuICAgICAgICB3aWR0aDogYXV0bztcbiAgICAgICAgaGVpZ2h0OiA0cHg7XG4gICAgICB9XG4gICAgfVxuXG4gICAgJl9fbG9nbyB7XG4gICAgICB3aWR0aDogMjAwcHg7XG4gICAgICBtYXJnaW46IDA7XG4gICAgfVxuXG4gICAgJl9fYnJhbmQtdGV4dCB7XG4gICAgICBkaXNwbGF5OiBub25lO1xuICAgIH1cblxuICAgICZfX2Zvcm0ge1xuICAgICAgYWxpZ24taXRlbXM6IGZsZXgtc3RhcnQ7XG4gICAgICBwYWRkaW5nLXRvcDogMzJweDtcbiAgICB9XG4gIH1cbn1cbiJdLCJzb3VyY2VSb290IjoiIn0= */"]
    });
  }
}

/***/ }),

/***/ 9478:
/*!**************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/services/sinergia-authentication-http.service.ts ***!
  \**************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaAuthenticationHttpService: () => (/* binding */ SinergiaAuthenticationHttpService)
/* harmony export */ });
/* harmony import */ var _angular_common_http__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/common/http */ 46443);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! rxjs */ 77919);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! rxjs/operators */ 70271);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! rxjs/operators */ 61318);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../sinergia-common/config/config */ 37576);
/* harmony import */ var _utils_login_error_util__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../utils/login-error.util */ 66712);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _sinergia_authentication_path_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ./sinergia-authentication-path.service */ 95629);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../sinergia-common/services/sinergia-utilities.service */ 45236);

// ext lib


// const

// utils






class SinergiaAuthenticationHttpService {
  /**
   * Rest services of Authentication
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaAuthenticationPathService} zaPathSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(http, zaPathSrv, zLocaleSrv, _zUtilitiesSrv) {
    this.http = http;
    this.zaPathSrv = zaPathSrv;
    this.zLocaleSrv = zLocaleSrv;
    this._zUtilitiesSrv = _zUtilitiesSrv;
  }
  /**
   * Method call WsRest for login
   * @param {IAuthenticationPayload} payload
   * @return {Observable<ILoginResponse>} Observable rest of getLogin
   */
  getLogin(payload) {
    const url = this.zaPathSrv.getLogin();
    // @ts-ignore
    // return this.http.get<any>(url, payload)
    return this.http.post(url, payload).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_5__.map)(response => {
      return response;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      // il corpo dell'errore può essere assente o non strutturato (es. 401 senza body):
      // viene normalizzato per avere sempre codice e messaggio localizzato
      const loginError = (0,_utils_login_error_util__WEBPACK_IMPORTED_MODULE_1__.normalizeLoginError)(err, this.zLocaleSrv.getCurrentLanguage());
      // 409 (sessione concorrente) e 403 (password scaduta) sono gestiti dal componente di login
      if (loginError.code !== _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_CODE.code409 && loginError.code !== _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_CODE.code403) {
        this._zUtilitiesSrv.viewSnackBar('error', loginError.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(loginError);
    }));
  }
  /**
   * Method call WsRest for logout
   * @param {any} authData
   * @return {Observable<any>} Observable rest of getLogout
   */
  getLogout(authData) {
    const url = this.zaPathSrv.getLogout();
    return this.http.put(url, authData).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for Password recovery
   * @param {string} emailAddress
   * @return {Observable<any>} Observable rest of getPasswordRecovery
   */
  getPasswordRecovery(emailAddress) {
    // set header parameter emailAddress
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_8__.HttpHeaders();
    headers = headers.set('emailAddress', emailAddress);
    headers = headers.append('language', this.zLocaleSrv.getCurrentLanguage());
    const url = this.zaPathSrv.getPasswordRecovery();
    return this.http.put(url, null, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_5__.map)(response => {
      // view snackbar for success
      if (!!response.messageMultilingual) {
        this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
      }
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for Password recovery
   * @param {string} token
   * @return {Observable<any>} Observable rest of getConfirmPasswordRecovery
   */
  getConfirmPasswordRecovery(token) {
    // set header parameter emailAddress
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_8__.HttpHeaders();
    headers = headers.set('tokenRecovery', token);
    const url = this.zaPathSrv.getConfirmPasswordRecovery();
    return this.http.put(url, null, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_5__.map)(response => {
      return response;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for PasswordChange
   * @param {IChangePasswordPayload} payload
   * @return {Observable<any>} Observable rest of getPasswordChange
   */
  getPasswordChange(payload) {
    const url = this.zaPathSrv.getPasswordChange();
    return this.http.put(url, payload).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_5__.map)(response => {
      // view snackbar for success
      if (!!response.messageMultilingual) {
        this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
      }
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for get message validate password
   * @return {Observable<any>} Observable rest of getMessageValidatePassword
   */
  getMessageValidatePassword() {
    const url = this.zaPathSrv.getMessageValidatePassword();
    return this.http.get(url).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_5__.map)(response => {
      return response.data;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_6__.catchError)(err => {
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_7__.throwError)(err.error);
    }));
  }
  static {
    this.ɵfac = function SinergiaAuthenticationHttpService_Factory(t) {
      return new (t || SinergiaAuthenticationHttpService)(_angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵinject"](_angular_common_http__WEBPACK_IMPORTED_MODULE_8__.HttpClient), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵinject"](_sinergia_authentication_path_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaAuthenticationPathService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵinject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵinject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaUtilitiesService));
    };
  }
  static {
    this.ɵprov = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdefineInjectable"]({
      token: SinergiaAuthenticationHttpService,
      factory: SinergiaAuthenticationHttpService.ɵfac
    });
  }
}

/***/ }),

/***/ 95629:
/*!**************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/services/sinergia-authentication-path.service.ts ***!
  \**************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaAuthenticationPathService: () => (/* binding */ SinergiaAuthenticationPathService)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../config/config */ 27583);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../services/sinergia.service */ 6414);
// Consts



class SinergiaAuthenticationPathService {
  /**
   * Provides paths for rest services for SinergiaAuthentication
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(_sinergiaSvr) {
    this._sinergiaSvr = _sinergiaSvr;
    this.loginPath = _config_config__WEBPACK_IMPORTED_MODULE_0__.AUTH_LOGIN_ENDPOINT;
    this.logoutPath = '/authenticate/logout';
    this.passwordRecoveryPath = '/authenticate/password/recovery/request';
    this.confirmPasswordRecoveryPath = '/authenticate/password/recovery';
    this.passwordChangePath = '/clients/authenticate/password/expired';
    this.messagePasswordValidatePath = '/clients/authenticate/password/regex/info';
    /**
     * The paths
     */
    this._LOGIN = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.login ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.loginPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.login ? '.json' : '/');
    this._LOGOUT = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.logoutNoToken ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.logoutPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.logoutNoToken ? '.json' : '/');
    this._PASSWORD_RECOVERY = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwRecovery ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.passwordRecoveryPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwRecovery ? '.json' : '/');
    this._CONFIRM_PASSWORD_RECOVERY = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.confirmPasswRecovery ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.confirmPasswordRecoveryPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.confirmPasswRecovery ? '.json' : '/');
    this._PASSWORD_CHANGE = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.passwordChangePath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? '.json' : '/');
    this._MESSAGE_PASSWORD_VALIDATE = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.messagePasswordValidatePath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? '.json' : '/');
  }
  /**
   * Provide path to login
   * @return {string} return path
   */
  getLogin() {
    return this._LOGIN;
  }
  /**
   * Provide path to logout
   * @return {string} return path
   */
  getLogout() {
    return this._LOGOUT;
  }
  /**
   * Provide path to password recovery
   * @return {string} return path
   */
  getPasswordRecovery() {
    return this._PASSWORD_RECOVERY;
  }
  /**
   * Provide path to confirm password recovery
   * @return {string} return path
   */
  getConfirmPasswordRecovery() {
    return this._CONFIRM_PASSWORD_RECOVERY;
  }
  /**
   * Provide path to password change
   * @return {string} return path
   */
  getPasswordChange() {
    return this._PASSWORD_CHANGE;
  }
  /**
   * Provide path to message validate password
   * @return {string} return path
   */
  getMessageValidatePassword() {
    return this._MESSAGE_PASSWORD_VALIDATE;
  }
  static {
    this.ɵfac = function SinergiaAuthenticationPathService_Factory(t) {
      return new (t || SinergiaAuthenticationPathService)(_angular_core__WEBPACK_IMPORTED_MODULE_2__["ɵɵinject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_1__.SinergiaService));
    };
  }
  static {
    this.ɵprov = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_2__["ɵɵdefineInjectable"]({
      token: SinergiaAuthenticationPathService,
      factory: SinergiaAuthenticationPathService.ɵfac
    });
  }
}

/***/ }),

/***/ 59956:
/*!*******************************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/sinergia-authentication-routing.module.ts ***!
  \*******************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaAuthenticationRoutingModule: () => (/* binding */ SinergiaAuthenticationRoutingModule)
/* harmony export */ });
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _containers_sinergia_authentication_sinergia_authentication_component__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ./containers/sinergia-authentication/sinergia-authentication.component */ 99755);
/* harmony import */ var _components_sinergia_widget_login_sinergia_widget_login_component__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ./components/sinergia-widget-login/sinergia-widget-login.component */ 3355);
/* harmony import */ var _components_sinergia_recovery_password_sinergia_recovery_password_component__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ./components/sinergia-recovery-password/sinergia-recovery-password.component */ 94485);
/* harmony import */ var _components_sinergia_widget_change_password_sinergia_widget_change_password_component__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ./components/sinergia-widget-change-password/sinergia-widget-change-password.component */ 76883);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../config/config */ 27583);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! @angular/core */ 37580);


// containers

// components



// consts



const routes = [{
  path: '',
  component: _containers_sinergia_authentication_sinergia_authentication_component__WEBPACK_IMPORTED_MODULE_0__.SinergiaAuthenticationComponent,
  children: [{
    path: _config_config__WEBPACK_IMPORTED_MODULE_4__.LOGIN_PATH,
    component: _components_sinergia_widget_login_sinergia_widget_login_component__WEBPACK_IMPORTED_MODULE_1__.SinergiaWidgetLoginComponent
  }, {
    path: _config_config__WEBPACK_IMPORTED_MODULE_4__.CHANGE_PASSW_PATH,
    component: _components_sinergia_widget_change_password_sinergia_widget_change_password_component__WEBPACK_IMPORTED_MODULE_3__.SinergiaWidgetChangePasswordComponent
  }, {
    path: 'recovery-password/:id',
    component: _components_sinergia_recovery_password_sinergia_recovery_password_component__WEBPACK_IMPORTED_MODULE_2__.SinergiaRecoveryPasswordComponent
  }]
}];
class SinergiaAuthenticationRoutingModule {
  static {
    this.ɵfac = function SinergiaAuthenticationRoutingModule_Factory(t) {
      return new (t || SinergiaAuthenticationRoutingModule)();
    };
  }
  static {
    this.ɵmod = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdefineNgModule"]({
      type: SinergiaAuthenticationRoutingModule
    });
  }
  static {
    this.ɵinj = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdefineInjector"]({
      imports: [_angular_common__WEBPACK_IMPORTED_MODULE_6__.CommonModule, _angular_router__WEBPACK_IMPORTED_MODULE_7__.RouterModule.forChild(routes), _angular_router__WEBPACK_IMPORTED_MODULE_7__.RouterModule]
    });
  }
}
(function () {
  (typeof ngJitMode === "undefined" || ngJitMode) && _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵsetNgModuleScope"](SinergiaAuthenticationRoutingModule, {
    imports: [_angular_common__WEBPACK_IMPORTED_MODULE_6__.CommonModule, _angular_router__WEBPACK_IMPORTED_MODULE_7__.RouterModule],
    exports: [_angular_router__WEBPACK_IMPORTED_MODULE_7__.RouterModule]
  });
})();

/***/ }),

/***/ 74549:
/*!***********************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/sinergia-authentication.module.ts ***!
  \***********************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaAuthenticationModule: () => (/* binding */ SinergiaAuthenticationModule)
/* harmony export */ });
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _sinergia_authentication_routing_module__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ./sinergia-authentication-routing.module */ 59956);
/* harmony import */ var _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../sinergia-translate-for-childs/sinergia-translate-for-childs.module */ 68493);
/* harmony import */ var _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../sinergia-angular-material/sinergia-angular-material.module */ 96021);
/* harmony import */ var ng_recaptcha__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! ng-recaptcha */ 65981);
/* harmony import */ var _containers_sinergia_authentication_sinergia_authentication_component__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ./containers/sinergia-authentication/sinergia-authentication.component */ 99755);
/* harmony import */ var _components_sinergia_widget_login_sinergia_widget_login_component__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ./components/sinergia-widget-login/sinergia-widget-login.component */ 3355);
/* harmony import */ var _components_sinergia_widget_forgot_password_sinergia_widget_forgot_password_component__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ./components/sinergia-widget-forgot-password/sinergia-widget-forgot-password.component */ 6467);
/* harmony import */ var _components_sinergia_widget_welcome_sinergia_widget_welcome_component__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ./components/sinergia-widget-welcome/sinergia-widget-welcome.component */ 17091);
/* harmony import */ var _components_sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ./components/sinergia-widget-recaptcha/sinergia-widget-recaptcha.component */ 3259);
/* harmony import */ var _components_sinergia_widget_change_password_sinergia_widget_change_password_component__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ./components/sinergia-widget-change-password/sinergia-widget-change-password.component */ 76883);
/* harmony import */ var _services_sinergia_authentication_path_service__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ./services/sinergia-authentication-path.service */ 95629);
/* harmony import */ var _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ./services/sinergia-authentication-http.service */ 9478);
/* harmony import */ var _components_sinergia_recovery_password_sinergia_recovery_password_component__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! ./components/sinergia-recovery-password/sinergia-recovery-password.component */ 94485);
/* harmony import */ var _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! ../sinergia-common/sinergia-common.module */ 1917);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/core */ 37580);


// Modules




// containers

// components










class SinergiaAuthenticationModule {
  static {
    this.ɵfac = function SinergiaAuthenticationModule_Factory(t) {
      return new (t || SinergiaAuthenticationModule)();
    };
  }
  static {
    this.ɵmod = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_13__["ɵɵdefineNgModule"]({
      type: SinergiaAuthenticationModule
    });
  }
  static {
    this.ɵinj = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_13__["ɵɵdefineInjector"]({
      providers: [_services_sinergia_authentication_path_service__WEBPACK_IMPORTED_MODULE_9__.SinergiaAuthenticationPathService, _services_sinergia_authentication_http_service__WEBPACK_IMPORTED_MODULE_10__.SinergiaAuthenticationHttpService],
      imports: [_angular_common__WEBPACK_IMPORTED_MODULE_14__.CommonModule, _angular_forms__WEBPACK_IMPORTED_MODULE_15__.FormsModule, _angular_forms__WEBPACK_IMPORTED_MODULE_15__.ReactiveFormsModule, ng_recaptcha__WEBPACK_IMPORTED_MODULE_16__.RecaptchaModule, _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__.SinergiaTranslateForChildsModule, _sinergia_authentication_routing_module__WEBPACK_IMPORTED_MODULE_0__.SinergiaAuthenticationRoutingModule, _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__.SinergiaAngularMaterialModule, _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_12__.SinergiaCommonModule]
    });
  }
}
(function () {
  (typeof ngJitMode === "undefined" || ngJitMode) && _angular_core__WEBPACK_IMPORTED_MODULE_13__["ɵɵsetNgModuleScope"](SinergiaAuthenticationModule, {
    declarations: [_containers_sinergia_authentication_sinergia_authentication_component__WEBPACK_IMPORTED_MODULE_3__.SinergiaAuthenticationComponent, _components_sinergia_widget_login_sinergia_widget_login_component__WEBPACK_IMPORTED_MODULE_4__.SinergiaWidgetLoginComponent, _components_sinergia_widget_welcome_sinergia_widget_welcome_component__WEBPACK_IMPORTED_MODULE_6__.SinergiaWidgetWelcomeComponent, _components_sinergia_widget_forgot_password_sinergia_widget_forgot_password_component__WEBPACK_IMPORTED_MODULE_5__.SinergiaWidgetForgotPasswordComponent, _components_sinergia_widget_recaptcha_sinergia_widget_recaptcha_component__WEBPACK_IMPORTED_MODULE_7__.SinergiaWidgetRecaptchaComponent, _components_sinergia_widget_change_password_sinergia_widget_change_password_component__WEBPACK_IMPORTED_MODULE_8__.SinergiaWidgetChangePasswordComponent, _components_sinergia_recovery_password_sinergia_recovery_password_component__WEBPACK_IMPORTED_MODULE_11__.SinergiaRecoveryPasswordComponent],
    imports: [_angular_common__WEBPACK_IMPORTED_MODULE_14__.CommonModule, _angular_forms__WEBPACK_IMPORTED_MODULE_15__.FormsModule, _angular_forms__WEBPACK_IMPORTED_MODULE_15__.ReactiveFormsModule, ng_recaptcha__WEBPACK_IMPORTED_MODULE_16__.RecaptchaModule, _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__.SinergiaTranslateForChildsModule, _sinergia_authentication_routing_module__WEBPACK_IMPORTED_MODULE_0__.SinergiaAuthenticationRoutingModule, _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__.SinergiaAngularMaterialModule, _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_12__.SinergiaCommonModule]
  });
})();

/***/ }),

/***/ 66712:
/*!***************************************************************************!*\
  !*** ./src/app/modules/sinergia-authentication/utils/login-error.util.ts ***!
  \***************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   LOGIN_GENERIC_ERROR_MESSAGE: () => (/* binding */ LOGIN_GENERIC_ERROR_MESSAGE),
/* harmony export */   LOGIN_INVALID_CREDENTIALS_MESSAGE: () => (/* binding */ LOGIN_INVALID_CREDENTIALS_MESSAGE),
/* harmony export */   extractErrorBody: () => (/* binding */ extractErrorBody),
/* harmony export */   hasMultilingualText: () => (/* binding */ hasMultilingualText),
/* harmony export */   normalizeLoginError: () => (/* binding */ normalizeLoginError)
/* harmony export */ });
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../sinergia-common/config/config */ 37576);
/**
 * Utilities for the login error payload.
 *
 * Il backend può rispondere all'endpoint di login con corpi molto diversi fra loro:
 * - `ResultResponse` strutturato ({code, messageMultilingual, data, timestamp});
 * - un 401 con corpo vuoto/null (nessun body, oppure body non JSON);
 * - un 401 con un corpo tecnico (dump dell'eccezione, testo libero).
 *
 * Accedere direttamente a `err.error.messageMultilingual[lingua]` genera un TypeError
 * in tutti i casi diversi dal primo: l'utente non vede alcun messaggio e il flusso di
 * login si interrompe con un errore JavaScript. Queste funzioni normalizzano l'errore
 * in una forma sempre utilizzabile dalla UI, senza mai mostrare dettagli tecnici.
 */
// consts

/** Lingua usata quando quella corrente non è disponibile nei messaggi di fallback */
const FALLBACK_LANGUAGE = 'en';
/** Messaggio mostrato quando le credenziali non sono valide (HTTP 401) */
const LOGIN_INVALID_CREDENTIALS_MESSAGE = {
  it: 'Username o password non corretti',
  en: 'Incorrect username or password'
};
/** Messaggio mostrato per gli altri errori di login non descritti dal backend */
const LOGIN_GENERIC_ERROR_MESSAGE = {
  it: 'Login non riuscito, riprova più tardi',
  en: 'Login failed, please try again later'
};
/**
 * Verifica che il valore sia un oggetto multilingua utilizzabile per la lingua richiesta.
 * @param {any} value valore da verificare
 * @param {string} language lingua corrente (es. 'it')
 * @return {boolean} true se contiene un testo non vuoto per la lingua richiesta
 */
function hasMultilingualText(value, language) {
  if (!value || typeof value !== 'object' || Array.isArray(value)) {
    return false;
  }
  const text = value[language];
  return typeof text === 'string' && text.trim().length > 0;
}
/**
 * Estrae il corpo dell'errore HTTP in forma di oggetto.
 * Le risposte vuote, non JSON o non strutturate restituiscono null: il loro contenuto
 * è tecnico e non deve essere mostrato all'utente.
 * @param {any} err errore HTTP (HttpErrorResponse o simile)
 * @return {any} corpo dell'errore come oggetto, null se non disponibile/utilizzabile
 */
function extractErrorBody(err) {
  const body = err ? err.error : null;
  if (!body) {
    return null;
  }
  if (typeof body === 'string') {
    try {
      const parsed = JSON.parse(body);
      return !!parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : null;
    } catch (e) {
      // corpo non JSON (testo tecnico o pagina di errore): ignorato
      return null;
    }
  }
  return typeof body === 'object' && !Array.isArray(body) ? body : null;
}
/**
 * Ricava il codice di errore: quello dichiarato dal backend, altrimenti lo status HTTP.
 * @param {any} err errore HTTP
 * @param {any} body corpo dell'errore già estratto
 * @return {number} codice di errore
 */
function resolveCode(err, body) {
  const bodyCode = body ? body.code : null;
  if (typeof bodyCode === 'number' && !isNaN(bodyCode)) {
    return bodyCode;
  }
  const status = err ? err.status : null;
  if (typeof status === 'number' && status > 0) {
    return status;
  }
  return _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_CODE.code500;
}
/**
 * Restituisce il messaggio di fallback tradotto anche nella lingua corrente.
 * @param {IMultilingual} message messaggio di base (it/en)
 * @param {string} language lingua corrente
 * @return {IMultilingual} messaggio utilizzabile dallo snackbar
 */
function localizeFallback(message, language) {
  if (!language || !!message[language]) {
    return message;
  }
  // lingua non prevista dal messaggio di fallback: si usa il testo inglese
  return {
    ...message,
    [language]: message[FALLBACK_LANGUAGE]
  };
}
/**
 * Normalizza l'errore restituito dal login in un payload sempre utilizzabile dalla UI.
 * @param {any} err errore HTTP ricevuto dal servizio di login
 * @param {string} language lingua corrente (es. 'it')
 * @return {ILoginError} errore normalizzato con `code` e `messageMultilingual` valorizzati
 */
function normalizeLoginError(err, language) {
  const body = extractErrorBody(err);
  const code = resolveCode(err, body);
  let messageMultilingual;
  if (body && hasMultilingualText(body.messageMultilingual, language)) {
    messageMultilingual = body.messageMultilingual;
  } else {
    const fallback = code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_CODE.code401 ? LOGIN_INVALID_CREDENTIALS_MESSAGE : LOGIN_GENERIC_ERROR_MESSAGE;
    messageMultilingual = localizeFallback(fallback, language);
  }
  return {
    ...(body || {}),
    code,
    messageMultilingual
  };
}

/***/ }),

/***/ 65981:
/*!*************************************************************!*\
  !*** ./node_modules/ng-recaptcha/fesm2022/ng-recaptcha.mjs ***!
  \*************************************************************/
/***/ ((__unused_webpack___webpack_module__, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   RECAPTCHA_BASE_URL: () => (/* binding */ RECAPTCHA_BASE_URL),
/* harmony export */   RECAPTCHA_LANGUAGE: () => (/* binding */ RECAPTCHA_LANGUAGE),
/* harmony export */   RECAPTCHA_LOADER_OPTIONS: () => (/* binding */ RECAPTCHA_LOADER_OPTIONS),
/* harmony export */   RECAPTCHA_NONCE: () => (/* binding */ RECAPTCHA_NONCE),
/* harmony export */   RECAPTCHA_SETTINGS: () => (/* binding */ RECAPTCHA_SETTINGS),
/* harmony export */   RECAPTCHA_V3_SITE_KEY: () => (/* binding */ RECAPTCHA_V3_SITE_KEY),
/* harmony export */   ReCaptchaV3Service: () => (/* binding */ ReCaptchaV3Service),
/* harmony export */   RecaptchaComponent: () => (/* binding */ RecaptchaComponent),
/* harmony export */   RecaptchaFormsModule: () => (/* binding */ RecaptchaFormsModule),
/* harmony export */   RecaptchaLoaderService: () => (/* binding */ RecaptchaLoaderService),
/* harmony export */   RecaptchaModule: () => (/* binding */ RecaptchaModule),
/* harmony export */   RecaptchaV3Module: () => (/* binding */ RecaptchaV3Module),
/* harmony export */   RecaptchaValueAccessorDirective: () => (/* binding */ RecaptchaValueAccessorDirective)
/* harmony export */ });
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! rxjs */ 59452);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! rxjs */ 75797);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! rxjs */ 10819);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! rxjs/operators */ 51567);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/forms */ 34456);







/** @deprecated Use `LOADER_OPTIONS` instead. See `RecaptchaLoaderOptions.onBeforeLoad` */
const RECAPTCHA_LANGUAGE = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-language");
/** @deprecated Use `LOADER_OPTIONS` instead. See `RecaptchaLoaderOptions.onBeforeLoad` */
const RECAPTCHA_BASE_URL = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-base-url");
/** @deprecated Use `LOADER_OPTIONS` instead. See `RecaptchaLoaderOptions.onBeforeLoad` */
const RECAPTCHA_NONCE = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-nonce-tag");
const RECAPTCHA_SETTINGS = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-settings");
const RECAPTCHA_V3_SITE_KEY = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-v3-site-key");
/**
 * See the documentation for `RecaptchaLoaderOptions`.
 */
const RECAPTCHA_LOADER_OPTIONS = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.InjectionToken("recaptcha-loader-options");
function loadScript(renderMode, onBeforeLoad, onLoaded, {
  url,
  lang,
  nonce
} = {}) {
  window.ng2recaptchaloaded = () => {
    onLoaded(grecaptcha);
  };
  const script = document.createElement("script");
  script.innerHTML = "";
  const {
    url: baseUrl,
    nonce: onBeforeLoadNonce
  } = onBeforeLoad(new URL(url || "https://www.google.com/recaptcha/api.js"));
  baseUrl.searchParams.set("render", renderMode === "explicit" ? renderMode : renderMode.key);
  baseUrl.searchParams.set("onload", "ng2recaptchaloaded");
  baseUrl.searchParams.set("trustedtypes", "true");
  if (lang) {
    baseUrl.searchParams.set("hl", lang);
  }
  script.src = baseUrl.href;
  const nonceValue = onBeforeLoadNonce || nonce;
  if (nonceValue) {
    script.setAttribute("nonce", nonceValue);
  }
  script.async = true;
  script.defer = true;
  document.head.appendChild(script);
}
function newLoadScript({
  v3SiteKey,
  onBeforeLoad,
  onLoaded
}) {
  const renderMode = v3SiteKey ? {
    key: v3SiteKey
  } : "explicit";
  loader.loadScript(renderMode, onBeforeLoad, onLoaded);
}
const loader = {
  loadScript,
  newLoadScript
};
function toNonNullObservable(subject) {
  return subject.asObservable().pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_1__.filter)(value => value !== null));
}
class RecaptchaLoaderService {
  /**
   * @internal
   * @nocollapse
   */
  static {
    this.ready = null;
  }
  constructor(
  // eslint-disable-next-line @typescript-eslint/ban-types
  platformId,
  // eslint-disable-next-line deprecation/deprecation
  language,
  // eslint-disable-next-line deprecation/deprecation
  baseUrl,
  // eslint-disable-next-line deprecation/deprecation
  nonce, v3SiteKey, options) {
    this.platformId = platformId;
    this.language = language;
    this.baseUrl = baseUrl;
    this.nonce = nonce;
    this.v3SiteKey = v3SiteKey;
    this.options = options;
    const subject = this.init();
    this.ready = subject ? toNonNullObservable(subject) : (0,rxjs__WEBPACK_IMPORTED_MODULE_2__.of)();
  }
  /** @internal */
  init() {
    if (RecaptchaLoaderService.ready) {
      return RecaptchaLoaderService.ready;
    }
    if (!(0,_angular_common__WEBPACK_IMPORTED_MODULE_3__.isPlatformBrowser)(this.platformId)) {
      return undefined;
    }
    const subject = new rxjs__WEBPACK_IMPORTED_MODULE_4__.BehaviorSubject(null);
    RecaptchaLoaderService.ready = subject;
    loader.newLoadScript({
      v3SiteKey: this.v3SiteKey,
      onBeforeLoad: url => {
        if (this.options?.onBeforeLoad) {
          return this.options.onBeforeLoad(url);
        }
        const newUrl = new URL(this.baseUrl ?? url);
        if (this.language) {
          newUrl.searchParams.set("hl", this.language);
        }
        return {
          url: newUrl,
          nonce: this.nonce
        };
      },
      onLoaded: recaptcha => {
        let value = recaptcha;
        if (this.options?.onLoaded) {
          value = this.options.onLoaded(recaptcha);
        }
        subject.next(value);
      }
    });
    return subject;
  }
  static {
    this.ɵfac = function RecaptchaLoaderService_Factory(t) {
      return new (t || RecaptchaLoaderService)(_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](_angular_core__WEBPACK_IMPORTED_MODULE_0__.PLATFORM_ID), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_LANGUAGE, 8), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_BASE_URL, 8), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_NONCE, 8), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_V3_SITE_KEY, 8), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_LOADER_OPTIONS, 8));
    };
  }
  static {
    this.ɵprov = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjectable"]({
      token: RecaptchaLoaderService,
      factory: RecaptchaLoaderService.ɵfac
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaLoaderService, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Injectable
  }], () => [{
    type: Object,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [_angular_core__WEBPACK_IMPORTED_MODULE_0__.PLATFORM_ID]
    }]
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_LANGUAGE]
    }]
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_BASE_URL]
    }]
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_NONCE]
    }]
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_V3_SITE_KEY]
    }]
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_LOADER_OPTIONS]
    }]
  }], null);
})();
let nextId = 0;
class RecaptchaComponent {
  constructor(elementRef, loader, zone, settings) {
    this.elementRef = elementRef;
    this.loader = loader;
    this.zone = zone;
    this.id = `ngrecaptcha-${nextId++}`;
    this.errorMode = "default";
    this.resolved = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.EventEmitter();
    /**
     * @deprecated `(error) output will be removed in the next major version. Use (errored) instead
     */
    // eslint-disable-next-line @angular-eslint/no-output-native
    this.error = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.EventEmitter();
    this.errored = new _angular_core__WEBPACK_IMPORTED_MODULE_0__.EventEmitter();
    if (settings) {
      this.siteKey = settings.siteKey;
      this.theme = settings.theme;
      this.type = settings.type;
      this.size = settings.size;
      this.badge = settings.badge;
    }
  }
  ngAfterViewInit() {
    this.subscription = this.loader.ready.subscribe(grecaptcha => {
      if (grecaptcha != null && grecaptcha.render instanceof Function) {
        this.grecaptcha = grecaptcha;
        this.renderRecaptcha();
      }
    });
  }
  ngOnDestroy() {
    // reset the captcha to ensure it does not leave anything behind
    // after the component is no longer needed
    this.grecaptchaReset();
    if (this.subscription) {
      this.subscription.unsubscribe();
    }
  }
  /**
   * Executes the invisible recaptcha.
   * Does nothing if component's size is not set to "invisible".
   */
  execute() {
    if (this.size !== "invisible") {
      return;
    }
    if (this.widget != null) {
      void this.grecaptcha.execute(this.widget);
    } else {
      // delay execution of recaptcha until it actually renders
      this.executeRequested = true;
    }
  }
  reset() {
    if (this.widget != null) {
      if (this.grecaptcha.getResponse(this.widget)) {
        // Only emit an event in case if something would actually change.
        // That way we do not trigger "touching" of the control if someone does a "reset"
        // on a non-resolved captcha.
        this.resolved.emit(null);
      }
      this.grecaptchaReset();
    }
  }
  /**
   * ⚠️ Warning! Use this property at your own risk!
   *
   * While this member is `public`, it is not a part of the component's public API.
   * The semantic versioning guarantees _will not be honored_! Thus, you might find that this property behavior changes in incompatible ways in minor or even patch releases.
   * You are **strongly advised** against using this property.
   * Instead, use more idiomatic ways to get reCAPTCHA value, such as `resolved` EventEmitter, or form-bound methods (ngModel, formControl, and the likes).å
   */
  get __unsafe_widgetValue() {
    return this.widget != null ? this.grecaptcha.getResponse(this.widget) : null;
  }
  /** @internal */
  expired() {
    this.resolved.emit(null);
  }
  /** @internal */
  onError(args) {
    // eslint-disable-next-line deprecation/deprecation
    this.error.emit(args);
    this.errored.emit(args);
  }
  /** @internal */
  captchaResponseCallback(response) {
    this.resolved.emit(response);
  }
  /** @internal */
  grecaptchaReset() {
    if (this.widget != null) {
      this.zone.runOutsideAngular(() => this.grecaptcha.reset(this.widget));
    }
  }
  /** @internal */
  renderRecaptcha() {
    // This `any` can be removed after @types/grecaptcha get updated
    const renderOptions = {
      badge: this.badge,
      callback: response => {
        this.zone.run(() => this.captchaResponseCallback(response));
      },
      "expired-callback": () => {
        this.zone.run(() => this.expired());
      },
      sitekey: this.siteKey,
      size: this.size,
      tabindex: this.tabIndex,
      theme: this.theme,
      type: this.type
    };
    if (this.errorMode === "handled") {
      renderOptions["error-callback"] = (...args) => {
        this.zone.run(() => this.onError(args));
      };
    }
    this.widget = this.grecaptcha.render(this.elementRef.nativeElement, renderOptions);
    if (this.executeRequested === true) {
      this.executeRequested = false;
      this.execute();
    }
  }
  static {
    this.ɵfac = function RecaptchaComponent_Factory(t) {
      return new (t || RecaptchaComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdirectiveInject"](_angular_core__WEBPACK_IMPORTED_MODULE_0__.ElementRef), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdirectiveInject"](RecaptchaLoaderService), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdirectiveInject"](_angular_core__WEBPACK_IMPORTED_MODULE_0__.NgZone), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdirectiveInject"](RECAPTCHA_SETTINGS, 8));
    };
  }
  static {
    this.ɵcmp = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineComponent"]({
      type: RecaptchaComponent,
      selectors: [["re-captcha"]],
      hostVars: 1,
      hostBindings: function RecaptchaComponent_HostBindings(rf, ctx) {
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵattribute"]("id", ctx.id);
        }
      },
      inputs: {
        id: "id",
        siteKey: "siteKey",
        theme: "theme",
        type: "type",
        size: "size",
        tabIndex: "tabIndex",
        badge: "badge",
        errorMode: "errorMode"
      },
      outputs: {
        resolved: "resolved",
        error: "error",
        errored: "errored"
      },
      exportAs: ["reCaptcha"],
      decls: 0,
      vars: 0,
      template: function RecaptchaComponent_Template(rf, ctx) {},
      encapsulation: 2
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaComponent, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Component,
    args: [{
      exportAs: "reCaptcha",
      selector: "re-captcha",
      template: ``
    }]
  }], () => [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.ElementRef
  }, {
    type: RecaptchaLoaderService
  }, {
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgZone
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Optional
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_SETTINGS]
    }]
  }], {
    id: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }, {
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.HostBinding,
      args: ["attr.id"]
    }],
    siteKey: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    theme: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    type: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    size: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    tabIndex: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    badge: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    errorMode: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Input
    }],
    resolved: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Output
    }],
    error: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Output
    }],
    errored: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Output
    }]
  });
})();
class RecaptchaCommonModule {
  static {
    this.ɵfac = function RecaptchaCommonModule_Factory(t) {
      return new (t || RecaptchaCommonModule)();
    };
  }
  static {
    this.ɵmod = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineNgModule"]({
      type: RecaptchaCommonModule
    });
  }
  static {
    this.ɵinj = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjector"]({});
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaCommonModule, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgModule,
    args: [{
      declarations: [RecaptchaComponent],
      exports: [RecaptchaComponent]
    }]
  }], null, null);
})();
class RecaptchaModule {
  static {
    this.ɵfac = function RecaptchaModule_Factory(t) {
      return new (t || RecaptchaModule)();
    };
  }
  static {
    this.ɵmod = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineNgModule"]({
      type: RecaptchaModule
    });
  }
  static {
    this.ɵinj = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjector"]({
      providers: [RecaptchaLoaderService],
      imports: [RecaptchaCommonModule]
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaModule, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgModule,
    args: [{
      exports: [RecaptchaComponent],
      imports: [RecaptchaCommonModule],
      providers: [RecaptchaLoaderService]
    }]
  }], null, null);
})();

/**
 * The main service for working with reCAPTCHA v3 APIs.
 *
 * Use the `execute` method for executing a single action, and
 * `onExecute` observable for listening to all actions at once.
 */
class ReCaptchaV3Service {
  constructor(zone, recaptchaLoader, siteKey) {
    this.recaptchaLoader = recaptchaLoader;
    this.zone = zone;
    this.siteKey = siteKey;
    this.init();
  }
  get onExecute() {
    if (!this.onExecuteSubject) {
      this.onExecuteSubject = new rxjs__WEBPACK_IMPORTED_MODULE_5__.Subject();
      this.onExecuteObservable = this.onExecuteSubject.asObservable();
    }
    return this.onExecuteObservable;
  }
  get onExecuteError() {
    if (!this.onExecuteErrorSubject) {
      this.onExecuteErrorSubject = new rxjs__WEBPACK_IMPORTED_MODULE_5__.Subject();
      this.onExecuteErrorObservable = this.onExecuteErrorSubject.asObservable();
    }
    return this.onExecuteErrorObservable;
  }
  /**
   * Executes the provided `action` with reCAPTCHA v3 API.
   * Use the emitted token value for verification purposes on the backend.
   *
   * For more information about reCAPTCHA v3 actions and tokens refer to the official documentation at
   * https://developers.google.com/recaptcha/docs/v3.
   *
   * @param {string} action the action to execute
   * @returns {Observable<string>} an `Observable` that will emit the reCAPTCHA v3 string `token` value whenever ready.
   * The returned `Observable` completes immediately after emitting a value.
   */
  execute(action) {
    const subject = new rxjs__WEBPACK_IMPORTED_MODULE_5__.Subject();
    if (!this.grecaptcha) {
      if (!this.actionBacklog) {
        this.actionBacklog = [];
      }
      this.actionBacklog.push([action, subject]);
    } else {
      this.executeActionWithSubject(action, subject);
    }
    return subject.asObservable();
  }
  /** @internal */
  executeActionWithSubject(action, subject) {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    const onError = error => {
      this.zone.run(() => {
        subject.error(error);
        if (this.onExecuteErrorSubject) {
          // We don't know any better at this point, unfortunately, so have to resort to `any`
          // eslint-disable-next-line @typescript-eslint/no-unsafe-assignment
          this.onExecuteErrorSubject.next({
            action,
            error
          });
        }
      });
    };
    this.zone.runOutsideAngular(() => {
      try {
        this.grecaptcha.execute(this.siteKey, {
          action
        }).then(token => {
          this.zone.run(() => {
            subject.next(token);
            subject.complete();
            if (this.onExecuteSubject) {
              this.onExecuteSubject.next({
                action,
                token
              });
            }
          });
        }, onError);
      } catch (e) {
        onError(e);
      }
    });
  }
  /** @internal */
  init() {
    this.recaptchaLoader.ready.subscribe(value => {
      this.grecaptcha = value;
      if (this.actionBacklog && this.actionBacklog.length > 0) {
        this.actionBacklog.forEach(([action, subject]) => this.executeActionWithSubject(action, subject));
        this.actionBacklog = undefined;
      }
    });
  }
  static {
    this.ɵfac = function ReCaptchaV3Service_Factory(t) {
      return new (t || ReCaptchaV3Service)(_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](_angular_core__WEBPACK_IMPORTED_MODULE_0__.NgZone), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RecaptchaLoaderService), _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵinject"](RECAPTCHA_V3_SITE_KEY));
    };
  }
  static {
    this.ɵprov = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjectable"]({
      token: ReCaptchaV3Service,
      factory: ReCaptchaV3Service.ɵfac
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](ReCaptchaV3Service, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Injectable
  }], () => [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgZone
  }, {
    type: RecaptchaLoaderService
  }, {
    type: undefined,
    decorators: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Inject,
      args: [RECAPTCHA_V3_SITE_KEY]
    }]
  }], null);
})();
class RecaptchaV3Module {
  static {
    this.ɵfac = function RecaptchaV3Module_Factory(t) {
      return new (t || RecaptchaV3Module)();
    };
  }
  static {
    this.ɵmod = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineNgModule"]({
      type: RecaptchaV3Module
    });
  }
  static {
    this.ɵinj = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjector"]({
      providers: [ReCaptchaV3Service, RecaptchaLoaderService]
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaV3Module, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgModule,
    args: [{
      providers: [ReCaptchaV3Service, RecaptchaLoaderService]
    }]
  }], null, null);
})();
class RecaptchaValueAccessorDirective {
  constructor(host) {
    this.host = host;
    this.requiresControllerReset = false;
  }
  writeValue(value) {
    if (!value) {
      this.host.reset();
    } else {
      // In this case, it is most likely that a form controller has requested to write a specific value into the component.
      // This isn't really a supported case - reCAPTCHA values are single-use, and, in a sense, readonly.
      // What this means is that the form controller has recaptcha control state of X, while reCAPTCHA itself can't "restore"
      // to that state. In order to make form controller aware of this discrepancy, and to fix the said misalignment,
      // we'll be telling the controller to "reset" the value back to null.
      if (this.host.__unsafe_widgetValue !== value && Boolean(this.host.__unsafe_widgetValue) === false) {
        this.requiresControllerReset = true;
      }
    }
  }
  registerOnChange(fn) {
    this.onChange = fn;
    if (this.requiresControllerReset) {
      this.requiresControllerReset = false;
      this.onChange(null);
    }
  }
  registerOnTouched(fn) {
    this.onTouched = fn;
  }
  onResolve($event) {
    if (this.onChange) {
      this.onChange($event);
    }
    if (this.onTouched) {
      this.onTouched();
    }
  }
  static {
    this.ɵfac = function RecaptchaValueAccessorDirective_Factory(t) {
      return new (t || RecaptchaValueAccessorDirective)(_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdirectiveInject"](RecaptchaComponent));
    };
  }
  static {
    this.ɵdir = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineDirective"]({
      type: RecaptchaValueAccessorDirective,
      selectors: [["re-captcha", "formControlName", ""], ["re-captcha", "formControl", ""], ["re-captcha", "ngModel", ""]],
      hostBindings: function RecaptchaValueAccessorDirective_HostBindings(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵlistener"]("resolved", function RecaptchaValueAccessorDirective_resolved_HostBindingHandler($event) {
            return ctx.onResolve($event);
          });
        }
      },
      features: [_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵProvidersFeature"]([{
        multi: true,
        provide: _angular_forms__WEBPACK_IMPORTED_MODULE_6__.NG_VALUE_ACCESSOR,
        useExisting: (0,_angular_core__WEBPACK_IMPORTED_MODULE_0__.forwardRef)(() => RecaptchaValueAccessorDirective)
      }])]
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaValueAccessorDirective, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.Directive,
    args: [{
      providers: [{
        multi: true,
        provide: _angular_forms__WEBPACK_IMPORTED_MODULE_6__.NG_VALUE_ACCESSOR,
        useExisting: (0,_angular_core__WEBPACK_IMPORTED_MODULE_0__.forwardRef)(() => RecaptchaValueAccessorDirective)
      }],
      selector: "re-captcha[formControlName],re-captcha[formControl],re-captcha[ngModel]"
    }]
  }], () => [{
    type: RecaptchaComponent
  }], {
    onResolve: [{
      type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.HostListener,
      args: ["resolved", ["$event"]]
    }]
  });
})();
class RecaptchaFormsModule {
  static {
    this.ɵfac = function RecaptchaFormsModule_Factory(t) {
      return new (t || RecaptchaFormsModule)();
    };
  }
  static {
    this.ɵmod = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineNgModule"]({
      type: RecaptchaFormsModule
    });
  }
  static {
    this.ɵinj = /* @__PURE__ */_angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵɵdefineInjector"]({
      imports: [_angular_forms__WEBPACK_IMPORTED_MODULE_6__.FormsModule, RecaptchaCommonModule]
    });
  }
}
(() => {
  (typeof ngDevMode === "undefined" || ngDevMode) && _angular_core__WEBPACK_IMPORTED_MODULE_0__["ɵsetClassMetadata"](RecaptchaFormsModule, [{
    type: _angular_core__WEBPACK_IMPORTED_MODULE_0__.NgModule,
    args: [{
      declarations: [RecaptchaValueAccessorDirective],
      exports: [RecaptchaValueAccessorDirective],
      imports: [_angular_forms__WEBPACK_IMPORTED_MODULE_6__.FormsModule, RecaptchaCommonModule]
    }]
  }], null, null);
})();

/**
 * Generated bundle index. Do not edit.
 */



/***/ })

}]);
//# sourceMappingURL=src_app_modules_sinergia-authentication_sinergia-authentication_module_ts.js.map