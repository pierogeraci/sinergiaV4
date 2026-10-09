import {Injectable} from '@angular/core';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';

// services
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';

// ext lib
import {isMoment} from 'moment';
import {noop} from 'rxjs';
import {cloneDeep, keyBy} from 'lodash';

// models
import {IEntityComponent, IEntityComponentCollection} from '../../../models';

// const
import {FAIL_ERROR_DISCREPANCY_CONFIGURATION} from '../config/config';
import {utcToZonedTime} from 'date-fns-tz';

@Injectable()
export class SinergiaFormValidationService {

  /**
   * @constructor
   * @param {SinergiaLocaleService} _zLocaleSrv
   */
  constructor(private _zLocaleSrv: SinergiaLocaleService) { }

  /**
   * Check Form Validity
   * @param {FormGroup} form
   * @param {any} formPropsConfig
   */
  checkFormValidity(form: UntypedFormGroup, formPropsConfig: any): void {
    if (!form || !formPropsConfig) {
      return;
    }
    this._checkFormPropertyValidity(form, formPropsConfig);
  }

  /**
   * Check form field validity (change only form status)
   * @param {FormGroup} form
   * @param {any} formPropsConfig
   * @private
   */
  private _checkFormPropertyValidity(form: UntypedFormGroup, formPropsConfig: any): void {
    const formFields = Object.keys(form.controls);
    for (const field of formFields) {
      const config = formPropsConfig[field];

      if (!config?.permissions?.writable || !(!!config?.permissions?.writable && !!config.entityComponentFormConfig?.validator)) { // !editabile || !(editabile e ha validatori) => se non è editabile O se è editabile ma non ha validatori => continue
        continue; // config.name = 'strName'
      }

      let fieldValidators = [];
      // transform validators in array
      if (typeof config.entityComponentFormConfig.validator === 'string') {
        fieldValidators = config.entityComponentFormConfig.validator.split(',');
      }

      /** check all validators of the field */
      let fieldValue = form.get(config.name).value;
      for (let validator of fieldValidators) {
        let valueCompare = null;

        let type = (!!config.entityComponentWidget?.type.includes('lookup') || !!config.entityComponentWidget?.type.includes('autocomplete')) ? config.entityComponentWidget.type : config.type
        if (type === 'double' || type === 'long' || type === 'datetime') {

          // set validator (operator) and fieldCompare for comparison operator (es: '<=/key to compare')
          let fieldCompare = '';
          if (validator.includes('/')) {
            fieldCompare = validator.split('/')[1];
            const regex = /(<=|=<|>=|=>|>|<)/g;
            validator = validator.split('/')[0].match(regex)[0];
          }
          // set valueCompare for comparison operator
          valueCompare = !!fieldCompare ? form.get(fieldCompare).value : null;

          if (type === 'datetime') { // TODO Alex & Virgy: WRP DateTimeP ci ritorna sempre(da verificare) stringa in formata ISO date, le verifiche isMoment non servono piu, fare verifica ed correggere
            // get value of date
            if (!!fieldValue) {
              if (!!this.isIsoDate(fieldValue)) {
                fieldValue = new Date(fieldValue);
              }
              if (isMoment(fieldValue)) {
                fieldValue = fieldValue.toDate();
              }
            }

            // get value of date
            if (!!valueCompare) {
              if (!!this.isIsoDate(valueCompare)) {
                valueCompare = new Date(valueCompare);
              }
              if (isMoment(valueCompare)) {
                valueCompare = valueCompare.toDate();
              }
            }
          }
        }

        let err = false;
        switch (validator) {
          case 'email':
            if (!this.checkEmailValidity(fieldValue)) {
              err = true;
            }
            break;
          case 'piva':
            if (!this.checkPIvaValidity(fieldValue)) {
              err = true;
            }
            break;
          case 'codfis':
            if (!this.checkCFValidity(fieldValue)) {
              err = true;
            }
            break;
          case 'phone':
            if (!this.checkPhoneValidity(fieldValue)) {
              err = true;
            }
            break;
          case 'number':
            if (!this.checkNumberValidity(fieldValue)) {
              err = true;
            }
            break;
          case '>':
            if (!this.checkGreaterThan(fieldValue, valueCompare)) {
              err = true;
            }
            break;
          case '<':
            if (!this.checkLessThan(fieldValue, valueCompare)) {
              err = true;
            }
            break;
          case '>=':
          case '=>':
            if (!this.checkGreaterOrEqualTo(fieldValue, valueCompare)) {
              err = true;
            }
            break;
          case '<=':
          case '=<':
            if (!this.checkLessOrEqualTo(fieldValue, valueCompare)) {
              err = true;
            }
            break;
          case 'minSysdate':
            if (!this.isMinSysValidator(fieldValue)) {
              err = true;
            }
            break;
          case 'maxSysdate':
            if (!this.isMaxSysValidator(fieldValue)) {
              err = true;
            }
            break;
        }

        // setto errore se c'e errore
        if (err) {
          this.setFieldAsErrored(form.get(field) as UntypedFormControl);
          this.setFieldAsTouched(form.get(field) as UntypedFormControl);
        }
      }
    }
  }



  /**
   * Check required field validity (check only required validation)
   * @param {FormGroup} form
   * @param {any} propConfigs
   * @param {string[]} [reqFields]
   * @param {string} name?  - property name to access
   * @returns { {result: boolean, description: any} } Result of the check with description
   */
  checkReqFormFieldValidity(form: UntypedFormGroup, propConfigs: any, reqFields?: string[], name?: string): any {
    let structureErrorList;

    if (!reqFields) {
      reqFields = [];
      for (let [prop, config] of Object.entries(propConfigs)) {
        if (!!(config as any).entityComponentFormConfig.validator?.includes('required')) {
          reqFields.push(prop);
        }
      }
    }

    if (reqFields.length === 0) {
      return {
        result: true,
        description: {
          message: null
        }
      }
    }

    // get form controls keys
    const controls = Object.keys(form.controls);

    // verify if reqFields exist in form
    const missingFields =
      reqFields
        .filter(elem => !elem.includes('_') && !controls.includes(elem) );

    if (missingFields.length > 0) { // form does not contain all required fields
      form.setErrors({incorrect: true});

      return {
        result: false,
        description: {
          message: FAIL_ERROR_DISCREPANCY_CONFIGURATION
        }
      };
    }

    let childReqFields = {};
    for (const key of reqFields) {
      if (key.includes('_')) {
        let splitKeys = key.split('_');
        if ( !!childReqFields[key]) {
          childReqFields[splitKeys[0]].push(splitKeys[1]);
        } else {
          childReqFields[splitKeys[0]] = [splitKeys[1]];
        }
      }
    }

    structureErrorList = {};

    // check 'required' validity
    for (const field of controls) {
      if (!reqFields.includes(field) && !childReqFields[field]) {
        continue;
      }

      if (propConfigs[field].type === 'structure') {                       // structure
        const valuesStructured = form.get(field).value;
        if (typeof valuesStructured !== 'object') {
          // set error
          this.setFieldAsErrored(form.get(field) as UntypedFormControl);
          this.setFieldAsTouched(form.get(field) as UntypedFormControl);
        }
        else {
          // check father prop
          if (reqFields.includes(field) && (!valuesStructured || valuesStructured.length === 0)) {
            this.setFieldAsErrored(form.get(field) as UntypedFormControl);
            this.setFieldAsTouched(form.get(field) as UntypedFormControl);
          }

          // get child structured required
          if (!!childReqFields[field] && !!valuesStructured && valuesStructured.length > 0) {

            structureErrorList[field] = [];
            // check required of the records of the structure
            for (const value of valuesStructured) {

              for (const key of childReqFields[field]) {
                if (!this.checkRequireValueValidity(value[key])) {
                  // record errored structure element
                  structureErrorList[field].push(value);
                }
              }
            }

            if (structureErrorList[field].length > 0) {
              // set error
              this.setFieldAsErrored(form.get(field) as UntypedFormControl);
              this.setFieldAsTouched(form.get(field) as UntypedFormControl);
            }
          }
        }
      }
      else if (propConfigs[field].componentType === 'containedEntity'
                && propConfigs[field].type === 'asset'
                && !!propConfigs[field].entityComponentFormConfig) {                      // asset

        if (!this._checkReqAssetValidity(form.controls, [field])) {
          // set error
          this.setFieldAsErrored(form.get(field) as UntypedFormControl);
          this.setFieldAsTouched(form.get(field) as UntypedFormControl);
        }
      }
      else { // default
        if (!this.checkRequireValueValidity(form.get(field)?.value, name)) {
          this.setFieldAsErrored(form.get(field) as UntypedFormControl);
          this.setFieldAsTouched(form.get(field) as UntypedFormControl);
        }
      }
    }

    if (form.valid) {
      return {
        result: true,
        description: null
      };
    }
    else {
      let description = {
        message: null
      };
      if (!!structureErrorList && Object.keys(structureErrorList).length > 0) {
        description['structureErrorList'] = structureErrorList;
      }

      return {
        result: false,
        description: description
      };
    }
  }

  /**
   * Verify the validity (verify only required)
   * @param {any} value - value of the item to show
   * @param {string} name? - propery name to access
   * @returns {boolean}  outcome (true - valid)
   * @private
   */
  checkRequireValueValidity(value: any, name?: string): boolean {
    switch (typeof value) {
      case 'string':
        return !!value.trim();
      case 'number':
        return !!value.toString();
      case 'object':
        if (Array.isArray(value)) {
          if (name) {
            return value.length ===
              value
                .map(elem => this.getFieldValue(elem, name))
                .filter(elem => !!elem).length;
          }
          else {
            return value.length > 0;
          }
        }
        else {
          if (name) {
            return !!this.getFieldValue(value[name]);
          } else if (isMoment(value)) {
            return !!value;
          }
          else {
            const language = this._zLocaleSrv.getCurrentLanguage();
            if (!!value && value.title) {
              return !!this.getFieldValue(value.title);
            }
            else if (!!value && value.repr) {
              return !!this.getFieldValue(value.repr);
            }
            else if (value && value[language]) {
              return  !!value[language];
            }
            return false;
          }
        }
      case 'boolean':
        return !!value;
      default:
        return false;
    }
  }

  /**
   * Check required field Asset validity (check only required validation)
   * @param {any} obj
   * @param {string[]} reqFields
   */
  private _checkReqAssetValidity(obj, reqFields: string[]): boolean {
    // check 'required' validity
    for (const field of reqFields) {

      const filteredList =
        obj[field].value
          .filter(elem => !elem.modifyForServer || (!!elem.modifyForServer && !elem.modifyForServer?.delete));

      if (!this.checkRequireValueValidity(filteredList)) {
        return false;
      }
    }
    return true;
  }

  /**
   * Method set controls of FormGroup as valid
   * @param {FormGroup} form
   */
  setFormAsValid(form: UntypedFormGroup): void {
    // get form controls keys
    const controls = Object.keys(form.controls);
    for (const control of controls) {
      form.get(control).setErrors(null);
    }
  }

  /**
   * Method that set as pristine the form
   * @param {FormGroup} form field to set as touched
   */
  setFormAsPristine(form: UntypedFormGroup): void {
    form.markAsPristine();
  }

  /**
   * Method that set as pristine the field
   * @param {FormControl} field field to set as pristine
   */
  setFieldAsPristine(field: UntypedFormControl): void {
    field.markAsPristine();
  }

  /**
   * Method mark as touched controls of FormGroup
   * @param {FormGroup} formGroup
   */
  markControlsAsTouched(formGroup: UntypedFormGroup): void {
    const keys = Object.keys(formGroup.controls);
    for (const key of keys) {
      this.setFieldAsTouched(formGroup.get(key) as UntypedFormControl);
    }
  }

  /**
   * Method that set as touched the field (forces validation in the case of clean fields)
   * @param {FormControl} field  field to set as touched
   */
  setFieldAsTouched(field: UntypedFormControl): void {
    field.markAsTouched();
  }

  /**
   * Method that set as errored the field
   * @param {FormControl} field field to set as touched
   */
  setFieldAsErrored(field: UntypedFormControl): void {
    field.setErrors({incorrect: true});
  }

  /**
   * Method that set as errored the field
   * @param {FormControl} field field to set as touched
   */
  setFieldEnable(field: UntypedFormControl): void {
    field.enable();
  }

  /**
   * Method that set as errored the field
   * @param {FormControl} field field to set as touched
   */
  setFieldDisable(field: UntypedFormControl): void {
    field.disable();
  }

  /**
   * Verify if string is date forma Iso
   * @param {string} str
   * @return boolean
   */
  isIsoDate(str: string): boolean {
    if (!/\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}.\d{3}Z/.test(str)) {
      return false;
    }
    const date = new Date(str);
    return date.toISOString() === str;
  }

  /**
   * REGEX email validation (pattern preso dal Chromium)
   * @param {string} email
   * @returns {boolean} check result
   */
  checkEmailValidity(email: string): boolean {
    const re = /^$|^(([^<>()\[\]\\.,;:\s@"]+(\.[^<>()\[\]\\.,;:\s@"]+)*)|(".+"))@((\[[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}\])|(([a-zA-Z\-0-9]+\.)+[a-zA-Z]{2,}))$/;
    return !!email ? re.test(String(email).toLowerCase()) : true;
  }

  /**
   * REGEX PIVA validation
   * @param {string} partitaIVA - value
   * @returns {boolean} check result
   */
  checkPIvaValidity(partitaIVA: string): boolean {
    const re = /^$|^[0-9]{11}$/;
    return !!partitaIVA ? re.test(String(partitaIVA).toLowerCase()) : true;
  }

  /**
   * REGEX CodiceFiscale validation
   * @param {string} codFis - value
   * @returns {boolean} check result
   */
  checkCFValidity(codFis: string): boolean {
    const re = /^$|^(?:[A-Z][AEIOU][AEIOUX]|[B-DF-HJ-NP-TV-Z]{2}[A-Z]){2}(?:[\dLMNP-V]{2}(?:[A-EHLMPR-T](?:[04LQ][1-9MNP-V]|[15MR][\dLMNP-V]|[26NS][0-8LMNP-U])|[DHPS][37PT][0L]|[ACELMRT][37PT][01LM]|[AC-EHLMPR-T][26NS][9V])|(?:[02468LNQSU][048LQU]|[13579MPRTV][26NS])B[26NS][9V])(?:[A-MZ][1-9MNP-V][\dLMNP-V]{2}|[A-M][0L](?:[1-9MNP-V][\dLMNP-V]|[0L][1-9MNP-V]))[A-Z]$/i;
    return !!codFis ? re.test(String(codFis).toLowerCase()) : true;
  }

  /**
   * REGEX Phone number validation
   * @param {string} phone - value
   * @returns {boolean} check result
   */
  checkPhoneValidity(phone: string): boolean {
    const re = /^$|^[0-9]{6,}$/;
    return !!phone ? re.test(String(phone)) : true;
  }

  /**
   * REGEX Phone number validation
   * @param {string} value
   * @returns {boolean} check result
   */
  checkNumberValidity(value: string): boolean {
    const re = /^[0-9]*[.|,]?[0-9]*$/;
    return !!value ? re.test(String(value)) : true;
  }

  /**
   * check Greater Than
   * @param {any} value
   * @param {any} valueCompare
   * @returns {boolean} check result
   */
  checkGreaterThan(value: any, valueCompare: any): boolean {
    return typeof value === typeof valueCompare ? value > valueCompare : false;
  }

  /**
   * check Greater Or Equal To
   * @param {any} value
   * @param {any} valueCompare
   * @returns {boolean} check result
   */
  checkGreaterOrEqualTo(value: any, valueCompare: any): boolean {
    return typeof value === typeof valueCompare ? value >= valueCompare : false;
  }

  /**
   * check Less Than
   * @param {any} value
   * @param {any} valueCompare
   * @returns {boolean} check result
   */
  checkLessThan(value: any, valueCompare: any): boolean {
    return typeof value === typeof valueCompare ? value < valueCompare : false;
  }

  /**
   * check Less Or Equal To
   * @param {any} value
   * @param {any} valueCompare
   * @returns {boolean} check result
   */
  checkLessOrEqualTo(value: any, valueCompare: any): boolean {
    return typeof value === typeof valueCompare ? value <= valueCompare : false;
  }

  /**
   * Validation date less than sysdate
   * @param {Date} date
   * @returns {boolean} Esito della verifica
   */
  isMinSysValidator(date: Date): boolean {
    if (!date ||  !(date instanceof Date)) {
      return true;
    }
    const today = new Date();
    today.setSeconds(0);
    today.setMilliseconds(0);
    today.setDate( new Date().getDate());
    return date >= today; // NOTA: il controllo < è stato cambiato con >= su richiesta di Valerio Ianì, in 24/01/2022
  }

  /**
   * Validation date greater than sysdate
   * @param {Date} date
   * @returns {boolean} Esito della verifica
   */
  isMaxSysValidator(date: Date): boolean {
    if (!date ||  !(date instanceof Date)) {
      return true;
    }
    const today = new Date();
    today.setSeconds(0);
    today.setMilliseconds(0);
    today.setDate( new Date().getDate());
    return date <= today;   // NOTA: il controllo > è stato cambiato con <= su richiesta di Valerio Ianì, in 24/01/2022
  }

  /**
   * Elaborate values before send payload
   * @param {IEntityComponentCollection} properties
   * @param {any} data
   */
  processPayloadData(properties: IEntityComponentCollection, data: any): void {
    for (let [key, config] of Object.entries(properties)) {
      let valueType = typeof data[key];

      if (!config.entityComponentWidget) {
        continue;
      }

      if (config.entityComponentWidget.type === 'datetime') {
        (valueType as string) = 'datetime';
      }

      if (!!config?.entityComponentWidget) {
        switch (config.entityComponentWidget.type) {
          case 'textbox':
          case 'textarea':
          case 'password':
          case 'select':
            if (valueType === 'string') {
              data[key] = !!data[key] ? data[key] : null;
            } else if (valueType === 'number') {
              data[key] = !isNaN(data[key]) ? data[key] : null;
            }
            break;

          case 'lookupMultiple':
          case 'lookupMultipleCopy':
            // remove property isNew => used in the template: indicates the record just inserted in the table
            if (config.multeplicity === 1) {
              if (!!data[key] && !!data[key]?.isNew) {
                delete data[key]?.isNew;
              }
              data[key] = !!data[key]  ? data[key] : null; // confermato con Fabrizio il 29/10/2021 che deve essere null;
            } else {
              if (!!data[key]) {
                data[key]
                  .map(elem => {
                    if (!!elem.isNew) {
                      delete elem.isNew;
                      return elem;
                    }
                  });
              }
            }
            break;

          case 'lookupSingleCopy':
            if (config.multeplicity === 1) {
              data[key] = !!data[key] && data[key]?.length !== 0 && !!data[key][0].repr ? data[key][0].repr : null;
            }
            else {
              let value = [];
              for (const record of data[key]) {
                value.push(record.repr);
              }

              data[key] = value;
            }
            break;

          case 'datetime':
            noop();
            break;

          case 'checkbox':
          case 'switch':
            // data[key] = !!data[key] ? '1' : '0';
            if(!!data[key] ) {
              if (typeof data[key] == "boolean") {
                // variable is a boolean
                data[key] = !!data[key] ? '1' : '0';
              }
            } else {
              data[key] = '0';
            }

            break;

          case 'asset':
            noop();
            break;

          case 'autocomplete':
            // trasformo i campi autocomplete da prop = {key,value} in prop = key sia per molteplicità 1 che molteplicità N
            if (config.multeplicity === 1) { // molteplicità 1
              if(!data[key] || data[key]?.length === 0) {
                data[key] = null;
              } else if(Array.isArray(data[key])) {
                data[key] = data[key][0].key;
              } else if(!!data[key].key){
                data[key] = data[key].key;
              }
            }

            else { // molteplicità n
              if (!!data[key] && data[key].length !== 0) {
                let valueToSend = [];

                  for (let elem of data[key]) {
                    elem = elem.key;
                    valueToSend.push(elem);
                  }
                  data[key] = valueToSend;
              }
            }
            break;

          case 'structure':
            // An unfilled group can arrive as null, not just as an empty array.
            if (data[key] == null) {
              data[key] = [];
            }
            if (!Array.isArray(data[key])) {
              throw new Error(`Il campo strutturato "${key}" deve contenere una lista di righe.`);
            }
            for (const record of data[key]) {
              if (!record || typeof record !== 'object' || Array.isArray(record)) {
                throw new Error(`Il campo strutturato "${key}" contiene una riga non valida.`);
              }
              this.processPayloadData(keyBy(config.entityComponentRelated, 'name'), record);
            }
            break;

          default:
            data[key] = !!data[key] ? data[key] : null;
        }
      }
    }
  }

  /**
   * Create payload from form
   */
  createPayload(config: any, form: UntypedFormGroup): any {
    const payload = {};
    const keys = Object.keys(config);
    const error = false;
    for (const key of keys) {
      // get value info
      let value = form.get(key).value;
      let valueType = typeof value;

      if (isMoment(value)) {
        // @ts-ignore
        valueType = 'datetime';
        value = value.toDate();
      }
      else if (this.isIsoDate(value)) {
        // @ts-ignore
        valueType = 'datetime';
      }

      if (!!config[key].entityComponentWidget) {
        switch (config[key].entityComponentWidget.type) {
          case 'textbox':
          case 'textarea':
          case 'password':
          case 'select':
            if (valueType === 'string') {
              payload[key] = !!value ? value : null;
            } else if (valueType === 'number') {
              payload[key] = !isNaN(value) ? value : null;
            } else if (valueType === 'object') {  // & array of strings or objs
              // pass obj
              payload[key] = value;
            }
            break;

          case 'lookupMultiple':
          case 'lookupMultipleCopy':
            // remove property isNew => used in the template: indicates the record just inserted in the table
            value?.map(elem => {
              if (!!elem.isNew) {
                delete elem.isNew;
                return elem;
              }
            });

            if (config[key].multeplicity === 1) {
              payload[key] = !!value && value.length !== 0 ? value[0] : null; // confermato con Fabrizio il 29/10/2021 che deve essere null;
            } else {
              payload[key] = value;
            }
            break;

          case 'lookupSingleCopy':
            // todo vedere la molteplicity
            if (config[key].multeplicity === 1) {
              payload[key] = !!value[0]?.repr ? value[0].repr : null;
            } else {
              payload[key] = [];
              for (const record of value) {
                payload[key].push(record.repr);
              }
            }
            break;

          case 'datetime':
            if (!!value) {
              const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
              const dateUTC = utcToZonedTime(value, timeZone);
              payload[key] = dateUTC.toISOString();
            }
            break;

          case 'checkbox':
          case 'switch':
            payload[key] = !!value ? '1' : '0';
            break;

          case 'asset':
            noop(); // i valori degli asset gestiamo da altra parte
            break;

          default:
            payload[key] = !!value ? value : null;
        }
      }
    }

    if (error) {
      return 'err';
    }
    return payload;
  }

  /**
   * Tranfor boolean <-> string for field type boolean (checkbox and switch)
   * @param {IEntityComponent[]} config
   * @param {any} data - data to analyze
   * @param {boolean} flag - converte verse (true - convert boolean to string)
   */
  transformBooleanString(config: IEntityComponent[], data: any, flag: boolean = false): void {
    for (const field of config) {
      // to boolean
      if (flag) {
        if (typeof data[field.name] === 'string') {
          data[field.name] = !!data[field.name] && data[field.name] === '1';
        }
      }
      else {
        // to string
        if (!!data[field.name] && data[field.name] !== '0') {
          data[field.name] = '1';
        }
        else {
          data[field.name] = '0';
        }
      }

    }
  }

  /**
   * Get value as text (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   * @param {string} name? - propery name to access
   * @returns {string | boolean | number}  value of the item to show
   */
  getFieldValue(value: any, name?: string): string | boolean | number {
    switch (typeof value) {
      case 'string':
        return value;
      case 'number':
        return value.toString();
      case 'object':
        if (Array.isArray(value)) {
          return value.map(elem => this.getFieldValue(elem, name)).join(', ');
        }
        else {
          if (name) {
            return this.getFieldValue(value[name]);
          } else {
            const language = this._zLocaleSrv.getCurrentLanguage();
            if (!!value && value.title) {
              return this.getFieldValue(value.title);
            }
            else if (!!value && value.repr) {
              return this.getFieldValue(value.repr);
            }
            else if (value && value[language]) {
              return  value[language];
            }
            else if (value && value.value && value.value[language]) {
              return  value.value[language];
            }
            return '';
          }
        }
      case 'boolean':
        return value;
      default:
        return '';
    }
  }

  /**
   * Set property permissions with the permissions of the item
   * @param {string} property - property name
   * @param {any} itemPermissions - item permissions
   * @returns {any} return permissions per the property
   */
  setPropertyPermissions(property: string, itemPermissions: any): any {
    return {
      addable: itemPermissions.addable.includes(property),
      removable: itemPermissions.removable.includes(property),
      visible: itemPermissions.visible.includes(property),
      writable: itemPermissions.writable.includes(property)
    };
  }

  /**
   * Adapt data to form
   * @param {IEntityComponent[]} fieldsConfigList
   * @param {any} data - data to Adapt
   */
  adaptDataToForm(fieldsConfigList: IEntityComponent[], data: any): void {
    const formProperties: any =
      fieldsConfigList
        .filter(elem =>
          (elem.componentType === 'property') && (!!elem.entityComponentFormConfig) &&
          elem.idComponentRelated === null // they are only father property
        );

    for (const propConfig of formProperties) {
      if (propConfig.type === 'structure' && !propConfig.entityComponentWidget) {
        propConfig.entityComponentWidget = {type: propConfig.type};
      }
    }

    for (const propConfig of formProperties) {

      if (propConfig.entityComponentWidget.type === 'lookupSingleCopy') { // trasformare i record dell'array in oggetti {repr:, isNew} per conformità con la lookupSingle
        let value;
        if (!data || !data[propConfig.name]) {
          value = [];
        } else if (!Array.isArray(data[propConfig.name])) {
          value = [{repr: data[propConfig.name], isNew: false}];
        } else { //
          value =
            data[propConfig.name]
              .map(elem => {
                if(typeof elem === 'string') {
                  return {repr: elem, isNew: false}
                } else {
                  return elem;
                }
              });
        }
        data[propConfig.name] = cloneDeep(value);
      }
      else if (propConfig.entityComponentWidget.type.includes('lookup') || propConfig.entityComponentWidget.type === 'autocomplete') {
        let value;
        if (!data || !data[propConfig.name]) {
          value = [];
        } else if (!Array.isArray(data[propConfig.name])) {
          value = [data[propConfig.name]];
        } else {
          value = data[propConfig.name];
        }

        data[propConfig.name] = cloneDeep(value);
      }
      else if(propConfig.type === 'boolean') {
        this.transformBooleanString([propConfig], data, true);
      }
    }
  }
}
