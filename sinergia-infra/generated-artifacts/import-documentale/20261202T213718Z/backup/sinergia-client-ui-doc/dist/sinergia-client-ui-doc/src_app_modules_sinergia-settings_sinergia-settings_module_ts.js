"use strict";
(self["webpackChunksinergia_client_ui_doc"] = self["webpackChunksinergia_client_ui_doc"] || []).push([["src_app_modules_sinergia-settings_sinergia-settings_module_ts"],{

/***/ 97926:
/*!*****************************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-change-password-settings/sinergia-widget-change-password-settings.component.ts ***!
  \*****************************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetChangePasswordSettingsComponent: () => (/* binding */ SinergiaWidgetChangePasswordSettingsComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! rxjs/operators */ 89475);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_2___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_2__);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-form-validation.service */ 72738);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_checkbox__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/material/checkbox */ 97024);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component */ 51682);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_17__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const


// ext lib
















function SinergiaWidgetChangePasswordSettingsComponent_ng_container_13_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementContainerStart"](0);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](1, "div", 13)(2, "div", 14)(3, "div", 15)(4, "form", 16);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelement"](5, "sinergia-input", 17)(6, "sinergia-input", 17)(7, "sinergia-input", 17);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()()();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](8, "div", 18)(9, "mat-checkbox", 19);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵlistener"]("change", function SinergiaWidgetChangePasswordSettingsComponent_ng_container_13_Template_mat_checkbox_change_9_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵresetView"](ctx_r1.hidePassword = !ctx_r1.hidePassword);
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtext"](10);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipe"](11, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()()();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementContainerEnd"]();
  }
  if (rf & 2) {
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](4);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("formGroup", ctx_r1.changePasswordForm);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.changePasswordForm.get("passwordOld"))("config", ctx_r1.changePasswordFields["passwordOld"])("attributes", !!ctx_r1.hidePassword ? ctx_r1.changePasswordFields["passwordOld"] : "text");
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.changePasswordForm.get("passwordNew"))("config", ctx_r1.changePasswordFields["passwordNew"])("attributes", !!ctx_r1.hidePassword ? ctx_r1.changePasswordFields["passwordNew"] : "text");
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.changePasswordForm.get("passwordConfirm"))("config", ctx_r1.changePasswordFields["passwordConfirm"])("attributes", !!ctx_r1.hidePassword ? ctx_r1.changePasswordFields["passwordConfirm"] : "text");
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipeBind1"](11, 14, "sinergia-authentication.w-change-password.view-password"), " ");
  }
}
function SinergiaWidgetChangePasswordSettingsComponent_div_19_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](0, "div")(1, "div", 20);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelement"](2, "mat-progress-spinner", 21);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaWidgetChangePasswordSettingsComponent {
  /**
   * Sinergia widget user profile settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(_zUtilitiesSrv, _zFormValidationSrv, zLocaleSrv, _zStoreSrv, _zSettingsHttpSrv) {
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._zFormValidationSrv = _zFormValidationSrv;
    this.zLocaleSrv = zLocaleSrv;
    this._zStoreSrv = _zStoreSrv;
    this._zSettingsHttpSrv = _zSettingsHttpSrv;
    // init variables
    this.hidePassword = true;
    this.messageValidatePassword = '';
    this.subscriptionCollection = {};
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get user data
    this.getUser();
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // start view spinner
    this.isLoading = true;
    this.subscriptionCollection.getMessageValidatePassword = this._zSettingsHttpSrv.getMessageValidatePassword().pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_10__.finalize)(() => {
      // initialize form
      this.initializeForm();
      // stop view spinner
      this.isLoading = false;
    })).subscribe(response => {
      this.messageValidatePassword = response[this.language];
    });
    this.changePasswordFields = (0,lodash__WEBPACK_IMPORTED_MODULE_2__.keyBy)(_config_config__WEBPACK_IMPORTED_MODULE_0__.SETTING_CHANGEPASSWORD_FIELDS, 'name');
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
    this.changePasswordForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.SETTING_CHANGEPASSWORD_FIELDS);
  }
  /**
   * Get data user
   */
  getUser() {
    // select name  profile for linguage
    this.user = this._zStoreSrv.getAuth('user');
  }
  /**
   * Method call service for change password
   */
  changePassword() {
    // mark as touched controls of form
    this._zFormValidationSrv.markControlsAsTouched(this.changePasswordForm);
    // set form valid
    this._zFormValidationSrv.setFormAsValid(this.changePasswordForm);
    // validate form
    this._validateForm();
    if (this.changePasswordForm.valid) {
      // create payload to sent for change password
      const authDataChangePassword = {
        passwordOld: this.changePasswordForm.value.passwordOld,
        passwordNew: this.changePasswordForm.value.passwordNew,
        username: this.user.emailAddress
      };
      // set condition for view spinner
      this.isLoading = true;
      this.subscriptionCollection.getPasswordChange = this._zSettingsHttpSrv.getPasswordChange(authDataChangePassword).subscribe(response => {
        this.initializeForm();
        // set condition stop spinner
        this.isLoading = false;
        // view success message for change password
        if (response.messageMultilingual) {
          this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
        }
      }, err => {
        // set condition stop spinner
        this.isLoading = false;
        if (err.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__.ERROR_CODE.code400001) {
          // vecchia password errata
          this.changePasswordForm.get('passwordOld').setErrors({
            incorrect: true
          });
        }
        if (err.code === _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__.ERROR_CODE.code400002) {
          //  nuova password errata
          this.changePasswordForm.get('passwordNew').setErrors({
            incorrect: true
          });
          this.changePasswordForm.get('passwordConfirm').setErrors({
            incorrect: true
          });
        }
      });
    }
  }
  /**
   * Method form validate form change password
   */
  _validateForm() {
    let required = false;
    // Required old_password
    if (this.changePasswordForm.get('passwordOld').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordOld').setErrors({
        incorrect: true
      });
      required = true;
    }
    // Required passwordNew
    if (this.changePasswordForm.get('passwordNew').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordNew').setErrors({
        incorrect: true
      });
      required = true;
    }
    // Required passwordConfirm
    if (this.changePasswordForm.get('passwordConfirm').value === '') {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.USERPROFILE_ERROR_FORM.requiredField);
      this.changePasswordForm.get('passwordConfirm').setErrors({
        incorrect: true
      });
      required = true;
    }
    // verify required
    if (!!required) {
      return;
    }
    // passwordNew !== passwordConfirm
    if (this.changePasswordForm.get('passwordNew').value !== this.changePasswordForm.get('passwordConfirm').value) {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.USERPROFILE_ERROR_FORM.newPasswordMatch);
      this.changePasswordForm.get('passwordNew').setErrors({
        incorrect: true
      });
      this.changePasswordForm.get('passwordConfirm').setErrors({
        incorrect: true
      });
      return;
    }
    return;
  }
  /**
   * Method for checking the formal validity of fields
   * @param {string} field name of FormControlName
   * @return boolean
   */
  isInvalid(field) {
    return this.changePasswordForm.get(field).invalid;
  }
  static {
    this.ɵfac = function SinergiaWidgetChangePasswordSettingsComponent_Factory(t) {
      return new (t || SinergiaWidgetChangePasswordSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_form_validation_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaFormValidationService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaSettingsHttpService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵdefineComponent"]({
      type: SinergiaWidgetChangePasswordSettingsComponent,
      selectors: [["sinergia-sinergia-widget-change-password-settings"]],
      decls: 20,
      vars: 13,
      consts: [[1, "container-fluid", "position-relative", "h-100"], [1, "row"], [1, "container-fluid", "mt-5"], [1, "px-4", "px-0", "zs-font-size--14", "zs-font-weight--700"], [1, "container-fluid", "mb-5", "p-0"], [1, "row", "mt-0", "d-flex", "align-items-center", "px-5"], [1, "col-12", "col-lg-1", "col-md-12", "col-sm-12"], [1, "col-12", "col-lg-3", "col-md-5", "col-sm-8"], [1, "zs-font-size--14", "mb-1"], [1, "col-12", "col-lg-3", "col-md-5", "col-sm-12", "d-flex", "align-items-center"], [4, "ngIf"], [1, "col-md-2", "col-sm-12"], ["mat-flat-button", "", "color", "primary", 1, "zs-text-color--white", "text-uppercase", "zs-letter-spacing--05", "ms-1", "mt-5", 3, "click", "disabled", "matTooltip"], [1, "col-12"], [1, "container-fluid", "d-flex", "align-items-center", "p-0"], [1, "d-md-inline-flex"], ["id", "changePasswordForm", "autocomplete", "off", 1, "w-75", 3, "formGroup"], [1, "me-3", 3, "language", "formCtl", "config", "attributes"], ["role", "checkbox", 1, "container-fluid", "px-0", "mt-3"], ["type", "checkbox", 1, "", 3, "change"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaWidgetChangePasswordSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "p", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtext"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipe"](5, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](6, "div", 4)(7, "div", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelement"](8, "div", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](9, "div", 7)(10, "p", 8);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtext"](11);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](12, "div", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtemplate"](13, SinergiaWidgetChangePasswordSettingsComponent_ng_container_13_Template, 12, 16, "ng-container", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementStart"](14, "div", 11)(15, "button", 12);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipe"](16, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵlistener"]("click", function SinergiaWidgetChangePasswordSettingsComponent_Template_button_click_15_listener() {
            return ctx.changePassword();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtext"](17);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipe"](18, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]()()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtemplate"](19, SinergiaWidgetChangePasswordSettingsComponent_div_19_Template, 3, 1, "div", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipeBind1"](5, 7, "sinergia-settings.change-password-settings.change-password.title"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](7);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtextInterpolate1"](" ", ctx.messageValidatePassword, " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("ngIf", !!ctx.changePasswordForm && !!ctx.user.enabledChangePassword);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipeBind1"](16, 9, "sinergia-settings.change-password-settings.save.button"));
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("disabled", !(ctx.changePasswordForm == null ? null : ctx.changePasswordForm.dirty));
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵpipeBind1"](18, 11, "sinergia-settings.change-password-settings.save.button"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_9__["ɵɵproperty"]("ngIf", ctx.isLoading);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_11__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_12__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_12__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_12__.FormGroupDirective, _angular_material_button__WEBPACK_IMPORTED_MODULE_13__.MatButton, _angular_material_checkbox__WEBPACK_IMPORTED_MODULE_14__.MatCheckbox, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_15__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_16__.MatProgressSpinner, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_8__.SinergiaInputComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_17__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 43366:
/*!*************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-general-settings/sinergia-widget-general-settings.component.ts ***!
  \*************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetGeneralSettingsComponent: () => (/* binding */ SinergiaWidgetGeneralSettingsComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_2___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_2__);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _angular_material_core__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/material/core */ 74646);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_select_sinergia_select_component__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-select/sinergia-select.component */ 65906);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const














function SinergiaWidgetGeneralSettingsComponent_form_10_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "form", 5)(1, "div", 6);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelement"](2, "sinergia-select", 7);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](3, "button", 8);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵlistener"]("click", function SinergiaWidgetGeneralSettingsComponent_form_10_Template_button_click_3_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵresetView"](ctx_r1.sendGeneralSettigs());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](4);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](5, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("formGroup", ctx_r1.sinergiaForm);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.sinergiaForm.get("language"))("config", ctx_r1.config)("optionsList", ctx_r1.optionlist);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("disabled", !ctx_r1.sinergiaForm.dirty || !ctx_r1.sinergiaForm.value.language);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](5, 7, "sinergia-settings.change-password-settings.save.button"), " ");
  }
}
function SinergiaWidgetGeneralSettingsComponent_div_11_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "div", 9);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelement"](1, "mat-progress-spinner", 10);
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("diameter", 40);
  }
}
class SinergiaWidgetGeneralSettingsComponent {
  /**
   * Sinergia widget general settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaLocaleService} zLocaleSrv - Manage sinergia store
   * @param {DateAdapter} _adapter - Angular Material Date Adapter
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   * @param {SinergiaStoreService} _zStoreSrv
   */
  constructor(_zUtilitiesSrv, zLocaleSrv, _adapter, zSettingsHttpSrv, _zStoreSrv) {
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this.zLocaleSrv = zLocaleSrv;
    this._adapter = _adapter;
    this.zSettingsHttpSrv = zSettingsHttpSrv;
    this._zStoreSrv = _zStoreSrv;
    // init variables
    this.subscriptionCollection = {};
    this.optionlist = {};
    this.config = _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__.CONFIGURATION_LANGUAGE_COMBOBOX;
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // supported languages
    this.languages = _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_1__.CONFIGURATION_LANGUAGE;
    // initialize form
    this.initializeForm();
    // get configuration
    this.getConfigUser();
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // populate combobox fields
    this.getFieldList();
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
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.SETTING_GENERAL_FIELDS);
  }
  /**
   * Select Compare language
   * @param {any} listElem
   * @param {any} selectedElem
   * @return boolean
   */
  selectCompareLanguage(listElem, selectedElem) {
    return listElem.id === selectedElem.id;
  }
  /**
   * Method call service for general settings
   */
  sendGeneralSettigs() {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser = this.zSettingsHttpSrv.getUserLanguages(this.sinergiaForm.value.language).subscribe(response => {
      // get selected lang
      // this.language = this.sinergiaForm.value.language + '-' + this.sinergiaForm.value.language.toUpperCase();
      this.language = this.languages.filter(el => el.lang === this.sinergiaForm.value.language)[0].id;
      // set current language in Locale service
      this.zLocaleSrv.setLocale(this.language);
      const currentLang = this.language.substr(0, 2);
      this._adapter.setLocale(currentLang);
      // save in store language
      this._zStoreSrv.setClientConfig('locale', this.language);
      this.getConfigUser();
    });
  }
  /**
   * Method for get user configuration
   */
  getConfigUser() {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser = this.zSettingsHttpSrv.getConfigUser().subscribe(response => {
      this.currentConfig = response;
      this.sinergiaForm.get('language').setValue(this.optionlist.filter(elem => elem.key === this.currentConfig.applicationLanguage)[0] ? this.optionlist.filter(elem => elem.key === this.currentConfig.applicationLanguage)[0].key : '');
      // set condition stop spinner
      this.isLoading = false;
      // get current language
      this.language = this.zLocaleSrv.getCurrentLanguage();
    }, error => {
      // set condition stop spinner
      this.isLoading = false;
    });
  }
  /**
   * Method to populate combobox fields
   */
  getFieldList() {
    this.optionlist = (0,lodash__WEBPACK_IMPORTED_MODULE_2__.cloneDeep)(this.languages);
    this.optionlist.map(elem => {
      elem.value = elem.labelMultilingual;
      elem.key = elem.lang;
      delete elem.labelMultilingual;
      delete elem.lang;
    });
  }
  static {
    this.ɵfac = function SinergiaWidgetGeneralSettingsComponent_Factory(t) {
      return new (t || SinergiaWidgetGeneralSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_angular_material_core__WEBPACK_IMPORTED_MODULE_9__.DateAdapter), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaSettingsHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaStoreService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵdefineComponent"]({
      type: SinergiaWidgetGeneralSettingsComponent,
      selectors: [["sinergia-widget-general-settings"]],
      decls: 12,
      vars: 8,
      consts: [[1, "eu-gen", "position-relative"], [1, "eu-gen-head"], [1, "eu-gen-kicker"], ["id", "sinergiaForm", "autocomplete", "off", "class", "eu-gen-form", 3, "formGroup", 4, "ngIf"], ["class", "eu-gen-loading", 4, "ngIf"], ["id", "sinergiaForm", "autocomplete", "off", 1, "eu-gen-form", 3, "formGroup"], [1, "eu-gen-select"], [3, "language", "formCtl", "config", "optionsList"], ["type", "button", 1, "eu-gen-save", 3, "click", "disabled"], [1, "eu-gen-loading"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 3, "diameter"]],
      template: function SinergiaWidgetGeneralSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](0, "div", 0)(1, "header", 1)(2, "span", 2);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](3, "LINGUA");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](4, "h2");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](5);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](6, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementStart"](7, "p");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtext"](8);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipe"](9, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtemplate"](10, SinergiaWidgetGeneralSettingsComponent_form_10_Template, 6, 9, "form", 3)(11, SinergiaWidgetGeneralSettingsComponent_div_11_Template, 2, 1, "div", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](5);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](6, 4, "sinergia-settings.general-settings.language.subtitle"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵpipeBind1"](9, 6, "sinergia-settings.general-settings.language.description"));
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("ngIf", !ctx.isLoading);
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_8__["ɵɵproperty"]("ngIf", ctx.isLoading);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_10__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_11__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_11__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_11__.FormGroupDirective, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_12__.MatProgressSpinner, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_select_sinergia_select_component__WEBPACK_IMPORTED_MODULE_7__.SinergiaSelectComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_13__.TranslatePipe],
      styles: [".eu-gen-head[_ngcontent-%COMP%] {\n  padding: 16px 20px;\n  border-bottom: 1px solid #edf0f4;\n}\n.eu-gen-head[_ngcontent-%COMP%]   h2[_ngcontent-%COMP%] {\n  margin: 3px 0;\n  color: #263a50;\n  font: 700 18px/1.3 \"Manrope\", \"DM Sans\", sans-serif;\n}\n.eu-gen-head[_ngcontent-%COMP%]   p[_ngcontent-%COMP%] {\n  margin: 0;\n  color: #79889a;\n  font-size: 12px;\n}\n\n.eu-gen-kicker[_ngcontent-%COMP%] {\n  color: #7890a6;\n  font-size: 11px;\n  font-weight: 800;\n  letter-spacing: 0.055em;\n}\n\n.eu-gen-form[_ngcontent-%COMP%] {\n  display: flex;\n  align-items: center;\n  flex-wrap: wrap;\n  gap: 16px;\n  padding: 20px;\n}\n\n.eu-gen-select[_ngcontent-%COMP%] {\n  width: 280px;\n  max-width: 100%;\n}\n\n.eu-gen-save[_ngcontent-%COMP%] {\n  min-height: 34px;\n  padding: 0 16px;\n  border: 1px solid var(--eu-blue);\n  border-radius: 4px;\n  cursor: pointer;\n  background: var(--eu-blue);\n  color: #fff;\n  font-size: 13px;\n  font-weight: 700;\n}\n.eu-gen-save[_ngcontent-%COMP%]:hover:not(:disabled) {\n  background: var(--eu-blue-d);\n  border-color: var(--eu-blue-d);\n}\n.eu-gen-save[_ngcontent-%COMP%]:disabled {\n  border-color: var(--eu-line-2);\n  background: #eef1f4;\n  color: #9aa6b4;\n  cursor: default;\n}\n\n.eu-gen-loading[_ngcontent-%COMP%] {\n  display: flex;\n  justify-content: center;\n  padding: 24px;\n}\n/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbIndlYnBhY2s6Ly8uL3NyYy9hcHAvbW9kdWxlcy9zaW5lcmdpYS1zZXR0aW5ncy9jb21wb25lbnRzL3NpbmVyZ2lhLXdpZGdldC1nZW5lcmFsLXNldHRpbmdzL3NpbmVyZ2lhLXdpZGdldC1nZW5lcmFsLXNldHRpbmdzLmNvbXBvbmVudC5zY3NzIl0sIm5hbWVzIjpbXSwibWFwcGluZ3MiOiJBQUFBO0VBQ0Usa0JBQUE7RUFBb0IsZ0NBQUE7QUFFdEI7QUFERTtFQUFLLGFBQUE7RUFBZSxjQUFBO0VBQWdCLG1EQUFBO0FBTXRDO0FBTEU7RUFBSSxTQUFBO0VBQVcsY0FBQTtFQUFnQixlQUFBO0FBVWpDOztBQVJBO0VBQWlCLGNBQUE7RUFBZ0IsZUFBQTtFQUFpQixnQkFBQTtFQUFrQix1QkFBQTtBQWVwRTs7QUFkQTtFQUFlLGFBQUE7RUFBZSxtQkFBQTtFQUFxQixlQUFBO0VBQWlCLFNBQUE7RUFBVyxhQUFBO0FBc0IvRTs7QUFyQkE7RUFBaUIsWUFBQTtFQUFjLGVBQUE7QUEwQi9COztBQXpCQTtFQUNFLGdCQUFBO0VBQWtCLGVBQUE7RUFBaUIsZ0NBQUE7RUFBa0Msa0JBQUE7RUFBb0IsZUFBQTtFQUN6RiwwQkFBQTtFQUE0QixXQUFBO0VBQWEsZUFBQTtFQUFpQixnQkFBQTtBQW1DNUQ7QUFsQ0U7RUFBeUIsNEJBQUE7RUFBOEIsOEJBQUE7QUFzQ3pEO0FBckNFO0VBQWEsOEJBQUE7RUFBZ0MsbUJBQUE7RUFBcUIsY0FBQTtFQUFnQixlQUFBO0FBMkNwRjs7QUF6Q0E7RUFBa0IsYUFBQTtFQUFlLHVCQUFBO0VBQXlCLGFBQUE7QUErQzFEIiwic291cmNlc0NvbnRlbnQiOlsiLmV1LWdlbi1oZWFkIHtcbiAgcGFkZGluZzogMTZweCAyMHB4OyBib3JkZXItYm90dG9tOiAxcHggc29saWQgI2VkZjBmNDtcbiAgaDIgeyBtYXJnaW46IDNweCAwOyBjb2xvcjogIzI2M2E1MDsgZm9udDogNzAwIDE4cHgvMS4zIFwiTWFucm9wZVwiLCBcIkRNIFNhbnNcIiwgc2Fucy1zZXJpZjsgfVxuICBwIHsgbWFyZ2luOiAwOyBjb2xvcjogIzc5ODg5YTsgZm9udC1zaXplOiAxMnB4OyB9XG59XG4uZXUtZ2VuLWtpY2tlciB7IGNvbG9yOiAjNzg5MGE2OyBmb250LXNpemU6IDExcHg7IGZvbnQtd2VpZ2h0OiA4MDA7IGxldHRlci1zcGFjaW5nOiAuMDU1ZW07IH1cbi5ldS1nZW4tZm9ybSB7IGRpc3BsYXk6IGZsZXg7IGFsaWduLWl0ZW1zOiBjZW50ZXI7IGZsZXgtd3JhcDogd3JhcDsgZ2FwOiAxNnB4OyBwYWRkaW5nOiAyMHB4OyB9XG4uZXUtZ2VuLXNlbGVjdCB7IHdpZHRoOiAyODBweDsgbWF4LXdpZHRoOiAxMDAlOyB9XG4uZXUtZ2VuLXNhdmUge1xuICBtaW4taGVpZ2h0OiAzNHB4OyBwYWRkaW5nOiAwIDE2cHg7IGJvcmRlcjogMXB4IHNvbGlkIHZhcigtLWV1LWJsdWUpOyBib3JkZXItcmFkaXVzOiA0cHg7IGN1cnNvcjogcG9pbnRlcjtcbiAgYmFja2dyb3VuZDogdmFyKC0tZXUtYmx1ZSk7IGNvbG9yOiAjZmZmOyBmb250LXNpemU6IDEzcHg7IGZvbnQtd2VpZ2h0OiA3MDA7XG4gICY6aG92ZXI6bm90KDpkaXNhYmxlZCkgeyBiYWNrZ3JvdW5kOiB2YXIoLS1ldS1ibHVlLWQpOyBib3JkZXItY29sb3I6IHZhcigtLWV1LWJsdWUtZCk7IH1cbiAgJjpkaXNhYmxlZCB7IGJvcmRlci1jb2xvcjogdmFyKC0tZXUtbGluZS0yKTsgYmFja2dyb3VuZDogI2VlZjFmNDsgY29sb3I6ICM5YWE2YjQ7IGN1cnNvcjogZGVmYXVsdDsgfVxufVxuLmV1LWdlbi1sb2FkaW5nIHsgZGlzcGxheTogZmxleDsganVzdGlmeS1jb250ZW50OiBjZW50ZXI7IHBhZGRpbmc6IDI0cHg7IH1cbiJdLCJzb3VyY2VSb290IjoiIn0= */"]
    });
  }
}

/***/ }),

/***/ 34478:
/*!*************************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-notifications-settings/sinergia-widget-notifications-settings.component.ts ***!
  \*************************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetNotificationsSettingsComponent: () => (/* binding */ SinergiaWidgetNotificationsSettingsComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_select_sinergia_select_component__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-select/sinergia-select.component */ 65906);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const












function SinergiaWidgetNotificationsSettingsComponent_form_6_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "form", 6)(1, "div", 7)(2, "div", 1)(3, "div", 8)(4, "div", 1)(5, "div", 9)(6, "div", 10)(7, "div", 1)(8, "div", 11)(9, "div", 10)(10, "div", 1)(11, "div", 12)(12, "p", 13);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](13);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](14, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](15, "div", 14);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelement"](16, "sinergia-select", 15);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()()();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](17, "div", 11)(18, "div", 10)(19, "div", 1)(20, "div", 12)(21, "p", 13);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](22);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](23, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](24, "div", 14);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelement"](25, "sinergia-select", 15);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()()();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](26, "div", 16)(27, "button", 17);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](28, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵlistener"]("click", function SinergiaWidgetNotificationsSettingsComponent_form_6_Template_button_click_27_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵresetView"](ctx_r1.doSendNotificationSettigs());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](29);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](30, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()()()()()()()()();
  }
  if (rf & 2) {
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("formGroup", ctx_r1.sinergiaForm);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](13);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](14, 14, "sinergia-settings.notification-settings.quantity-to-display.title"), " ");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.sinergiaForm.get("notificationQuantityMax"))("config", ctx_r1.configNotificationQuantity)("optionsList", ctx_r1.optionListNotificationQuantity);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](6);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](23, 16, "sinergia-settings.notification-settings.display-expiration.title"), " ");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("language", ctx_r1.language)("formCtl", ctx_r1.sinergiaForm.get("notificationQuantityValidity"))("config", ctx_r1.configNotificationQuantity)("optionsList", ctx_r1.optionListNotificationQualityValidity);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](28, 18, "sinergia-settings.change-password-settings.save.button"));
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("disabled", !ctx_r1.sinergiaForm.dirty);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](30, 20, "sinergia-settings.change-password-settings.save.button"), " ");
  }
}
function SinergiaWidgetNotificationsSettingsComponent_div_7_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div")(1, "div", 18);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelement"](2, "mat-progress-spinner", 19);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaWidgetNotificationsSettingsComponent {
  /**
   * Sinergia widget notifications settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   */
  constructor(_zUtilitiesSrv, zSettingsHttpSrv, zLocaleSrv) {
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this.zSettingsHttpSrv = zSettingsHttpSrv;
    this.zLocaleSrv = zLocaleSrv;
    // init variables
    this.optionListNotificationQuantity = [];
    this.optionListNotificationQualityValidity = [];
    this.subscriptionCollection = {};
    this.notificationQuantityMax = _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_NOTIFICATIONS_QUANTITY;
    this.notificationQuantityValidity = _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_NOTIFICATIONS_EXPIRATION;
    this.language = this.zLocaleSrv.getCurrentLanguage();
    this.configNotificationQuantity = _config_config__WEBPACK_IMPORTED_MODULE_0__.CONFIG_SETTINGS_NOTIFICATION;
    // get configuration
    this.getConfigUser();
    // initialize form
    this.initializeForm();
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // populate combobox fields
    this.getNotificationQuantityField();
    this.getNotificationQualityValidityField();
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
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.SETTING_NOTIFICATIONS_FIELDS);
  }
  /**
   * Method call service for send notification settings
   */
  doSendNotificationSettigs() {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser = this.zSettingsHttpSrv.getUserNotifications(this.sinergiaForm.value.notificationQuantityMax, this.sinergiaForm.value.notificationQuantityValidity).subscribe(response => {
      // view snackbar success
      if (!!response.messageMultilingual) {
        this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
      }
      this.getConfigUser();
    });
  }
  /**
   * Method for get user configuration
   */
  getConfigUser() {
    // set condition for view spinner
    this.isLoading = true;
    this.subscriptionCollection.getConfigUser = this.zSettingsHttpSrv.getConfigUser().subscribe(response => {
      this.currentConfig = response;
      // set default value
      this.sinergiaForm.get('notificationQuantityMax').setValue(!!this.currentConfig.notificationQuantityMax ? this.currentConfig.notificationQuantityMax : '');
      this.sinergiaForm.get('notificationQuantityValidity').setValue(!!this.currentConfig.notificationQuantityValidity ? this.currentConfig.notificationQuantityValidity : '');
      // set condition stop spinner
      this.isLoading = false;
    }, error => {
      // set condition stop spinner
      this.isLoading = false;
    });
  }
  /**
   * Select Compare
   * @param {any} listElem
   * @param {any} selectedElem
   * @return boolean
   */
  selectCompare(listElem, selectedElem) {
    return listElem === selectedElem;
  }
  /**
   * Method to populate notification quantity field
   */
  getNotificationQuantityField() {
    this.notificationQuantityMax.forEach((elem, index) => {
      this.optionListNotificationQuantity[index] = {
        value: {
          it: elem,
          en: elem
        },
        key: elem
      };
    });
  }
  /**
   * Method to populate notification quality field
   */
  getNotificationQualityValidityField() {
    this.notificationQuantityValidity.forEach((elem, index) => {
      this.optionListNotificationQualityValidity[index] = {
        value: {
          it: elem,
          en: elem
        },
        key: elem
      };
    });
  }
  static {
    this.ɵfac = function SinergiaWidgetNotificationsSettingsComponent_Factory(t) {
      return new (t || SinergiaWidgetNotificationsSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_1__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaSettingsHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaLocaleService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdefineComponent"]({
      type: SinergiaWidgetNotificationsSettingsComponent,
      selectors: [["sinergia-widget-notifications-settings"]],
      decls: 8,
      vars: 5,
      consts: [[1, "container-fluid", "position-relative", "h-100"], [1, "row"], [1, "container-fluid", "mt-5"], [1, "px-4", "zs-font-size--14", "zs-font-weight--700"], ["id", "sinergiaForm", "autocomplete", "off", 3, "formGroup", 4, "ngIf"], [4, "ngIf"], ["id", "sinergiaForm", "autocomplete", "off", 3, "formGroup"], [1, "container-fluid", "p-md-0", "mb-5", "px-0"], [1, "container", "px-5"], [1, "col-10"], [1, "container", "px-0"], [1, "col-lg-5", "col-md-12", "d-flex"], [1, "col-lg-5", "col-sm-12", "pe-3"], [1, "zs-font-size--14", "zs-font-weight--700", "mb-1"], [1, "col-lg-6", "col-sm-12", "d-flex", "align-items-center"], [3, "language", "formCtl", "config", "optionsList"], [1, "col-lg-2", "col-md-12", "mt-5", "mt-lg-0"], ["mat-flat-button", "", "color", "primary", 1, "zs-text-color--white", "text-uppercase", "zs-letter-spacing--05", "ms-1", 3, "click", "matTooltip", "disabled"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaWidgetNotificationsSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "p", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](5, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtemplate"](6, SinergiaWidgetNotificationsSettingsComponent_form_6_Template, 31, 22, "form", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtemplate"](7, SinergiaWidgetNotificationsSettingsComponent_div_7_Template, 3, 1, "div", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](5, 3, "sinergia-settings.notification-settings.title"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("ngIf", !ctx.isLoading);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("ngIf", ctx.isLoading);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_6__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_7__["ɵNgNoValidate"], _angular_forms__WEBPACK_IMPORTED_MODULE_7__.NgControlStatusGroup, _angular_forms__WEBPACK_IMPORTED_MODULE_7__.FormGroupDirective, _angular_material_button__WEBPACK_IMPORTED_MODULE_8__.MatButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_9__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_10__.MatProgressSpinner, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_select_sinergia_select_component__WEBPACK_IMPORTED_MODULE_4__.SinergiaSelectComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_11__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 55271:
/*!**********************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-tag-settings/sinergia-new-tag/sinergia-new-tag.component.ts ***!
  \**********************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaNewTagComponent: () => (/* binding */ SinergiaNewTagComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../config/config */ 90180);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_1___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_1__);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_icon__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/material/icon */ 93840);
/* harmony import */ var _angular_material_form_field__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/material/form-field */ 24950);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-input/sinergia-input.component */ 51682);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// config















function SinergiaNewTagComponent_mat_icon_9_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](0, "mat-icon", 11);
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵlistener"]("click", function SinergiaNewTagComponent_mat_icon_9_Template_mat_icon_click_0_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵresetView"](ctx_r1.doClearInputSearch());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](1, " close ");
    _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]();
  }
}
class SinergiaNewTagComponent {
  /**
   * Dialog insert new tag
   * @constructor
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialogRef<SinergiaNewTagComponent>} _matDialogRef
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(_zLocaleSrv, _zUtilitiesSrv, _matDialogRef, _zSettingsHttpSrv) {
    this._zLocaleSrv = _zLocaleSrv;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._matDialogRef = _matDialogRef;
    this._zSettingsHttpSrv = _zSettingsHttpSrv;
    // init variables
    this.subscriptionCollection = {};
    this.formFields = (0,lodash__WEBPACK_IMPORTED_MODULE_1__.keyBy)(_config_config__WEBPACK_IMPORTED_MODULE_0__.NEW_TAG_CONFIG, 'name');
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }
  ngOnInit() {
    // initialize form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(_config_config__WEBPACK_IMPORTED_MODULE_0__.NEW_TAG_CONFIG);
  }
  ngOnDestroy() {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Hidden icon for clear input search
   * @return boolean
   */
  doClearIconHidden() {
    return !this.sinergiaForm.get('nomeTag')?.value || this.sinergiaForm.get('nomeTag')?.value === '';
  }
  /**
   * Clear input search
   */
  doClearInputSearch() {
    this.sinergiaForm.get('nomeTag')?.setValue('');
  }
  /**
   * Insert tag
   */
  doInsertTag() {
    if (this.InsertTagValue) {
      if (!this.InsertTagValue.toLowerCase().includes('preferit') && !this.InsertTagValue.toLowerCase().includes('favorit')) {
        this.subscriptionCollection.getPostTags = this._zSettingsHttpSrv.getPostTags(this.InsertTagValue).subscribe(response => {
          this.InsertTagValue = '';
          this._matDialogRef.close(true);
        });
      } else {
        this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.POST_TAG_ERROR_MESSAGE);
      }
    }
  }
  static {
    this.ɵfac = function SinergiaNewTagComponent_Factory(t) {
      return new (t || SinergiaNewTagComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_7__.MatDialogRef), _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaSettingsHttpService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵdefineComponent"]({
      type: SinergiaNewTagComponent,
      selectors: [["sinergia-sinergia-new-tag"]],
      decls: 19,
      vars: 24,
      consts: [[1, "container-fluid"], [1, "row"], [1, "col-12", "pt-4", "pb-2", "px-4"], [1, "zs-font-size--16", "zs-font-weight--700", "zs-text-color--dark", "mb-1", "zs-letter-spacing--025", "zs-line-height--1_5", "zs-font-size--16", "zs-text-color--dark", "font-weight-600"], [1, "col-12", "px-4", "mb-4"], [1, "d-flex", "w-100", "align-items-center"], ["ngDefaultControl", "", 1, "flex-grow-1", 3, "keydown.enter", "ngModelChange", "ngModel", "language", "formCtl", "config", "attributes"], ["class", "sinergia-cursor--pointer px-1 mb-3", "matSuffix", "", 3, "click", 4, "ngIf"], [1, "d-flex", "justify-content-end", "m-2"], ["mat-stroked-button", "", "mat-dialog-close", "", 1, "zs-border-darkblue", "text-uppercase", "zs-letter-spacing--05", "me-1", 3, "matTooltip"], ["mat-flat-button", "", 1, "text-uppercase", "zs-text-color--white", "zs-letter-spacing--05", "ms-1", 3, "click", "disabled", "matTooltip"], ["matSuffix", "", 1, "sinergia-cursor--pointer", "px-1", "mb-3", 3, "click"]],
      template: function SinergiaNewTagComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](0, "div", 0)(1, "div", 1)(2, "div", 2)(3, "div", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](5, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](6, "div", 4)(7, "div", 5)(8, "sinergia-input", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵlistener"]("keydown.enter", function SinergiaNewTagComponent_Template_sinergia_input_keydown_enter_8_listener() {
            return ctx.doInsertTag();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtwoWayListener"]("ngModelChange", function SinergiaNewTagComponent_Template_sinergia_input_ngModelChange_8_listener($event) {
            _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtwoWayBindingSet"](ctx.InsertTagValue, $event) || (ctx.InsertTagValue = $event);
            return $event;
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtemplate"](9, SinergiaNewTagComponent_mat_icon_9_Template, 2, 0, "mat-icon", 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](10, "div", 8)(11, "button", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](12, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](13);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](14, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementStart"](15, "button", 10);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](16, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵlistener"]("click", function SinergiaNewTagComponent_Template_button_click_15_listener() {
            return ctx.doInsertTag();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtext"](17);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipe"](18, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵelementEnd"]()();
        }
        if (rf & 2) {
          let tmp_9_0;
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](5, 14, "sinergia-settings.tags-settings.create-new-tag.title"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtwoWayProperty"]("ngModel", ctx.InsertTagValue);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("language", ctx.language)("formCtl", ctx.sinergiaForm.get("nomeTag"))("config", ctx.formFields["nomeTag"])("attributes", null);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("ngIf", !ctx.doClearIconHidden());
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](12, 16, "sinergia-settings.tags-settings.create-new-tag.button-undo"));
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](14, 18, "sinergia-settings.tags-settings.create-new-tag.button-undo"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵclassProp"]("zs-bg-darkblue", (tmp_9_0 = ctx.sinergiaForm.get("nomeTag")) == null ? null : tmp_9_0.value);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](16, 20, "sinergia-settings.tags-settings.create-new-tag.button-add"));
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵproperty"]("disabled", ctx.doClearIconHidden());
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_6__["ɵɵpipeBind1"](18, 22, "sinergia-settings.tags-settings.create-new-tag.button-add"), " ");
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_8__.NgIf, _angular_forms__WEBPACK_IMPORTED_MODULE_9__.DefaultValueAccessor, _angular_forms__WEBPACK_IMPORTED_MODULE_9__.NgControlStatus, _angular_forms__WEBPACK_IMPORTED_MODULE_9__.NgModel, _angular_material_icon__WEBPACK_IMPORTED_MODULE_10__.MatIcon, _angular_material_form_field__WEBPACK_IMPORTED_MODULE_11__.MatSuffix, _angular_material_button__WEBPACK_IMPORTED_MODULE_12__.MatButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_13__.MatTooltip, _angular_material_dialog__WEBPACK_IMPORTED_MODULE_7__.MatDialogClose, _sinergia_common_components_sinergia_form_wrappers_components_sinergia_input_sinergia_input_component__WEBPACK_IMPORTED_MODULE_5__.SinergiaInputComponent, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_14__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 60910:
/*!*****************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-tag-settings/sinergia-widget-tag-settings.component.ts ***!
  \*****************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetTagSettingsComponent: () => (/* binding */ SinergiaWidgetTagSettingsComponent)
/* harmony export */ });
/* harmony import */ var _angular_material_sort__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/material/sort */ 22047);
/* harmony import */ var _angular_material_table__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! @angular/material/table */ 77697);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../sinergia-client/config/config */ 9414);
/* harmony import */ var _sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-common/config/config */ 37576);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! lodash */ 46227);
/* harmony import */ var lodash__WEBPACK_IMPORTED_MODULE_4___default = /*#__PURE__*/__webpack_require__.n(lodash__WEBPACK_IMPORTED_MODULE_4__);
/* harmony import */ var _sinergia_new_tag_sinergia_new_tag_component__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ./sinergia-new-tag/sinergia-new-tag.component */ 55271);
/* harmony import */ var _sinergia_common_components_sinergia_confirm_dialog_sinergia_widget_confirm_dialog_component__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component */ 77505);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _angular_material_icon__WEBPACK_IMPORTED_MODULE_17__ = __webpack_require__(/*! @angular/material/icon */ 93840);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_18__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_19__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_20__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_21__ = __webpack_require__(/*! @ngx-translate/core */ 597);


// const




// ext lib

// components

















const _c0 = ["tagTable"];
function SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_div_1_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](0, "div", 26);
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_div_2_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 27);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](1);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const name_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"](2).$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", ctx_r2.tableConfig[name_r2].labelMultilingual[ctx_r2.language]);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate1"](" ", ctx_r2.tableConfig[name_r2].labelMultilingual[ctx_r2.language], " ");
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "th", 23);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](1, SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_div_1_Template, 1, 0, "div", 24)(2, SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_div_2_Template, 2, 2, "div", 25);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const name_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]().$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("disabled", !ctx_r2.tableConfig[name_r2].sortable)("ngSwitch", ctx_r2.tableConfig[name_r2].type)("ngClass", ctx_r2.tableConfig[name_r2].style);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngSwitchCase", "iconAction");
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_div_1_Template(rf, ctx) {
  if (rf & 1) {
    const _r4 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 30)(1, "button", 31);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_div_1_Template_button_click_1_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r4);
      const tag_r5 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]().$implicit;
      const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"](2);
      return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx_r2.deleteTag(tag_r5));
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](2, "mat-icon", 32);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
  }
  if (rf & 2) {
    const name_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"](2).$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate"](ctx_r2.tableConfig[name_r2].icon);
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_div_2_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 27);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](1);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const tag_r5 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]().$implicit;
    const name_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]().$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", ctx_r2.doViewAsText(tag_r5[name_r2]));
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate2"](" ", ctx_r2.doViewAsText(tag_r5[name_r2]), " ", "(" + tag_r5.itemCount + ")", " ");
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "td", 28);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](1, SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_div_1_Template, 4, 1, "div", 29)(2, SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_div_2_Template, 2, 3, "div", 25);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const name_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]().$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngClass", ctx_r2.tableConfig[name_r2].style)("ngSwitch", ctx_r2.tableConfig[name_r2].type);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngSwitchCase", "iconAction");
  }
}
function SinergiaWidgetTagSettingsComponent_ng_container_16_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementContainerStart"](0, 20);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](1, SinergiaWidgetTagSettingsComponent_ng_container_16_th_1_Template, 3, 4, "th", 21)(2, SinergiaWidgetTagSettingsComponent_ng_container_16_td_2_Template, 3, 3, "td", 22);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementContainerEnd"]();
  }
  if (rf & 2) {
    const name_r2 = ctx.$implicit;
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("matColumnDef", name_r2)("sticky", ctx_r2.tableConfig[name_r2].fixedPosition && ctx_r2.tableConfig[name_r2].fixedPosition === "start")("stickyEnd", ctx_r2.tableConfig[name_r2].fixedPosition && ctx_r2.tableConfig[name_r2].fixedPosition === "end");
  }
}
function SinergiaWidgetTagSettingsComponent_tr_17_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](0, "tr", 33);
  }
}
function SinergiaWidgetTagSettingsComponent_tr_18_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](0, "tr", 34);
  }
}
function SinergiaWidgetTagSettingsComponent_div_19_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 35)(1, "span");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](3, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](3, 1, "sinergia-client.w-to-do-list.label-no-element"));
  }
}
function SinergiaWidgetTagSettingsComponent_div_20_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div")(1, "div", 36);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](2, "mat-progress-spinner", 37);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaWidgetTagSettingsComponent {
  /**
   * Widget setting tags
   * @constructor
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {MatDialog} _matDialog
   * @param {SinergiaSettingsHttpService} _zSettingsHttpSrv
   */
  constructor(_zStoreSrv, _zLocaleSrv, _zUtilitiesSrv, _matDialog, _zSettingsHttpSrv) {
    this._zStoreSrv = _zStoreSrv;
    this._zLocaleSrv = _zLocaleSrv;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._matDialog = _matDialog;
    this._zSettingsHttpSrv = _zSettingsHttpSrv;
    // init variables
    this.subscriptionCollection = {};
    this.tableConfig = [];
    this.filteredValue = '';
    this.entityName = 'tag';
    // set current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    // init dataSource of the table
    this.tagList = new _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatTableDataSource();
    this.tableConfig = (0,lodash__WEBPACK_IMPORTED_MODULE_4__.cloneDeep)(_config_config__WEBPACK_IMPORTED_MODULE_0__.TAG_TABLE_CONFIG);
    this.displayedColumns = Object.values(this.tableConfig).filter(elem => elem.visible === '1').map(elem => elem.name);
    // add column for delete tag
    this.tableConfig.iconAction_delete = _config_config__WEBPACK_IMPORTED_MODULE_1__.ZW_DELETE_ICON_ACTION_COL_CONFIG;
    this.displayedColumns.push('iconAction_delete');
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    this.getTagsAll();
  }
  ngAfterViewInit() {
    // init sort of the table
    this.tagList.sort = this.tagSortTable;
    // allows sorting  case-insensitive
    this.tagList.sortingDataAccessor = (element, sortHeaderId) => this.getPropertyValue(element, sortHeaderId);
    // init filter of the table
    this.tagList.filterPredicate = (row, filteredValue) => {
      return this._zUtilitiesSrv.filterData(filteredValue, row, this.filteredColumns);
    };
  }
  ngAfterViewChecked() {
    // render sticky col style
    this.tagTable.updateStickyColumnStyles();
  }
  ngOnDestroy() {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Method to apply the sort on the fields of the column passed in input
   * @param {any} element - dataset
   * @param {any} sortHeaderId - campo su cui deve essere effettuata la ricerca
   * @return {string | number}
   */
  getPropertyValue(element, sortHeaderId) {
    const value = this._zUtilitiesSrv.getObjValue(element[sortHeaderId]);
    return typeof value === 'string' ? value.toLocaleLowerCase() : value.toString();
  }
  /**
   * Apply the filter
   * @param {Event} event
   */
  applyFilter(event) {
    // get cols to filter
    this.filteredColumns = Object.values(this.tableConfig).filter(elem => elem.visible === '1');
    this.tagList.filter = this.filteredValue.trim().toLowerCase();
  }
  /**
   * Hidden icon for clear input search
   * @return boolean
   */
  doClearIconHidden() {
    return !this.InsertTagValue || this.InsertTagValue === '';
  }
  /**
   * Clear input search
   */
  doClearInputSearch() {
    this.InsertTagValue = '';
  }
  /**
   * Clear filter value of the table
   */
  doClearFilterValue() {
    this.filteredValue = '';
    this.applyFilter(null);
  }
  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  doClearFilterIconHidden() {
    return !this.filteredValue;
  }
  /**
   * View info in switchDefault case (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   * @return {string | boolean | number}
   */
  doViewAsText(value) {
    return this._zUtilitiesSrv.getObjValue(value);
  }
  /**
   * Remove selected tag
   * @param {any} tag
   */
  doGetTagRemove(tag) {
    this.subscriptionCollection.getTagRemove = this._zSettingsHttpSrv.getTagRemove(tag.jcrUUID).subscribe(response => {
      this.getTagsAll();
    });
  }
  /**
   * Get tags list
   */
  getTagsAll() {
    // set condition for view spinner
    this.isLoading = true;
    //   // do rest for results
    this.subscriptionCollection.getTagsAll = this._zSettingsHttpSrv.getTagsAll().subscribe(response => {
      this.tagList.data = response;
      // set condition stop spinner
      this.isLoading = false;
    }, error => {
      // set condition stop spinner
      this.isLoading = false;
    });
  }
  /**
   * Dialog add new TAG
   */
  newTag() {
    const config = _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_2__.ZW_ADD_TAG_DIALOG_CONFIG;
    const addNewTagDialogRef = this._matDialog.open(_sinergia_new_tag_sinergia_new_tag_component__WEBPACK_IMPORTED_MODULE_5__.SinergiaNewTagComponent, config);
    addNewTagDialogRef.afterClosed().subscribe(result => {
      if (!!result) {
        this.getTagsAll();
      }
    });
  }
  /**
   * Dialog delete TAG
   * @param {any} tag
   */
  deleteTag(tag) {
    const config = (0,lodash__WEBPACK_IMPORTED_MODULE_4__.cloneDeep)(_sinergia_common_config_config__WEBPACK_IMPORTED_MODULE_3__.Z_CONFIRM_DIALOG_CONFIG);
    config.panelClass = 'sinergia-widget-confirm-tag-dialog__container';
    config.data = {
      title: 'sinergia-settings.tags-settings.delete-tag.title',
      message: {
        it: '<p>Rimuovere il TAG <span class=\"zs-font-weight--600\">{nome-tag}</span> dai <span class=\"zs-font-weight--600\">{numero-item}</span> Item?</p>',
        en: '<p>Delete TAG <span class=\"zs-font-weight--600\">{nome-tag}</span> from <span class=\"zs-font-weight--600\">{numero-item}</span> Items?</p>'
      },
      labelButtonConfim: 'sinergia-settings.tags-settings.delete-tag.confim-delete-single-file.buttonConfim',
      styleButtonConfim: ''
    };
    config.data.message.it = config.data.message.it.replace('{nome-tag}', tag.name);
    config.data.message.en = config.data.message.en.replace('{nome-tag}', tag.name);
    config.data.message.it = config.data.message.it.replace('{numero-item}', tag.itemCount);
    config.data.message.en = config.data.message.en.replace('{numero-item}', tag.itemCount);
    const confirmDialogRef = this._matDialog.open(_sinergia_common_components_sinergia_confirm_dialog_sinergia_widget_confirm_dialog_component__WEBPACK_IMPORTED_MODULE_6__.SinergiaWidgetConfirmDialogComponent, config);
    confirmDialogRef.afterClosed().subscribe(result => {
      if (!!result) {
        this.doGetTagRemove(tag);
      }
    });
  }
  static {
    this.ɵfac = function SinergiaWidgetTagSettingsComponent_Factory(t) {
      return new (t || SinergiaWidgetTagSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_8__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_9__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_13__.MatDialog), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_10__.SinergiaSettingsHttpService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdefineComponent"]({
      type: SinergiaWidgetTagSettingsComponent,
      selectors: [["sinergia-widget-tag-settings"]],
      viewQuery: function SinergiaWidgetTagSettingsComponent_Query(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵviewQuery"](_angular_material_sort__WEBPACK_IMPORTED_MODULE_14__.MatSort, 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵviewQuery"](_c0, 5);
        }
        if (rf & 2) {
          let _t;
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵqueryRefresh"](_t = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵloadQuery"]()) && (ctx.tagSortTable = _t.first);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵqueryRefresh"](_t = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵloadQuery"]()) && (ctx.tagTable = _t.first);
        }
      },
      decls: 25,
      vars: 14,
      consts: [["tagTable", ""], [1, "position-relative", "h-100"], [1, "w-100", "p-2"], [1, "row", "w-100", "m-0", "py-2", 3, "hidden"], [1, "sinergia-item-assets--header-container", "w-100", "p-0", "m-0"], [1, "my-auto", "ms-auto", "px-3", "py-2", "w-75", "zs-max-width--400"], [1, "sinergia-container__filter-table", "d-flex", "align-items-center", "float-end", "zs-bg-white", "rounded"], [1, "mx-1"], ["type", "text", 1, "sinergia-details__filter-input", 3, "ngModelChange", "placeholder", "ngModel"], [1, "sinergia-cursor--pointer", "mx-1", 3, "click", "keydown.enter", "hidden", "tabIndex"], [1, "zs-scrollbar", "w-100"], [1, "sinergia__width-fixed-cell"], ["role", "table", "mat-table", "", "matSort", "", 1, "w-100", "sinergia-table", 3, "dataSource"], [3, "matColumnDef", "sticky", "stickyEnd", 4, "ngFor", "ngForOf"], ["mat-header-row", "", 4, "matHeaderRowDef", "matHeaderRowDefSticky"], ["mat-row", "", 4, "matRowDef", "matRowDefColumns"], ["class", "text-center pt-3", 4, "ngIf"], [4, "ngIf"], [1, "position-absolute", "bottom-0", "end-0", "mb-3", "me-3", "zs-zindex__1010"], ["role", "button", "mat-mini-fab", "", 1, "mat-medium-fab", "mat-elevation-z0", "zs-bg-orange", 3, "click"], [3, "matColumnDef", "sticky", "stickyEnd"], ["mat-header-cell", "", "mat-sort-header", "", 3, "disabled", "ngSwitch", "ngClass", 4, "matHeaderCellDef"], ["mat-cell", "", 3, "ngClass", "ngSwitch", 4, "matCellDef"], ["mat-header-cell", "", "mat-sort-header", "", 3, "disabled", "ngSwitch", "ngClass"], ["class", "text-truncate float-end", 4, "ngSwitchCase"], ["class", "text-truncate", 3, "matTooltip", 4, "ngSwitchDefault"], [1, "text-truncate", "float-end"], [1, "text-truncate", 3, "matTooltip"], ["mat-cell", "", 3, "ngClass", "ngSwitch"], ["class", "d-flex align-items-center my-1", 4, "ngSwitchCase"], [1, "d-flex", "align-items-center", "my-1"], ["role", "button", "mat-icon-button", "", 1, "zs-size--48", 3, "click"], [1, "sinergia-cursor--pointer", "zs-text-color--carbongray"], ["mat-header-row", ""], ["mat-row", ""], [1, "text-center", "pt-3"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay", "zs-zindex__999"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaWidgetTagSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵgetCurrentView"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "div", 1)(1, "div", 2)(2, "div", 3)(3, "div", 4)(4, "div", 5)(5, "div", 6)(6, "mat-icon", 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](7, "search");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](8, "input", 8);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](9, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtwoWayListener"]("ngModelChange", function SinergiaWidgetTagSettingsComponent_Template_input_ngModelChange_8_listener($event) {
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtwoWayBindingSet"](ctx.filteredValue, $event) || (ctx.filteredValue = $event);
            return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"]($event);
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("ngModelChange", function SinergiaWidgetTagSettingsComponent_Template_input_ngModelChange_8_listener($event) {
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx.applyFilter($event));
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](10, "mat-icon", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaWidgetTagSettingsComponent_Template_mat_icon_click_10_listener() {
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx.doClearFilterValue());
          })("keydown.enter", function SinergiaWidgetTagSettingsComponent_Template_mat_icon_keydown_enter_10_listener() {
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx.doClearFilterValue());
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](11, "close");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](12, "div", 10)(13, "div", 11)(14, "table", 12, 0);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](16, SinergiaWidgetTagSettingsComponent_ng_container_16_Template, 3, 3, "ng-container", 13)(17, SinergiaWidgetTagSettingsComponent_tr_17_Template, 1, 0, "tr", 14)(18, SinergiaWidgetTagSettingsComponent_tr_18_Template, 1, 0, "tr", 15);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](19, SinergiaWidgetTagSettingsComponent_div_19_Template, 4, 3, "div", 16);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](20, SinergiaWidgetTagSettingsComponent_div_20_Template, 3, 1, "div", 17);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](21, "div", 18)(22, "button", 19);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaWidgetTagSettingsComponent_Template_button_click_22_listener() {
            _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx.newTag());
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](23, "mat-icon");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](24, "add");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("hidden", ctx.isLoading);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](6);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("placeholder", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](9, 12, "sinergia-settings.tags-settings.filter.placeholder"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtwoWayProperty"]("ngModel", ctx.filteredValue);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("hidden", ctx.doClearFilterIconHidden())("tabIndex", 0);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("dataSource", ctx.tagList);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngForOf", ctx.displayedColumns);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("matHeaderRowDef", ctx.displayedColumns)("matHeaderRowDefSticky", true);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("matRowDefColumns", ctx.displayedColumns);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngIf", ctx.tagList.data.length === 0 && !ctx.isLoading);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngIf", ctx.isLoading);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_15__.NgClass, _angular_common__WEBPACK_IMPORTED_MODULE_15__.NgForOf, _angular_common__WEBPACK_IMPORTED_MODULE_15__.NgIf, _angular_common__WEBPACK_IMPORTED_MODULE_15__.NgSwitch, _angular_common__WEBPACK_IMPORTED_MODULE_15__.NgSwitchCase, _angular_common__WEBPACK_IMPORTED_MODULE_15__.NgSwitchDefault, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.DefaultValueAccessor, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.NgControlStatus, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.NgModel, _angular_material_icon__WEBPACK_IMPORTED_MODULE_17__.MatIcon, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatIconButton, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatMiniFabButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_19__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_20__.MatProgressSpinner, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatTable, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatHeaderCellDef, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatHeaderRowDef, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatColumnDef, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatCellDef, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatRowDef, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatHeaderCell, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatCell, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatHeaderRow, _angular_material_table__WEBPACK_IMPORTED_MODULE_12__.MatRow, _angular_material_sort__WEBPACK_IMPORTED_MODULE_14__.MatSort, _angular_material_sort__WEBPACK_IMPORTED_MODULE_14__.MatSortHeader, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_21__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 79092:
/*!***********************************************************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/components/sinergia-widget-user-profile-settings/sinergia-widget-user-profile-settings.component.ts ***!
  \***********************************************************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaWidgetUserProfileSettingsComponent: () => (/* binding */ SinergiaWidgetUserProfileSettingsComponent)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_material_icon__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/material/icon */ 93840);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! @angular/material/progress-spinner */ 41134);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @ngx-translate/core */ 597);
// const












const _c0 = ["inputFile"];
function SinergiaWidgetUserProfileSettingsComponent_div_18_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div", 21);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](1, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](2, "h1", 22)(3, "span", 23);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](4, " person ");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](1, 1, "sinergia-client.header.profile-tooltip"));
  }
}
function SinergiaWidgetUserProfileSettingsComponent_div_19_Template(rf, ctx) {
  if (rf & 1) {
    const _r2 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div", 24);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](1, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵlistener"]("keydown.enter", function SinergiaWidgetUserProfileSettingsComponent_div_19_Template_div_keydown_enter_0_listener() {
      _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵrestoreView"](_r2);
      const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵresetView"](ctx_r2.uploadFile());
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](2, "span", 25);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](3, " account_circle ");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    const ctx_r2 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵstyleProp"]("background-image", "url(" + ctx_r2.img + ")");
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](1, 4, "sinergia-client.header.profile-tooltip"));
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("hidden", ctx_r2.hasProfileImage);
  }
}
function SinergiaWidgetUserProfileSettingsComponent_div_31_Template(rf, ctx) {
  if (rf & 1) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div")(1, "div", 26);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelement"](2, "mat-progress-spinner", 27);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
    _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("diameter", 50);
  }
}
class SinergiaWidgetUserProfileSettingsComponent {
  /**
   * Sinergia widget user profile settings
   * @constructor
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   */
  constructor(_zUtilitiesSrv, zLocaleSrv, _zStoreSrv, zSettingsHttpSrv) {
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this.zLocaleSrv = zLocaleSrv;
    this._zStoreSrv = _zStoreSrv;
    this.zSettingsHttpSrv = zSettingsHttpSrv;
    // init variables
    this.subscriptionCollection = {};
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get user data
    this.getUser();
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {}
  ngOnDestroy() {
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Get data user
   */
  getUser() {
    // set condition for view spinner
    this.isLoading = true;
    // select name  profile for linguage
    this.user = this._zStoreSrv.getAuth('user');
    this.img = 'data:image/gif;base64,' + this.user.image;
    this.hasProfileImage = !!this.user.image;
    // provide user initials if he has profile image
    if (!this.hasProfileImage) {
      this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
    }
    // set condition stop spinner
    this.isLoading = false;
  }
  /**
   * Open window for upload new avatar
   */
  uploadFile() {
    this.inputFile.nativeElement.click();
  }
  /**
   * Upload avatar
   * @param event
   */
  uploadAvatar(event) {
    this.avatar = null;
    this.isLoading = true;
    if (event.target.files[0].size > _config_config__WEBPACK_IMPORTED_MODULE_0__.MAX_SIZE_AVATAR) {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_MESSAGE_SIZE_ACCEPTED);
    } else if (!_config_config__WEBPACK_IMPORTED_MODULE_0__.ACCEPTED_FORMAT_AVATAR.includes(event.target.files[0].type)) {
      this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED);
    } else {
      let img = new Image();
      let reader = new FileReader();
      img.src = window.URL.createObjectURL(event.target.files[0]);
      reader.readAsDataURL(event.target.files[0]);
      reader.onload = () => {
        const width = img.naturalWidth;
        const height = img.naturalHeight;
        window.URL.revokeObjectURL(img.src);
        console.log(width + '*' + height);
        if (width > 78 || height > 78) {
          this._zUtilitiesSrv.viewSnackBar('error', _config_config__WEBPACK_IMPORTED_MODULE_0__.ERROR_MESSAGE_SIZE_78_PX);
        } else {
          this.avatar = event.target.files[0];
          this.onFileChange(event);
        }
        this.isLoading = false;
      };
    }
  }
  /**
   * Method for view img upload from file system
   * @param {any} event
   */
  onFileChange(event) {
    if (event.target.files && event.target.files[0]) {
      const reader = new FileReader();
      reader.onload = e => {
        // upload img
        this.user.image = e.target.result;
        this.img = this.user.image;
        this.hasProfileImage = !!this.user.image;
        // provide user initials if he has profile image
        if (!this.hasProfileImage) {
          this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
        }
      };
      reader.readAsDataURL(event.target.files[0]);
    }
  }
  /**
   * Method for upload avatar
   * @param {MouseEvent} $event
   */
  sendAvatar($event) {
    if (!!this.avatar) {
      // set condition for view spinner
      this.isLoading = true;
      this.subscriptionCollection.getConfigUser = this.zSettingsHttpSrv.getUserAvatar(this.avatar).subscribe(response => {
        this._zStoreSrv.setAuth('user', response);
        this.avatar = null;
        // set condition stop spinner
        this.isLoading = false;
      }, error => {
        // set condition stop spinner
        this.isLoading = false;
      });
    }
  }
  static {
    this.ɵfac = function SinergiaWidgetUserProfileSettingsComponent_Factory(t) {
      return new (t || SinergiaWidgetUserProfileSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_1__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_3__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_4__.SinergiaSettingsHttpService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵdefineComponent"]({
      type: SinergiaWidgetUserProfileSettingsComponent,
      selectors: [["sinergia-widget-user-profile-settings"]],
      viewQuery: function SinergiaWidgetUserProfileSettingsComponent_Query(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵviewQuery"](_c0, 5);
        }
        if (rf & 2) {
          let _t;
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵqueryRefresh"](_t = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵloadQuery"]()) && (ctx.inputFile = _t.first);
        }
      },
      decls: 32,
      vars: 20,
      consts: [["inputFile", ""], [1, "container-fluid", "position-relative", "h-100"], [1, "row"], [1, "container-fluid", "mt-5"], [1, "px-4", "zs-font-size--14", "zs-font-weight--700"], [1, "container-fluid", "mb-5", "p-0"], [1, "row", "mt-md-4", "d-flex", "align-items-center", "px-5"], [1, "col-12", "col-lg-1", "col-md-12", "col-sm-12"], [1, "col-12", "col-lg-2", "col-md-3", "col-sm-8"], [1, "zs-font-size--14", "zs-font-weight--700", "mb-1"], [1, "col-12", "col-lg-2", "col-md-4", "col-sm-8", "d-flex", "align-items-center"], [1, "d-flex", "flex-column"], ["class", "zs-profile__circle-rounded--80 zs-bg-aluminium zs-text-color--white zs-align-items--center-o-v", 3, "matTooltip", 4, "ngIf"], ["class", "zs-profile__circle-rounded--80 zs-img__bg-size--cover zs-bg-silver zs-text-color--white zs-align-items--center-o-v mat-elevation-z0 ", 3, "matTooltip", "background-image", "keydown.enter", 4, "ngIf"], [1, "zs-width--40", "zs-height--40", "zs-borders__border-radius--50", "zs-align-items--center-o-v", "zs-mt--less24", "ms-5"], ["mat-mini-fab", "", 1, "zs-bg-whitesmoke", "mat-elevation-z0", 3, "click"], ["type", "file", "type", "file", "accept", ".JPG,.png, .jpeg", "placeholder", "Cambia Immagine", 3, "change", "hidden"], [1, "zs-text-color--carbongray"], [1, "col-md-2", "col-sm-12", "mt-5", "mt-lg-0"], ["mat-flat-button", "", "color", "primary", 1, "text-uppercase", "zs-letter-spacing--05", "ms-1", 3, "click", "matTooltip", "disabled"], [4, "ngIf"], [1, "zs-profile__circle-rounded--80", "zs-bg-aluminium", "zs-text-color--white", "zs-align-items--center-o-v", 3, "matTooltip"], [1, "zs-font-size--24", "zs-align-items--center-o-v", "m-0"], [1, "material-icons", "zs-font-size--48"], [1, "zs-profile__circle-rounded--80", "zs-img__bg-size--cover", "zs-bg-silver", "zs-text-color--white", "zs-align-items--center-o-v", "mat-elevation-z0", 3, "keydown.enter", "matTooltip"], [1, "material-icons", "zs-font-size--64", 3, "hidden"], [1, "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", "w-100", "h-100", "zs-bg-overlay"], ["strokeWidth", "2", "color", "primary", "mode", "indeterminate", 1, "mx-auto", "position-absolute", "zs-position-top--50", "zs-position-start--50", "zs-position-translate--middle", 3, "diameter"]],
      template: function SinergiaWidgetUserProfileSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵgetCurrentView"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](0, "div", 1)(1, "div", 2)(2, "div", 3)(3, "p", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](5, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](6, "div", 5)(7, "div", 6);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelement"](8, "div", 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](9, "div", 8)(10, "p", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](11);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](12, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](13, "p");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](14);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](15, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](16, "div", 10)(17, "section", 11);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtemplate"](18, SinergiaWidgetUserProfileSettingsComponent_div_18_Template, 5, 3, "div", 12)(19, SinergiaWidgetUserProfileSettingsComponent_div_19_Template, 4, 6, "div", 13);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](20, "div", 14)(21, "button", 15);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵlistener"]("click", function SinergiaWidgetUserProfileSettingsComponent_Template_button_click_21_listener() {
            _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵresetView"](ctx.uploadFile());
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](22, "input", 16, 0);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵlistener"]("change", function SinergiaWidgetUserProfileSettingsComponent_Template_input_change_22_listener($event) {
            _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵresetView"](ctx.uploadAvatar($event));
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](24, "mat-icon", 17);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](25, "edit");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementStart"](26, "div", 18)(27, "button", 19);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](28, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵlistener"]("click", function SinergiaWidgetUserProfileSettingsComponent_Template_button_click_27_listener($event) {
            _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵrestoreView"](_r1);
            return _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵresetView"](ctx.sendAvatar($event));
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtext"](29);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipe"](30, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]()()()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtemplate"](31, SinergiaWidgetUserProfileSettingsComponent_div_31_Template, 3, 1, "div", 20);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵelementEnd"]();
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](5, 10, "sinergia-settings.user-profile-settings.title"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](7);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](12, 12, "sinergia-settings.user-profile-settings.change-image.title"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](15, 14, "sinergia-settings.user-profile-settings.change-image.description"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("ngIf", !ctx.hasProfileImage);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("ngIf", ctx.hasProfileImage);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("hidden", true);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](5);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](28, 16, "sinergia-settings.change-password-settings.save.button"));
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("disabled", !ctx.avatar);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵpipeBind1"](30, 18, "sinergia-settings.change-password-settings.save.button"), " ");
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_5__["ɵɵproperty"]("ngIf", ctx.isLoading);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_6__.NgIf, _angular_material_icon__WEBPACK_IMPORTED_MODULE_7__.MatIcon, _angular_material_button__WEBPACK_IMPORTED_MODULE_8__.MatButton, _angular_material_button__WEBPACK_IMPORTED_MODULE_8__.MatMiniFabButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_9__.MatTooltip, _angular_material_progress_spinner__WEBPACK_IMPORTED_MODULE_10__.MatProgressSpinner, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_11__.TranslatePipe],
      styles: ["/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbXSwibmFtZXMiOltdLCJtYXBwaW5ncyI6IiIsInNvdXJjZVJvb3QiOiIifQ== */"]
    });
  }
}

/***/ }),

/***/ 90180:
/*!************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/config/config.ts ***!
  \************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   ACCEPTED_FORMAT_AVATAR: () => (/* binding */ ACCEPTED_FORMAT_AVATAR),
/* harmony export */   CHANGE_PASSWORD_PATH_ID: () => (/* binding */ CHANGE_PASSWORD_PATH_ID),
/* harmony export */   CONFIG_SETTINGS_NOTIFICATION: () => (/* binding */ CONFIG_SETTINGS_NOTIFICATION),
/* harmony export */   ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED: () => (/* binding */ ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED),
/* harmony export */   ERROR_MESSAGE_SIZE_78_PX: () => (/* binding */ ERROR_MESSAGE_SIZE_78_PX),
/* harmony export */   ERROR_MESSAGE_SIZE_ACCEPTED: () => (/* binding */ ERROR_MESSAGE_SIZE_ACCEPTED),
/* harmony export */   GENERAL_PATH_ID: () => (/* binding */ GENERAL_PATH_ID),
/* harmony export */   MAX_SIZE_AVATAR: () => (/* binding */ MAX_SIZE_AVATAR),
/* harmony export */   NEW_TAG_CONFIG: () => (/* binding */ NEW_TAG_CONFIG),
/* harmony export */   NOTIFICATION_PATH_ID: () => (/* binding */ NOTIFICATION_PATH_ID),
/* harmony export */   POST_TAG_ERROR_MESSAGE: () => (/* binding */ POST_TAG_ERROR_MESSAGE),
/* harmony export */   SETTINGS_NOTIFICATIONS_EXPIRATION: () => (/* binding */ SETTINGS_NOTIFICATIONS_EXPIRATION),
/* harmony export */   SETTINGS_NOTIFICATIONS_QUANTITY: () => (/* binding */ SETTINGS_NOTIFICATIONS_QUANTITY),
/* harmony export */   SETTINGS_TABS: () => (/* binding */ SETTINGS_TABS),
/* harmony export */   SETTING_CHANGEPASSWORD_FIELDS: () => (/* binding */ SETTING_CHANGEPASSWORD_FIELDS),
/* harmony export */   SETTING_GENERAL_FIELDS: () => (/* binding */ SETTING_GENERAL_FIELDS),
/* harmony export */   SETTING_NOTIFICATIONS_FIELDS: () => (/* binding */ SETTING_NOTIFICATIONS_FIELDS),
/* harmony export */   TAG_PATH_ID: () => (/* binding */ TAG_PATH_ID),
/* harmony export */   TAG_TABLE_CONFIG: () => (/* binding */ TAG_TABLE_CONFIG),
/* harmony export */   USERPROFILE_ERROR_FORM: () => (/* binding */ USERPROFILE_ERROR_FORM),
/* harmony export */   USER_PROFILE_PATH_ID: () => (/* binding */ USER_PROFILE_PATH_ID)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../config/config */ 27583);

// Path
const GENERAL_PATH_ID = 'general/:id';
const USER_PROFILE_PATH_ID = 'user-profile/:id';
const CHANGE_PASSWORD_PATH_ID = 'change-password/:id';
const NOTIFICATION_PATH_ID = 'notifications/:id';
const TAG_PATH_ID = 'tag/:id';
// tabs of the setings
const SETTINGS_TABS = [{
  id: null,
  name: null,
  labelMultilingual: {
    it: 'sinergia-settings.general-tab',
    en: 'sinergia-settings.general-tab'
  },
  path: _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_GENERAL_PATH
}, {
  id: null,
  name: null,
  labelMultilingual: {
    it: 'sinergia-settings.profile-tab',
    en: 'sinergia-settings.profile-tab'
  },
  path: _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_PROFILE_PATH
}, {
  id: null,
  name: null,
  labelMultilingual: {
    it: 'sinergia-settings.change-password-tab',
    en: 'sinergia-settings.change-password-tab'
  },
  path: _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_CHANGE_PASSWORD_PATH
}, {
  id: null,
  name: null,
  labelMultilingual: {
    it: 'sinergia-settings.notifications-tab',
    en: 'sinergia-settings.notifications-tab'
  },
  path: _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_NOTIFICATIONS_PATH
}, {
  id: null,
  name: null,
  labelMultilingual: {
    it: 'sinergia-settings.tags-tab',
    en: 'sinergia-settings.tags-tab'
  },
  path: _config_config__WEBPACK_IMPORTED_MODULE_0__.SETTINGS_TAG_PATH
}];
// configuration for User Profile Form
const SETTING_CHANGEPASSWORD_FIELDS = [{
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
// Message error for User Profile Form
const USERPROFILE_ERROR_FORM = {
  invalidInformation: {
    it: 'Informazione non valida',
    en: 'Invalid information'
  },
  newPasswordMatch: {
    it: 'Le password devono coincidere',
    en: 'Passwords must match'
  },
  requiredField: {
    it: 'Campo obbligatorio',
    en: 'Required field'
  }
};
// configuration for Notifications Form
const SETTING_NOTIFICATIONS_FIELDS = [{
  type: 'select',
  name: 'notificationQuantityMax',
  entityComponentFormConfig: {
    validator: ''
  },
  permissions: {
    writable: true
  },
  entityComponentWidget: {
    type: 'select'
  }
}, {
  type: 'select',
  name: 'notificationQuantityValidity',
  entityComponentFormConfig: {
    validator: ''
  },
  permissions: {
    writable: true
  },
  entityComponentWidget: {
    type: 'select'
  }
}];
// Value for Notifications quantity
const SETTINGS_NOTIFICATIONS_QUANTITY = [100, 300, 500, 1000];
// Value for config Notifications quantity
const CONFIG_SETTINGS_NOTIFICATION = {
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
};
// Value for Notifications expiration
const SETTINGS_NOTIFICATIONS_EXPIRATION = [1, 3, 6];
// configuration for General Form
const SETTING_GENERAL_FIELDS = [{
  type: 'select',
  name: 'language',
  entityComponentFormConfig: {
    validator: ''
  },
  entityComponentWidget: {
    type: 'select'
  },
  permissions: {
    writable: true
  }
}];
const POST_TAG_ERROR_MESSAGE = {
  it: 'Non è possibile aggiungere questo tag. Per inserire un favorito utilizzare l\'apposita funzionalità.',
  en: 'It is not possible to add this tag. To insert a favorite use the appropriate function.'
};
// table configuration of settings tag
const TAG_TABLE_CONFIG = {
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
const NEW_TAG_CONFIG = [{
  entityComponentWidget: {
    type: 'input'
  },
  entityComponentFormConfig: {
    type: 'string',
    validator: 'required',
    placeholderMultilingual: {
      it: 'Nome Tag',
      en: 'Name Tag'
    }
  },
  name: 'nomeTag',
  permissions: {
    writable: true
  },
  labelMultilingual: {
    it: 'Nome Tag',
    en: 'Name Tag'
  },
  inputType: 'text'
}];
// error message unsupported file
const ERROR_MESSAGE_FORMAT_AVATAR_ACCEPTED = {
  it: 'Si prega di inserire formato di file accettato.',
  en: 'Please enter accepted file format.'
};
// error message unsupported file
const ERROR_MESSAGE_SIZE_ACCEPTED = {
  it: 'Si prega di inserire file con dimensione massima 2MB.',
  en: 'Please insert files with a maximum size of 2MB.'
};
// error message unsupported file
const ERROR_MESSAGE_SIZE_78_PX = {
  it: 'Si prega di inserire file con della grandezza di 78 * 78 px.',
  en: 'Please insert the file with the size of 78 * 78 px.'
};
// max size avatar 2MB
const MAX_SIZE_AVATAR = 2097152;
// accepted format avatar
const ACCEPTED_FORMAT_AVATAR = ["image/jpeg", "image/png", "image/.JPG"];

/***/ }),

/***/ 7784:
/*!*******************************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/containers/sinergia-settings/sinergia-settings.component.ts ***!
  \*******************************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaSettingsComponent: () => (/* binding */ SinergiaSettingsComponent)
/* harmony export */ });
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _sinergia_common_components_sinergia_widget_profile_sinergia_widget_profile_component__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-widget-profile/sinergia-widget-profile.component */ 35780);
/* harmony import */ var _sinergia_common_components_sinergia_widget_notifications_sinergia_widget_notifications_component__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../sinergia-common/components/sinergia-widget-notifications/sinergia-widget-notifications.component */ 44384);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../config/config */ 90180);
/* harmony import */ var _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../../../sinergia-client/config/config */ 9414);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../../../../config/config */ 27583);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! rxjs/operators */ 51567);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! rxjs */ 14876);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ../../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _angular_material_dialog__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/material/dialog */ 12587);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ../../services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-utilities.service */ 45236);
/* harmony import */ var _services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ../../../../services/sinergia-store.service */ 92834);
/* harmony import */ var _sinergia_common_services_sinergia_common_http_service__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ../../../sinergia-common/services/sinergia-common-http.service */ 8532);
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ../../../../services/sinergia.service */ 6414);
/* harmony import */ var _angular_material_icon__WEBPACK_IMPORTED_MODULE_17__ = __webpack_require__(/*! @angular/material/icon */ 93840);
/* harmony import */ var _angular_material_button__WEBPACK_IMPORTED_MODULE_18__ = __webpack_require__(/*! @angular/material/button */ 84175);
/* harmony import */ var _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_19__ = __webpack_require__(/*! @angular/material/tooltip */ 80640);
/* harmony import */ var _angular_material_toolbar__WEBPACK_IMPORTED_MODULE_20__ = __webpack_require__(/*! @angular/material/toolbar */ 39552);
/* harmony import */ var _angular_material_badge__WEBPACK_IMPORTED_MODULE_21__ = __webpack_require__(/*! @angular/material/badge */ 16256);
/* harmony import */ var _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__ = __webpack_require__(/*! @ngx-translate/core */ 597);

// components


// Const



// ext lib


















function SinergiaSettingsComponent_button_17_Template(rf, ctx) {
  if (rf & 1) {
    const _r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "button", 18);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](1, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaSettingsComponent_button_17_Template_button_click_0_listener($event) {
      _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r1);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx_r1.doOpenProfile($event));
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](2, "h1", 19);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
  }
  if (rf & 2) {
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](1, 2, "sinergia-client.header.profile-tooltip"));
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](3);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate1"](" ", ctx_r1.userInitials, " ");
  }
}
function SinergiaSettingsComponent_button_18_Template(rf, ctx) {
  if (rf & 1) {
    const _r3 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "button", 20);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](1, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaSettingsComponent_button_18_Template_button_click_0_listener($event) {
      _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r3);
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx_r1.doOpenProfile($event));
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵstyleProp"]("background-image", "url(" + ctx_r1.imgAvatar + ")");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](1, 3, "sinergia-client.header.profile-tooltip"));
  }
}
function SinergiaSettingsComponent_button_21_Template(rf, ctx) {
  if (rf & 1) {
    const _r4 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵgetCurrentView"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "button", 21);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaSettingsComponent_button_21_Template_button_click_0_listener() {
      const tab_r5 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵrestoreView"](_r4).$implicit;
      const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
      return _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵresetView"](ctx_r1.doViewSettingsContent(tab_r5));
    });
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](1);
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](2, "translate");
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
  }
  if (rf & 2) {
    const tab_r5 = ctx.$implicit;
    const ctx_r1 = _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵnextContext"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵclassProp"]("is-active", ctx_r1.isTabActive(tab_r5));
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵattribute"]("aria-selected", ctx_r1.isTabActive(tab_r5));
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
    _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate1"](" ", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](2, 4, tab_r5.labelMultilingual[ctx_r1.language]), " ");
  }
}
class SinergiaSettingsComponent {
  /**
   * Settings module container
   * @constructor
   * @param {Router} _router
   * @param activatedRoute
   * @param {SinergiaLocaleService} zLocaleSrv - REST api of sinergia client
   * @param {MatDialog} matDialog
   * @param {SinergiaSettingsHttpService} zSettingsHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv - Common service
   * @param {SinergiaStoreService} _zStoreSrv - Manage sinergia store
   * @param {SinergiaCommonHttpService} zViewHttpSrv
   * @param {Location} location
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(_router, activatedRoute, zLocaleSrv, matDialog, zSettingsHttpSrv, _zUtilitiesSrv, _zStoreSrv, zViewHttpSrv, location, _sinergiaSrv) {
    this._router = _router;
    this.activatedRoute = activatedRoute;
    this.zLocaleSrv = zLocaleSrv;
    this.matDialog = matDialog;
    this.zSettingsHttpSrv = zSettingsHttpSrv;
    this._zUtilitiesSrv = _zUtilitiesSrv;
    this._zStoreSrv = _zStoreSrv;
    this.zViewHttpSrv = zViewHttpSrv;
    this.location = location;
    this._sinergiaSrv = _sinergiaSrv;
    // timer Notifications Unread
    this.timerNotificationsUnread = (0,rxjs__WEBPACK_IMPORTED_MODULE_12__.timer)(0, _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_3__.COUNT_TIMER);
    // init variables
    this.subscriptionCollection = {};
    this.hasProfileImage = false;
    this.userInitials = '';
    this.leaveSettingsFlag = false;
    // get current language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // get data user
    this.getUser();
    this.tabs = _config_config__WEBPACK_IMPORTED_MODULE_2__.SETTINGS_TABS;
    const urlParts = this._router.url.split('/');
    const uuid = urlParts[urlParts.length - 1];
    const path = this._router.url.substr(1, this._router.url.indexOf(uuid) - 2);
    this.activeTab = this.tabs.filter(elem => elem.path === path)[0];
    if (!this.activeTab) {
      this.activeTab = this.tabs[0];
      this._zStoreSrv.setCurrentStateProperty('activePath', this.activeTab.path + '/' + uuid);
    }
  }
  // Lifecycle hooks - Angular  (start)
  ngOnInit() {
    // emit 0 after 30 second getUnreadNotification
    this.subscriptionCollection.timerNotificationsUnread = this.timerNotificationsUnread.subscribe(val => this.getUnreadNotification());
    // subscription for updating current language
    this.subscriptionCollection.getConfig = this._zStoreSrv.getPropertySubject$(['clientConfig', 'locale']).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_13__.filter)(value => value !== null)).subscribe(response => {
      // get current language
      setTimeout(() => {
        this.language = this.zLocaleSrv.getCurrentLanguage();
      }, 2);
    });
    // subscription for updating user prifile info
    this.subscriptionCollection.getUsedProfile = this._zStoreSrv.getPropertySubject$(['auth', 'user']).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_13__.filter)(value => value !== null)).subscribe(response => {
      // reset avatar
      this.getUser();
    });
    // Router's events
    this.subscriptionCollection.routerEvent = this._router.events.pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_13__.filter)(event => event instanceof _angular_router__WEBPACK_IMPORTED_MODULE_14__.NavigationStart)).subscribe(event => {
      let urlParts = event.url.split('/');
      let uuid = urlParts[urlParts.length - 1];
      // @ts-ignore
      if (event.navigationTrigger === 'popstate') {
        // eventi generati dai pulsanti Back & Forward del browser
        // buffer current state
        this._zStoreSrv.bufferCurrentState();
        // @ts-ignore
        if (!this._zStoreSrv.getQueueState(uuid)) {
          // goto sinergia-client home
          this._sinergiaSrv.executeNavigate(_config_config__WEBPACK_IMPORTED_MODULE_4__.HOME_PATH);
          return;
        }
      }
      if (!this.leaveSettingsFlag) {
        this._zStoreSrv.storesState();
        this._zStoreSrv.bufferNavigationUUID(uuid);
      }
      // select the active tab
      let eventPath = event.url.substr(1, event.url.indexOf(uuid) - 2);
      this.activeTab = this.tabs.filter(elem => elem.path === eventPath)[0];
    });
  }
  ngOnDestroy() {
    // set in store returnUuidStateFromSettings for last UUID navigation
    this._zStoreSrv.setCurrentStateProperty('returnUuidStateFromSettings', undefined);
    // re-share the item state after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueItemStateCurrentValue();
    // re-share the filters (entityState) after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueEntitysStateCurrentValue();
    // re-share the configurations of the entities after browsing among the modules (subscriber initialized in the destroy sinergia-client)
    this._zStoreSrv.reissueEntitiesConfigValue();
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (fine)
  /**
   * Navigation from tabs
   * @param tab
   */
  doViewSettingsContent(tab) {
    this.activeTab = tab;
    this._zStoreSrv.bufferCurrentState();
    // set current path in the state
    this._sinergiaSrv.executeNavigate(tab.path);
  }
  /**
   * Go Back to the previous page
   */
  doViewPreviousPage() {
    // read returnUuidStateFromSettings from store
    const returnUuidStateFromSettings = this._zStoreSrv.getClientState('current').returnUuidStateFromSettings;
    this.leaveSettingsFlag = true;
    // if exist uuid state in queue
    if (!!returnUuidStateFromSettings && this._zStoreSrv.getQueueState(returnUuidStateFromSettings)) {
      // se c'è effettuo navigazione
      this._zStoreSrv.storesState();
      // store id navigation for the next state
      this._zStoreSrv.bufferNavigationUUID(returnUuidStateFromSettings);
      this._sinergiaSrv.executeNavigate(this._zStoreSrv.getClientState('current').activePath);
    } else {
      // goto sinergia-client home
      this._sinergiaSrv.executeNavigate(_config_config__WEBPACK_IMPORTED_MODULE_4__.HOME_PATH);
    }
  }
  /**
   * Metodo che verifica se tab e attiva
   * @param tab
   */
  isTabActive(tab) {
    return this.activeTab === tab; // confronto se hanno lo stesso puntatore (non c'e bisogno di utilizzare isEqual e cloonDeep)
  }
  /**
   * Expand Profile info
   * @param event
   */
  doOpenProfile(event) {
    const profileDialogRef = this.matDialog.open(_sinergia_common_components_sinergia_widget_profile_sinergia_widget_profile_component__WEBPACK_IMPORTED_MODULE_0__.SinergiaWidgetProfileComponent, _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_3__.ZW_PROFILE_DIALOG_CONFIG);
  }
  /**
   * View Search Input on small screen
   */
  doViewNotifications() {
    const notificationsDialogRef = this.matDialog.open(_sinergia_common_components_sinergia_widget_notifications_sinergia_widget_notifications_component__WEBPACK_IMPORTED_MODULE_1__.SinergiaWidgetNotificationsComponent, _sinergia_client_config_config__WEBPACK_IMPORTED_MODULE_3__.ZW_NOTIFICATIONS_DIALOG_CONFIG);
    notificationsDialogRef.afterClosed().subscribe(result => {
      // notification/unread (count)
      this.getUnreadNotification();
    });
  }
  /**
   * Get data user from store
   */
  getUser() {
    this.user = this._zStoreSrv.getAuth('user');
    this.imgAvatar = 'data:image/gif;base64,' + this.user.image;
    this.hasProfileImage = !!this.user.image;
    // provide user initials if he has profile image
    if (!this.hasProfileImage) {
      this.userInitials = this._zUtilitiesSrv.initialNameSurname(this.user.firstName, this.user.surname);
    }
  }
  /**
   * Get count unread notifications
   */
  getUnreadNotification() {
    this.subscriptionCollection.getNotificatiosUreadSCount = this.zViewHttpSrv.getNotificatiosUreadSCount().subscribe(response => {
      // If the number of unread notifications is greater than 9 then the badge is displayed '9+'
      if (response > 9) {
        this.numberNotification = '9+';
        // If there are no unread notifications, then the Badge is not displayed
      } else if (response === 0) {
        this.numberNotification = null;
      } else {
        this.numberNotification = response;
      }
    });
  }
  static {
    this.ɵfac = function SinergiaSettingsComponent_Factory(t) {
      return new (t || SinergiaSettingsComponent)(_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_14__.Router), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_router__WEBPACK_IMPORTED_MODULE_14__.ActivatedRoute), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_5__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_material_dialog__WEBPACK_IMPORTED_MODULE_15__.MatDialog), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_6__.SinergiaSettingsHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_7__.SinergiaUtilitiesService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_store_service__WEBPACK_IMPORTED_MODULE_8__.SinergiaStoreService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_sinergia_common_services_sinergia_common_http_service__WEBPACK_IMPORTED_MODULE_9__.SinergiaCommonHttpService), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_angular_common__WEBPACK_IMPORTED_MODULE_16__.Location), _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdirectiveInject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_10__.SinergiaService));
    };
  }
  static {
    this.ɵcmp = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵdefineComponent"]({
      type: SinergiaSettingsComponent,
      selectors: [["sinergia-settings"]],
      decls: 26,
      vars: 16,
      consts: [[1, "eu-set-head", "w-100", "d-flex", "justify-content-between"], [1, "h-100"], [1, "h-100", "w-100", "d-flex", "align-items-center"], ["role", "button", "mat-icon-button", "", 1, "zs-text-color--carbongray", "zs-icon__size--xxl", 3, "click"], [3, "matTooltip"], [1, "eu-set-title", "m-0", "ms-2"], [1, "d-flex"], ["role", "button", "mat-icon-button", "", 3, "click"], [1, "material-icons", "zs-text-color--carbongray", 3, "matTooltip", "matBadge"], [1, "d-flex", "flex-column", "mx-2"], ["role", "button", "mat-mini-fab", "", "class", "eu-set-avatar zs-align-items--center-o-v mat-elevation-z0 zs-img__bg-size--cover", 3, "matTooltip", "click", 4, "ngIf"], ["role", "button", "mat-mini-fab", "", "class", "zs-bg-darkblue zs-align-items--center-o-v mat-elevation-z0 zs-img__bg-size--cover", 3, "matTooltip", "background-image", "click", 4, "ngIf"], [1, "eu-set-page"], ["role", "tablist", 1, "eu-set-tabs"], ["type", "button", "role", "tab", 3, "is-active", "click", 4, "ngFor", "ngForOf"], [1, "eu-set-body", "zs-scrollbar"], [1, "eu-set-card"], [1, "position-fixed", "zs-height--48", "bottom-0", "w-100", "sinergia-footer", "zs-zindex__999"], ["role", "button", "mat-mini-fab", "", 1, "eu-set-avatar", "zs-align-items--center-o-v", "mat-elevation-z0", "zs-img__bg-size--cover", 3, "click", "matTooltip"], [1, "zs-align-items--center-o-v", "m-0"], ["role", "button", "mat-mini-fab", "", 1, "zs-bg-darkblue", "zs-align-items--center-o-v", "mat-elevation-z0", "zs-img__bg-size--cover", 3, "click", "matTooltip"], ["type", "button", "role", "tab", 3, "click"]],
      template: function SinergiaSettingsComponent_Template(rf, ctx) {
        if (rf & 1) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](0, "mat-toolbar", 0)(1, "div", 1)(2, "div", 2)(3, "button", 3);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](4, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaSettingsComponent_Template_button_click_3_listener() {
            return ctx.doViewPreviousPage();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](5, "mat-icon", 4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](6, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](7, "arrow_back");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](8, "span", 5);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](9);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](10, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](11, "div", 6)(12, "button", 7);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵlistener"]("click", function SinergiaSettingsComponent_Template_button_click_12_listener() {
            return ctx.doViewNotifications();
          });
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](13, "span", 8);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipe"](14, "translate");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtext"](15, "notifications");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](16, "div", 9);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](17, SinergiaSettingsComponent_button_17_Template, 4, 4, "button", 10)(18, SinergiaSettingsComponent_button_18_Template, 2, 5, "button", 11);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](19, "div", 12)(20, "nav", 13);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtemplate"](21, SinergiaSettingsComponent_button_21_Template, 3, 6, "button", 14);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementStart"](22, "div", 15)(23, "section", 16);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](24, "router-outlet");
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelementEnd"]()()();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵelement"](25, "footer", 17);
        }
        if (rf & 2) {
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵattribute"]("aria-label", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](4, 8, "sinergia-setting.go-back.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](2);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](6, 10, "sinergia-setting.go-back.tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵtextInterpolate"](_angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](10, 12, "sinergia-settings.title"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpropertyInterpolate"]("matTooltip", _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵpipeBind1"](14, 14, "sinergia-client.header.notification-tooltip"));
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("matBadge", ctx.numberNotification);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](4);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngIf", !ctx.hasProfileImage);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"]();
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngIf", ctx.hasProfileImage);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵadvance"](3);
          _angular_core__WEBPACK_IMPORTED_MODULE_11__["ɵɵproperty"]("ngForOf", ctx.tabs);
        }
      },
      dependencies: [_angular_common__WEBPACK_IMPORTED_MODULE_16__.NgForOf, _angular_common__WEBPACK_IMPORTED_MODULE_16__.NgIf, _angular_material_icon__WEBPACK_IMPORTED_MODULE_17__.MatIcon, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatIconButton, _angular_material_button__WEBPACK_IMPORTED_MODULE_18__.MatMiniFabButton, _angular_material_tooltip__WEBPACK_IMPORTED_MODULE_19__.MatTooltip, _angular_material_toolbar__WEBPACK_IMPORTED_MODULE_20__.MatToolbar, _angular_material_badge__WEBPACK_IMPORTED_MODULE_21__.MatBadge, _angular_router__WEBPACK_IMPORTED_MODULE_14__.RouterOutlet, _ngx_translate_core__WEBPACK_IMPORTED_MODULE_22__.TranslatePipe],
      styles: ["[_nghost-%COMP%] {\n  display: block;\n  min-height: 100vh;\n  background: #f3f6fa;\n}\n\n.eu-set-head.mat-toolbar[_ngcontent-%COMP%] {\n  height: 56px;\n  padding: 0 16px;\n  background: #fff;\n  border-bottom: 1px solid var(--eu-line);\n}\n\n.eu-set-title[_ngcontent-%COMP%] {\n  color: #263a50;\n  font: 700 16px/1.3 \"Manrope\", \"DM Sans\", sans-serif;\n}\n\n.eu-set-avatar.mat-mdc-mini-fab[_ngcontent-%COMP%] {\n  width: 32px;\n  height: 32px;\n  background: var(--eu-blue) !important;\n  color: #fff !important;\n}\n.eu-set-avatar.mat-mdc-mini-fab[_ngcontent-%COMP%]   h1[_ngcontent-%COMP%] {\n  font-size: 12px;\n  font-weight: 700;\n  line-height: 1;\n}\n\n.eu-set-head[_ngcontent-%COMP%]   .mat-mdc-mini-fab.zs-bg-darkblue[_ngcontent-%COMP%] {\n  background-color: #005aa9 !important;\n}\n\n.eu-set-page[_ngcontent-%COMP%] {\n  max-width: 1120px;\n  margin: 0 auto;\n  padding: 0 16px 72px;\n}\n\n.eu-set-tabs[_ngcontent-%COMP%] {\n  display: flex;\n  gap: 6px;\n  min-height: 44px;\n  margin-bottom: 14px;\n  border-bottom: 1px solid var(--eu-line);\n  overflow-x: auto;\n}\n.eu-set-tabs[_ngcontent-%COMP%]    > button[_ngcontent-%COMP%] {\n  position: relative;\n  padding: 0 12px;\n  border: 0;\n  background: transparent;\n  cursor: pointer;\n  color: #65758a;\n  font: 600 13px/1 Roboto, sans-serif;\n  white-space: nowrap;\n}\n.eu-set-tabs[_ngcontent-%COMP%]    > button[_ngcontent-%COMP%]:hover {\n  color: var(--eu-blue);\n}\n.eu-set-tabs[_ngcontent-%COMP%]    > button.is-active[_ngcontent-%COMP%] {\n  color: var(--eu-blue);\n}\n.eu-set-tabs[_ngcontent-%COMP%]    > button.is-active[_ngcontent-%COMP%]::after {\n  position: absolute;\n  right: 0;\n  bottom: -1px;\n  left: 0;\n  height: 2px;\n  content: \"\";\n  background: var(--eu-blue);\n}\n\n.eu-set-card[_ngcontent-%COMP%] {\n  border: 1px solid var(--eu-line);\n  border-radius: 6px;\n  background: #fff;\n  min-height: 160px;\n}\n/*# sourceMappingURL=data:application/json;charset=utf-8;base64,eyJ2ZXJzaW9uIjozLCJzb3VyY2VzIjpbIndlYnBhY2s6Ly8uL3NyYy9hcHAvbW9kdWxlcy9zaW5lcmdpYS1zZXR0aW5ncy9jb250YWluZXJzL3NpbmVyZ2lhLXNldHRpbmdzL3NpbmVyZ2lhLXNldHRpbmdzLmNvbXBvbmVudC5zY3NzIl0sIm5hbWVzIjpbXSwibWFwcGluZ3MiOiJBQUNBO0VBQVEsY0FBQTtFQUFnQixpQkFBQTtFQUFtQixtQkFBQTtBQUczQzs7QUFGQTtFQUNFLFlBQUE7RUFBYyxlQUFBO0VBQWlCLGdCQUFBO0VBQWtCLHVDQUFBO0FBUW5EOztBQU5BO0VBQWdCLGNBQUE7RUFBZ0IsbURBQUE7QUFXaEM7O0FBVkE7RUFDRSxXQUFBO0VBQWEsWUFBQTtFQUFjLHFDQUFBO0VBQXVDLHNCQUFBO0FBZ0JwRTtBQWZFO0VBQUssZUFBQTtFQUFpQixnQkFBQTtFQUFrQixjQUFBO0FBb0IxQzs7QUFsQkE7RUFDRSxvQ0FBQTtBQXFCRjs7QUFuQkE7RUFBZSxpQkFBQTtFQUFtQixjQUFBO0VBQWdCLG9CQUFBO0FBeUJsRDs7QUF4QkE7RUFDRSxhQUFBO0VBQWUsUUFBQTtFQUFVLGdCQUFBO0VBQWtCLG1CQUFBO0VBQXFCLHVDQUFBO0VBQXlDLGdCQUFBO0FBZ0MzRztBQS9CRTtFQUNFLGtCQUFBO0VBQW9CLGVBQUE7RUFBaUIsU0FBQTtFQUFXLHVCQUFBO0VBQXlCLGVBQUE7RUFDekUsY0FBQTtFQUFnQixtQ0FBQTtFQUFxQyxtQkFBQTtBQXVDekQ7QUF0Q0k7RUFBVSxxQkFBQTtBQXlDZDtBQXhDSTtFQUFjLHFCQUFBO0FBMkNsQjtBQTFDSTtFQUFxQixrQkFBQTtFQUFvQixRQUFBO0VBQVUsWUFBQTtFQUFjLE9BQUE7RUFBUyxXQUFBO0VBQWEsV0FBQTtFQUFhLDBCQUFBO0FBbUR4Rzs7QUFoREE7RUFBZSxnQ0FBQTtFQUFrQyxrQkFBQTtFQUFvQixnQkFBQTtFQUFrQixpQkFBQTtBQXVEdkYiLCJzb3VyY2VzQ29udGVudCI6WyIvLyBQYWdpbmEgQ29uZmlndXJhemlvbmk6IHN0aWxlIGRlbCBkZXNpZ24gc3lzdGVtIEV1dGFsaWEgKG1vY2t1cCBEb2N1bWVudGFsZSlcbjpob3N0IHsgZGlzcGxheTogYmxvY2s7IG1pbi1oZWlnaHQ6IDEwMHZoOyBiYWNrZ3JvdW5kOiAjZjNmNmZhOyB9XG4uZXUtc2V0LWhlYWQubWF0LXRvb2xiYXIge1xuICBoZWlnaHQ6IDU2cHg7IHBhZGRpbmc6IDAgMTZweDsgYmFja2dyb3VuZDogI2ZmZjsgYm9yZGVyLWJvdHRvbTogMXB4IHNvbGlkIHZhcigtLWV1LWxpbmUpO1xufVxuLmV1LXNldC10aXRsZSB7IGNvbG9yOiAjMjYzYTUwOyBmb250OiA3MDAgMTZweC8xLjMgXCJNYW5yb3BlXCIsIFwiRE0gU2Fuc1wiLCBzYW5zLXNlcmlmOyB9XG4uZXUtc2V0LWF2YXRhci5tYXQtbWRjLW1pbmktZmFiIHtcbiAgd2lkdGg6IDMycHg7IGhlaWdodDogMzJweDsgYmFja2dyb3VuZDogdmFyKC0tZXUtYmx1ZSkgIWltcG9ydGFudDsgY29sb3I6ICNmZmYgIWltcG9ydGFudDtcbiAgaDEgeyBmb250LXNpemU6IDEycHg7IGZvbnQtd2VpZ2h0OiA3MDA7IGxpbmUtaGVpZ2h0OiAxOyB9XG59XG4uZXUtc2V0LWhlYWQgLm1hdC1tZGMtbWluaS1mYWIuenMtYmctZGFya2JsdWUge1xuICBiYWNrZ3JvdW5kLWNvbG9yOiAjMDA1YWE5ICFpbXBvcnRhbnQ7XG59XG4uZXUtc2V0LXBhZ2UgeyBtYXgtd2lkdGg6IDExMjBweDsgbWFyZ2luOiAwIGF1dG87IHBhZGRpbmc6IDAgMTZweCA3MnB4OyB9XG4uZXUtc2V0LXRhYnMge1xuICBkaXNwbGF5OiBmbGV4OyBnYXA6IDZweDsgbWluLWhlaWdodDogNDRweDsgbWFyZ2luLWJvdHRvbTogMTRweDsgYm9yZGVyLWJvdHRvbTogMXB4IHNvbGlkIHZhcigtLWV1LWxpbmUpOyBvdmVyZmxvdy14OiBhdXRvO1xuICA+IGJ1dHRvbiB7XG4gICAgcG9zaXRpb246IHJlbGF0aXZlOyBwYWRkaW5nOiAwIDEycHg7IGJvcmRlcjogMDsgYmFja2dyb3VuZDogdHJhbnNwYXJlbnQ7IGN1cnNvcjogcG9pbnRlcjtcbiAgICBjb2xvcjogIzY1NzU4YTsgZm9udDogNjAwIDEzcHgvMSBSb2JvdG8sIHNhbnMtc2VyaWY7IHdoaXRlLXNwYWNlOiBub3dyYXA7XG4gICAgJjpob3ZlciB7IGNvbG9yOiB2YXIoLS1ldS1ibHVlKTsgfVxuICAgICYuaXMtYWN0aXZlIHsgY29sb3I6IHZhcigtLWV1LWJsdWUpOyB9XG4gICAgJi5pcy1hY3RpdmU6OmFmdGVyIHsgcG9zaXRpb246IGFic29sdXRlOyByaWdodDogMDsgYm90dG9tOiAtMXB4OyBsZWZ0OiAwOyBoZWlnaHQ6IDJweDsgY29udGVudDogXCJcIjsgYmFja2dyb3VuZDogdmFyKC0tZXUtYmx1ZSk7IH1cbiAgfVxufVxuLmV1LXNldC1jYXJkIHsgYm9yZGVyOiAxcHggc29saWQgdmFyKC0tZXUtbGluZSk7IGJvcmRlci1yYWRpdXM6IDZweDsgYmFja2dyb3VuZDogI2ZmZjsgbWluLWhlaWdodDogMTYwcHg7IH1cbiJdLCJzb3VyY2VSb290IjoiIn0= */"]
    });
  }
}

/***/ }),

/***/ 34684:
/*!**************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/services/sinergia-settings-http.service.ts ***!
  \**************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaSettingsHttpService: () => (/* binding */ SinergiaSettingsHttpService)
/* harmony export */ });
/* harmony import */ var _angular_common_http__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! @angular/common/http */ 46443);
/* harmony import */ var rxjs__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! rxjs */ 77919);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! rxjs/operators */ 70271);
/* harmony import */ var rxjs_operators__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! rxjs/operators */ 61318);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../services/sinergia-locale.service */ 15295);
/* harmony import */ var _sinergia_settings_path_service__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ./sinergia-settings-path.service */ 70211);
/* harmony import */ var _sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../../sinergia-common/services/sinergia-utilities.service */ 45236);

// ext lib







class SinergiaSettingsHttpService {
  /**
   * Rest services of Sinergia-Settings
   * @constructor
   * @param {HttpClient} _http
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaSettingsPathService} _zSettingsPathServ
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(_http, _zLocaleSrv, _zSettingsPathServ, _zUtilitiesSrv) {
    this._http = _http;
    this._zLocaleSrv = _zLocaleSrv;
    this._zSettingsPathServ = _zSettingsPathServ;
    this._zUtilitiesSrv = _zUtilitiesSrv;
  }
  /**
   * Method call WsRest for get configuration current user
   * @return {Observable<any>} Observable rest of getConfigUser
   */
  getConfigUser() {
    const url = this._zSettingsPathServ.getConfigUser();
    return this._http.get(url).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_3__.map)(response => {
      return response.data;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for get configuration current user languages
   * @param {string} language
   * @return {Observable<any>} Observable rest of getUserLanguages
   */
  getUserLanguages(language) {
    // set header parameter language
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_6__.HttpHeaders();
    headers = headers.set('language', language);
    const url = this._zSettingsPathServ.getUserLanguages();
    return this._http.put(url, null, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for get configuration user notifications
   * @param {number} notificationQuantityMax
   * @param {number} notificationQuantityValidity
   * @return {Observable<any>} Observable rest of getUserNotifications
   */
  getUserNotifications(notificationQuantityMax, notificationQuantityValidity) {
    // set header parameter notifications config
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_6__.HttpHeaders();
    headers = headers.set('notificationQuantityMax', notificationQuantityMax.toString());
    headers = headers.set('notificationQuantityValidity', notificationQuantityValidity.toString());
    const url = this._zSettingsPathServ.geUserNotifications();
    return this._http.put(url, null, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for upload new avatar
   * @param {any} avatar
   * @return {Observable<any>} Observable rest of getUserNotifications
   */
  getUserAvatar(avatar) {
    const url = this._zSettingsPathServ.geUserAvatar();
    const formData = new FormData();
    formData.append('file', avatar);
    return this._http.put(url, formData).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_3__.map)(response => {
      return response.data;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for PasswordChange
   * @param {IChangePasswordPayload} payload
   * @return {Observable<any>} Observable rest of getPasswordChange
   */
  getPasswordChange(payload) {
    const url = this._zSettingsPathServ.getPasswordChange();
    return this._http.put(url, payload).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method that makes the rest call to receive the list of tags
   * @return {Observable<any>} Observable rest of getTagsAll
   */
  getTagsAll() {
    const url = this._zSettingsPathServ.getTagsAll();
    return this._http.get(url).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_3__.map)(response => {
      return response.data;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method that makes the call rest insert a new tag
   * @param {string} tag
   * @return {Observable<any>} Observable rest of getPostTags
   */
  getPostTags(tag) {
    const url = this._zSettingsPathServ.getTags();
    // set header parameter tag
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_6__.HttpHeaders();
    headers = headers.append('tag', tag);
    return this._http.post(url, null, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method that makes the call rest delete selected tag
   * @param {string} tagJcrUUID
   * @return {Observable<any>} Observable rest of getTagRemove
   */
  getTagRemove(tagJcrUUID) {
    const url = this._zSettingsPathServ.getTags();
    // set header parameter tag
    let headers = new _angular_common_http__WEBPACK_IMPORTED_MODULE_6__.HttpHeaders();
    headers = headers.append('tagJcrUUID', tagJcrUUID);
    return this._http.delete(url, {
      headers
    }).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      // view snackbar for error
      if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this._zLocaleSrv.getCurrentLanguage()]) {
        this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
      }
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  /**
   * Method call WsRest for get message validate password
   * @return {Observable<any>} Observable rest of getMessageValidatePassword
   */
  getMessageValidatePassword() {
    const url = this._zSettingsPathServ.getMessageValidatePassword();
    return this._http.get(url).pipe((0,rxjs_operators__WEBPACK_IMPORTED_MODULE_3__.map)(response => {
      return response.data;
    }), (0,rxjs_operators__WEBPACK_IMPORTED_MODULE_4__.catchError)(err => {
      return (0,rxjs__WEBPACK_IMPORTED_MODULE_5__.throwError)(err.error);
    }));
  }
  static {
    this.ɵfac = function SinergiaSettingsHttpService_Factory(t) {
      return new (t || SinergiaSettingsHttpService)(_angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵinject"](_angular_common_http__WEBPACK_IMPORTED_MODULE_6__.HttpClient), _angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵinject"](_services_sinergia_locale_service__WEBPACK_IMPORTED_MODULE_0__.SinergiaLocaleService), _angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵinject"](_sinergia_settings_path_service__WEBPACK_IMPORTED_MODULE_1__.SinergiaSettingsPathService), _angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵinject"](_sinergia_common_services_sinergia_utilities_service__WEBPACK_IMPORTED_MODULE_2__.SinergiaUtilitiesService));
    };
  }
  static {
    this.ɵprov = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵdefineInjectable"]({
      token: SinergiaSettingsHttpService,
      factory: SinergiaSettingsHttpService.ɵfac
    });
  }
}

/***/ }),

/***/ 70211:
/*!**************************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/services/sinergia-settings-path.service.ts ***!
  \**************************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaSettingsPathService: () => (/* binding */ SinergiaSettingsPathService)
/* harmony export */ });
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ../../../config/config */ 27583);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! @angular/core */ 37580);
/* harmony import */ var _services_sinergia_service__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../../../services/sinergia.service */ 6414);
// const



class SinergiaSettingsPathService {
  /**
   * Provides paths for rest services for oon Settings
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(_sinergiaSvr) {
    this._sinergiaSvr = _sinergiaSvr;
    this.configUsersPath = '/clients/config/users';
    this.userLanguagesPath = '/clients/config/users/languages';
    this.userNotificationsPath = '/clients/config/users/notifications';
    this.userAvatarPath = '/clients/users/profiles/avatar';
    this.userPasswordPath = '/clients/authenticate/password/change';
    this.tagsAllPath = '/clients/users/profiles/tags/all';
    this.tagsPath = '/clients/users/profiles/tags';
    this.messagePasswordValidatePath = '/clients/authenticate/password/regex/info';
    /**
     * The paths
     */
    this.CONFIG_USER = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.configUsers ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.configUsersPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.configUsers ? '.json' : '/');
    this.USER_LANGUAGES = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userLanguages ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userLanguagesPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userLanguages ? '.json' : '/');
    this.USER_NOTIFICATIONS = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userNotifications ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userNotificationsPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userNotifications ? '.json' : '/');
    this.USER_AVATAR = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userAvatar ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userAvatarPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userAvatar ? '.json' : '/');
    this.USER_PASSWORD = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userPassword ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.userPasswordPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.userPassword ? '.json' : '/');
    this._TAGS_ALL = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.tag ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.tagsAllPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.tag ? '.json' : '/');
    this._TAGS = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.tag ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.tagsPath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.tag ? '.json' : '/');
    this._MESSAGE_PASSWORD_VALIDATE = (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? _config_config__WEBPACK_IMPORTED_MODULE_0__.SINERGIA_MOCK_PATH : this._sinergiaSvr.getBuildCongif().sinergiaBasePath) + this.messagePasswordValidatePath + (_config_config__WEBPACK_IMPORTED_MODULE_0__.MOCK.passwChange ? '.json' : '/');
  }
  /**
   * Provide path to config users
   * @return {string} return path
   */
  getConfigUser() {
    return this.CONFIG_USER;
  }
  /**
   * Provide path to config users languages
   * @return {string} return path
   */
  getUserLanguages() {
    return this.USER_LANGUAGES;
  }
  /**
   * Provide path to config users notifications
   * @return {string} return path
   */
  geUserNotifications() {
    return this.USER_NOTIFICATIONS;
  }
  /**
   * Provide path to config users avatar
   * @return {string} return path
   */
  geUserAvatar() {
    return this.USER_AVATAR;
  }
  /**
   * Provide path to config users password
   * @return {string} return path
   */
  getPasswordChange() {
    return this.USER_PASSWORD;
  }
  /**
   * Provide path to tags list
   * @return {string} return path
   */
  getTagsAll() {
    return this._TAGS_ALL;
  }
  /**
   * Provide path to tags
   * @return {string} return path
   */
  getTags() {
    return this._TAGS;
  }
  /**
   * Provide path to message validate password
   * @return {string} return path
   */
  getMessageValidatePassword() {
    return this._MESSAGE_PASSWORD_VALIDATE;
  }
  static {
    this.ɵfac = function SinergiaSettingsPathService_Factory(t) {
      return new (t || SinergiaSettingsPathService)(_angular_core__WEBPACK_IMPORTED_MODULE_2__["ɵɵinject"](_services_sinergia_service__WEBPACK_IMPORTED_MODULE_1__.SinergiaService));
    };
  }
  static {
    this.ɵprov = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_2__["ɵɵdefineInjectable"]({
      token: SinergiaSettingsPathService,
      factory: SinergiaSettingsPathService.ɵfac
    });
  }
}

/***/ }),

/***/ 36564:
/*!*******************************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/sinergia-settings-routing.module.ts ***!
  \*******************************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaSettingsRoutingModule: () => (/* binding */ SinergiaSettingsRoutingModule)
/* harmony export */ });
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_router__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! @angular/router */ 95072);
/* harmony import */ var _containers_sinergia_settings_sinergia_settings_component__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ./containers/sinergia-settings/sinergia-settings.component */ 7784);
/* harmony import */ var _components_sinergia_widget_user_profile_settings_sinergia_widget_user_profile_settings_component__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ./components/sinergia-widget-user-profile-settings/sinergia-widget-user-profile-settings.component */ 79092);
/* harmony import */ var _components_sinergia_widget_tag_settings_sinergia_widget_tag_settings_component__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ./components/sinergia-widget-tag-settings/sinergia-widget-tag-settings.component */ 60910);
/* harmony import */ var _components_sinergia_widget_notifications_settings_sinergia_widget_notifications_settings_component__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ./components/sinergia-widget-notifications-settings/sinergia-widget-notifications-settings.component */ 34478);
/* harmony import */ var _components_sinergia_widget_general_settings_sinergia_widget_general_settings_component__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ./components/sinergia-widget-general-settings/sinergia-widget-general-settings.component */ 43366);
/* harmony import */ var _config_config__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ./config/config */ 90180);
/* harmony import */ var _components_sinergia_widget_change_password_settings_sinergia_widget_change_password_settings_component__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ./components/sinergia-widget-change-password-settings/sinergia-widget-change-password-settings.component */ 97926);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! @angular/core */ 37580);


// containers

// widgets




// const




const routes = [{
  path: '',
  component: _containers_sinergia_settings_sinergia_settings_component__WEBPACK_IMPORTED_MODULE_0__.SinergiaSettingsComponent,
  children: [{
    path: _config_config__WEBPACK_IMPORTED_MODULE_5__.GENERAL_PATH_ID,
    component: _components_sinergia_widget_general_settings_sinergia_widget_general_settings_component__WEBPACK_IMPORTED_MODULE_4__.SinergiaWidgetGeneralSettingsComponent
  }, {
    path: _config_config__WEBPACK_IMPORTED_MODULE_5__.USER_PROFILE_PATH_ID,
    component: _components_sinergia_widget_user_profile_settings_sinergia_widget_user_profile_settings_component__WEBPACK_IMPORTED_MODULE_1__.SinergiaWidgetUserProfileSettingsComponent
  }, {
    path: _config_config__WEBPACK_IMPORTED_MODULE_5__.CHANGE_PASSWORD_PATH_ID,
    component: _components_sinergia_widget_change_password_settings_sinergia_widget_change_password_settings_component__WEBPACK_IMPORTED_MODULE_6__.SinergiaWidgetChangePasswordSettingsComponent
  }, {
    path: _config_config__WEBPACK_IMPORTED_MODULE_5__.NOTIFICATION_PATH_ID,
    component: _components_sinergia_widget_notifications_settings_sinergia_widget_notifications_settings_component__WEBPACK_IMPORTED_MODULE_3__.SinergiaWidgetNotificationsSettingsComponent
  }, {
    path: _config_config__WEBPACK_IMPORTED_MODULE_5__.TAG_PATH_ID,
    component: _components_sinergia_widget_tag_settings_sinergia_widget_tag_settings_component__WEBPACK_IMPORTED_MODULE_2__.SinergiaWidgetTagSettingsComponent
  }]
}];
class SinergiaSettingsRoutingModule {
  static {
    this.ɵfac = function SinergiaSettingsRoutingModule_Factory(t) {
      return new (t || SinergiaSettingsRoutingModule)();
    };
  }
  static {
    this.ɵmod = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵdefineNgModule"]({
      type: SinergiaSettingsRoutingModule
    });
  }
  static {
    this.ɵinj = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵdefineInjector"]({
      imports: [_angular_common__WEBPACK_IMPORTED_MODULE_8__.CommonModule, _angular_router__WEBPACK_IMPORTED_MODULE_9__.RouterModule.forChild(routes), _angular_router__WEBPACK_IMPORTED_MODULE_9__.RouterModule]
    });
  }
}
(function () {
  (typeof ngJitMode === "undefined" || ngJitMode) && _angular_core__WEBPACK_IMPORTED_MODULE_7__["ɵɵsetNgModuleScope"](SinergiaSettingsRoutingModule, {
    imports: [_angular_common__WEBPACK_IMPORTED_MODULE_8__.CommonModule, _angular_router__WEBPACK_IMPORTED_MODULE_9__.RouterModule],
    exports: [_angular_router__WEBPACK_IMPORTED_MODULE_9__.RouterModule]
  });
})();

/***/ }),

/***/ 31733:
/*!***********************************************************************!*\
  !*** ./src/app/modules/sinergia-settings/sinergia-settings.module.ts ***!
  \***********************************************************************/
/***/ ((__unused_webpack_module, __webpack_exports__, __webpack_require__) => {

__webpack_require__.r(__webpack_exports__);
/* harmony export */ __webpack_require__.d(__webpack_exports__, {
/* harmony export */   SinergiaSettingsModule: () => (/* binding */ SinergiaSettingsModule)
/* harmony export */ });
/* harmony import */ var _angular_common__WEBPACK_IMPORTED_MODULE_15__ = __webpack_require__(/*! @angular/common */ 60316);
/* harmony import */ var _angular_forms__WEBPACK_IMPORTED_MODULE_16__ = __webpack_require__(/*! @angular/forms */ 34456);
/* harmony import */ var _sinergia_settings_routing_module__WEBPACK_IMPORTED_MODULE_0__ = __webpack_require__(/*! ./sinergia-settings-routing.module */ 36564);
/* harmony import */ var _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__ = __webpack_require__(/*! ../sinergia-translate-for-childs/sinergia-translate-for-childs.module */ 68493);
/* harmony import */ var _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__ = __webpack_require__(/*! ../sinergia-angular-material/sinergia-angular-material.module */ 96021);
/* harmony import */ var _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_3__ = __webpack_require__(/*! ../sinergia-common/sinergia-common.module */ 1917);
/* harmony import */ var _sinergia_client_sinergia_client_module__WEBPACK_IMPORTED_MODULE_4__ = __webpack_require__(/*! ../sinergia-client/sinergia-client.module */ 34537);
/* harmony import */ var _containers_sinergia_settings_sinergia_settings_component__WEBPACK_IMPORTED_MODULE_5__ = __webpack_require__(/*! ./containers/sinergia-settings/sinergia-settings.component */ 7784);
/* harmony import */ var _components_sinergia_widget_user_profile_settings_sinergia_widget_user_profile_settings_component__WEBPACK_IMPORTED_MODULE_6__ = __webpack_require__(/*! ./components/sinergia-widget-user-profile-settings/sinergia-widget-user-profile-settings.component */ 79092);
/* harmony import */ var _components_sinergia_widget_tag_settings_sinergia_widget_tag_settings_component__WEBPACK_IMPORTED_MODULE_7__ = __webpack_require__(/*! ./components/sinergia-widget-tag-settings/sinergia-widget-tag-settings.component */ 60910);
/* harmony import */ var _components_sinergia_widget_notifications_settings_sinergia_widget_notifications_settings_component__WEBPACK_IMPORTED_MODULE_8__ = __webpack_require__(/*! ./components/sinergia-widget-notifications-settings/sinergia-widget-notifications-settings.component */ 34478);
/* harmony import */ var _components_sinergia_widget_general_settings_sinergia_widget_general_settings_component__WEBPACK_IMPORTED_MODULE_9__ = __webpack_require__(/*! ./components/sinergia-widget-general-settings/sinergia-widget-general-settings.component */ 43366);
/* harmony import */ var _services_sinergia_settings_path_service__WEBPACK_IMPORTED_MODULE_10__ = __webpack_require__(/*! ./services/sinergia-settings-path.service */ 70211);
/* harmony import */ var _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_11__ = __webpack_require__(/*! ./services/sinergia-settings-http.service */ 34684);
/* harmony import */ var _components_sinergia_widget_tag_settings_sinergia_new_tag_sinergia_new_tag_component__WEBPACK_IMPORTED_MODULE_12__ = __webpack_require__(/*! ./components/sinergia-widget-tag-settings/sinergia-new-tag/sinergia-new-tag.component */ 55271);
/* harmony import */ var _components_sinergia_widget_change_password_settings_sinergia_widget_change_password_settings_component__WEBPACK_IMPORTED_MODULE_13__ = __webpack_require__(/*! ./components/sinergia-widget-change-password-settings/sinergia-widget-change-password-settings.component */ 97926);
/* harmony import */ var _angular_core__WEBPACK_IMPORTED_MODULE_14__ = __webpack_require__(/*! @angular/core */ 37580);


// Modules





// containers

// widgets









class SinergiaSettingsModule {
  static {
    this.ɵfac = function SinergiaSettingsModule_Factory(t) {
      return new (t || SinergiaSettingsModule)();
    };
  }
  static {
    this.ɵmod = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_14__["ɵɵdefineNgModule"]({
      type: SinergiaSettingsModule
    });
  }
  static {
    this.ɵinj = /*@__PURE__*/_angular_core__WEBPACK_IMPORTED_MODULE_14__["ɵɵdefineInjector"]({
      providers: [_services_sinergia_settings_path_service__WEBPACK_IMPORTED_MODULE_10__.SinergiaSettingsPathService, _services_sinergia_settings_http_service__WEBPACK_IMPORTED_MODULE_11__.SinergiaSettingsHttpService],
      imports: [_angular_common__WEBPACK_IMPORTED_MODULE_15__.CommonModule, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.FormsModule, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.ReactiveFormsModule, _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__.SinergiaTranslateForChildsModule, _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__.SinergiaAngularMaterialModule, _sinergia_settings_routing_module__WEBPACK_IMPORTED_MODULE_0__.SinergiaSettingsRoutingModule, _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_3__.SinergiaCommonModule, _sinergia_client_sinergia_client_module__WEBPACK_IMPORTED_MODULE_4__.SinergiaClientModule]
    });
  }
}
(function () {
  (typeof ngJitMode === "undefined" || ngJitMode) && _angular_core__WEBPACK_IMPORTED_MODULE_14__["ɵɵsetNgModuleScope"](SinergiaSettingsModule, {
    declarations: [_containers_sinergia_settings_sinergia_settings_component__WEBPACK_IMPORTED_MODULE_5__.SinergiaSettingsComponent, _components_sinergia_widget_user_profile_settings_sinergia_widget_user_profile_settings_component__WEBPACK_IMPORTED_MODULE_6__.SinergiaWidgetUserProfileSettingsComponent, _components_sinergia_widget_tag_settings_sinergia_widget_tag_settings_component__WEBPACK_IMPORTED_MODULE_7__.SinergiaWidgetTagSettingsComponent, _components_sinergia_widget_notifications_settings_sinergia_widget_notifications_settings_component__WEBPACK_IMPORTED_MODULE_8__.SinergiaWidgetNotificationsSettingsComponent, _components_sinergia_widget_general_settings_sinergia_widget_general_settings_component__WEBPACK_IMPORTED_MODULE_9__.SinergiaWidgetGeneralSettingsComponent, _components_sinergia_widget_tag_settings_sinergia_new_tag_sinergia_new_tag_component__WEBPACK_IMPORTED_MODULE_12__.SinergiaNewTagComponent, _components_sinergia_widget_change_password_settings_sinergia_widget_change_password_settings_component__WEBPACK_IMPORTED_MODULE_13__.SinergiaWidgetChangePasswordSettingsComponent],
    imports: [_angular_common__WEBPACK_IMPORTED_MODULE_15__.CommonModule, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.FormsModule, _angular_forms__WEBPACK_IMPORTED_MODULE_16__.ReactiveFormsModule, _sinergia_translate_for_childs_sinergia_translate_for_childs_module__WEBPACK_IMPORTED_MODULE_1__.SinergiaTranslateForChildsModule, _sinergia_angular_material_sinergia_angular_material_module__WEBPACK_IMPORTED_MODULE_2__.SinergiaAngularMaterialModule, _sinergia_settings_routing_module__WEBPACK_IMPORTED_MODULE_0__.SinergiaSettingsRoutingModule, _sinergia_common_sinergia_common_module__WEBPACK_IMPORTED_MODULE_3__.SinergiaCommonModule, _sinergia_client_sinergia_client_module__WEBPACK_IMPORTED_MODULE_4__.SinergiaClientModule]
  });
})();

/***/ })

}]);
//# sourceMappingURL=src_app_modules_sinergia-settings_sinergia-settings_module_ts.js.map