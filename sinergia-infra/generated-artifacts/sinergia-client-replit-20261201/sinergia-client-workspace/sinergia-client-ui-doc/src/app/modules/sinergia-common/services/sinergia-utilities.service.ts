import {Injectable} from '@angular/core';
import {UntypedFormGroup, UntypedFormBuilder, Validators, UntypedFormControl} from '@angular/forms';
import {Router} from '@angular/router';

// const
import {FIELD_AUTOCOMPLETE_SUFFIX, LOCALE_DATE_FORMATS, SNACKBAR_TIMEOUT} from '../../../config/config';

// service
import {SinergiaLocaleService} from '../../../services/sinergia-locale.service';
import {SinergiaSnackBarService} from '../components/sinergia-snack-bar/services/sinergia-snack-bar.service';
import {SinergiaStoreService} from '../../../services/sinergia-store.service';

// models
import {IFilter, ILabelFiltersApplied, SnackbarNoticeTypes, ISnackbarAction, ISnackbarNotice, IMultilingual} from '../../../models';
import {IItemData, IComponentConfig} from '../../../models';

// ext lib
import {format, isValid, parse} from 'date-fns';
import {utcToZonedTime} from 'date-fns-tz';
import {flattenDeep} from 'lodash';
import {Observable, Subject} from 'rxjs';

@Injectable()
export class SinergiaUtilitiesService {

  /**
   *
   * @constructor
   * @param {FormBuilder} fb
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {Router} _router
   * @param {SinergiaSnackBarService} zSnackBarSrv
   * @param {SinergiaStoreService} _zStoreSrv
   */
  constructor(private fb: UntypedFormBuilder,
              private _router: Router,
              private zLocaleSrv: SinergiaLocaleService,
              private zSnackBarSrv: SinergiaSnackBarService,
              private _zStoreSrv: SinergiaStoreService) { }

  /**
   * Initialization FormGroup
   * @param {any[]} elements
   * @returns {FormGroup} return Form created with FormBuilder
   */
  initializeFormGroup(elements: any[] = null): UntypedFormGroup {
    if (elements === null) {
      return new UntypedFormGroup({});
    }

    // inizializzo FormGroup in the base of the configuration
    const formControlNames = {};
    for (const element of elements) {
      // initialize based on the type of the field
      const type = element.entityComponentWidget ? element.entityComponentWidget.type : null;
      if (!type) {
        continue;
      }

      switch (element.entityComponentWidget.type) {
        case 'lookupSingle':
        case 'lookupSingleCopy':
        case 'lookupMultiple':
        case 'lookupMultipleCopy':
          // per multeplicity === 1 deve essere verificato il permesso di writable
          if (element.multeplicity === 1) {
            formControlNames[element.name] = [{value: null, disabled: !element.permissions.writable}];
            formControlNames[element.name + FIELD_AUTOCOMPLETE_SUFFIX] = [{value: '', disabled: !element.permissions.writable}];
          }
          // Per multeplicity > 1 deve essere verificato il permesso di addable ed removable
          else if (element.multeplicity > 1) {
            formControlNames[element.name] = [{value: [], disabled: !element.permissions.addable && !element.permissions.removable}];
            formControlNames[element.name + FIELD_AUTOCOMPLETE_SUFFIX] = [{value: '', disabled: !element.permissions.addable && !element.permissions.removable}];
          }
          break;
        case 'autocomplete':
          // per multeplicity === 1 deve essere verificato il permesso di writable
          if (element.multeplicity === 1) {
            formControlNames[element.name] = [{value: null, disabled: !element.permissions.writable}];
            formControlNames[element.name + FIELD_AUTOCOMPLETE_SUFFIX] = [{value: '', disabled: !element.permissions.writable}];
          }
          // Per multeplicity > 1 deve essere verificato il permesso di addable ed removable
          else if (element.multeplicity > 1) {
            formControlNames[element.name] = [{value: [], disabled: !element.permissions.addable && !element.permissions.removable}];
            formControlNames[element.name + FIELD_AUTOCOMPLETE_SUFFIX] = [{value: '', disabled: !element.permissions.addable && !element.permissions.removable}];
          }
          break;
        case 'input':
          formControlNames[element.name] = [{value: '', disabled: !element.permissions.writable}];
          break;
        case 'datetime':
          formControlNames[element.name] = [{value: '', disabled: !element.permissions.writable}];
          break;
        default:
          formControlNames[element.name] = [{value: '', disabled: !element.permissions.writable}];
          break;
      }

      // aggiungo validatori( se non sono null)
      if (element.validators) {
        const fieldValidators = [];
        if (element.validators.length !== 0){
          for (const validator of element.entityComponentFormConfig.validator.split(',')) {
            switch (validator) {
              case 'required': {
                fieldValidators.push(Validators.required);
                break;
              }
              case 'email': {
                fieldValidators.push(Validators.email);
                break;
              }
            }
          }
          formControlNames[element.name].push(fieldValidators);
        }
      }
    }
    return this.fb.group(formControlNames);
  }

  /**
   * Add form controll to form
   * @param {FormGroup} form - form
   * @param {string} name - name of form control
   * @param {boolean} disabled - permission disabled for form control
   * @param {string[]} validators - validators list
   */
  addFormControl(form: UntypedFormGroup, name: string, disabled: boolean, validators: string[] = []): void {
    if (!!form && !!name) {
      // process validators
      const fieldValidators = [];
      if (!validators) {
        validators = [];
      }

      for (const validator of validators) {
        switch (validator) {
          case 'required': {
            fieldValidators.push(Validators.required);
            break;
          }
          case 'email': {
            fieldValidators.push(Validators.email);
            break;
          }
        }
      }

      // add controll
      form.addControl(name, new UntypedFormControl({value: '', disabled}, fieldValidators));
    }
  }



            // TODO: delete after cancel of the SinergiaDate pipe
            /**
             * Check if datepicker does need time
             * @param {string} pattern
             * @returns {boolean}
             */
            checkDPNeedTime(pattern: string): boolean {
              return !!pattern && pattern.split(' ')
                .filter(elem =>
                  elem === 'LT'
                  || elem === 'LTS'
                  || elem === 'LLL'
                  || elem === 'lll'
                  || elem === 'LLLL'
                  || elem === 'llll'
                )
                .length !== 0;
            }


            /**
             * Check if time does need datepicker
             * @param {string} pattern
             * @returns {boolean}
             */
            checkTimeNeedDate(pattern: string): boolean {
              return !!pattern && pattern.split(' ')
                .filter(elem =>
                  elem === 'L'
                  || elem === 'l'
                  || elem === 'LL'
                  || elem === 'll'
                  || elem === 'LLL'
                  || elem === 'lll'
                  || elem === 'LLLL'
                  || elem === 'llll'
                )
                .length !== 0;
            }

            /**
             * Check if datepicker does need year
             * @param {string} pattern
             * @returns {boolean}
             */
            checkDPNeedYear(pattern: string): boolean {
              return !!pattern && pattern.split(' ')
                .filter(elem =>
                  elem === 'YY'
                  || elem === 'YYYY'
                )
                .length !== 0;
            }

  /**
   * Take initial name and surname
   * @params {string} name
   * @params {string} surname
   * @return string - initial name concat initial surname
   */
  initialNameSurname(name: string, surname: string): string {
    return name?.substr(0, 1).toUpperCase() + surname?.substr(0, 1).toUpperCase();
  }

  /**
   * get value as text (simple string, string[], and obj with key title)
   * @param value - value of the item to show
   * @param {string} name? - propery name to access
   * @returns {string | boolean | number}  value of the item to show
   */
  getObjValue(value: any, name?: string): string | boolean | number {
    switch (typeof value) {
      case 'string':
        return value;
      case 'number':
        return value.toString();
      case 'object':
        if (Array.isArray(value)) {
          return value.map(elem => this.getObjValue(elem, name)).join(', ');
        }
        else {
          if (name) {
            return this.getObjValue(value[name]);
          } else {
            const language = this.zLocaleSrv.getCurrentLanguage();
            if (!!value && value.title) {
              return this.getObjValue(value.title);
            }
            else if (!!value && value.repr) {
              return this.getObjValue(value.repr);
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
   * checks if filtered value is present
   * @param {string} filterValue
   * @param {IItemData} data
   * @param {IComponentConfig[]} filterables
   */
  filterData(filterValue: string, data: IItemData | any, filterables: IComponentConfig[]): boolean {
    const timeZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
    const filteredValue = filterValue.trim().toLowerCase();

    // check if filtered value is a string
    let checkedFormat = LOCALE_DATE_FORMATS.uts;
    let filteredValueDate = null;
    let checkFilteredValueDate = false;

    for (const [key, value] of Object.entries(LOCALE_DATE_FORMATS)) {
      filteredValueDate = parse(filteredValue, value, new Date());
      checkFilteredValueDate = isValid(filteredValueDate);
      if (checkFilteredValueDate) {
        checkedFormat = value; // save valid format
        break;
      }
    }

    for (const property of filterables) {
      let check = false;

      // property.componentRelatedName
      const propertyValue = (this.getObjValue(data[property.name], property.componentRelatedName) as string).toLowerCase();
      check = propertyValue.includes(filteredValue);

      // check if filterable type is date && !check && type of the data is date
      if (!check && !!checkFilteredValueDate && property.type === 'datetime') { // if has previous positive response, doesn't execute next check
        // UTC DATE !!!!!!!!!!!!!!!!!!
        const dateUTC = utcToZonedTime(new Date(propertyValue), timeZone);
        // compare the UTC date
        check = (format(dateUTC, checkedFormat) === format(filteredValueDate, checkedFormat)); // ignore time part
      }

      if (check) {
        return true;
      }
    }

    return false;
  }

  /**
   * Build label filters
   * @param {IFilter[]} search
   * @param {ILabelFiltersApplied} labelFilterApplied
   * @returns {string} - label for filters applied
   */
  buildFilterLabel(search: IFilter[], labelFilterApplied: ILabelFiltersApplied): any {
    search = flattenDeep(search);
    const language = this.zLocaleSrv.getCurrentLanguage();

    for (const param of search) {
      if (!!param.labelDataMultilingual) {
        labelFilterApplied[param.type] = labelFilterApplied[param.type] + param.labelDataMultilingual[language] + ' * ';
      }
    }

    // remove ' * '
    for (const [key, value] of Object.entries(labelFilterApplied)) {
      if (!!value) {
        labelFilterApplied[key] = value.slice(0, -3);
      }
    }
    return labelFilterApplied;
  }


  /**
   * Method for view snackbar
   * @param {SnackbarNoticeTypes} type
   * @param {IMultilingual} message - message to view
   * @param {ISnackbarAction} actions
   * @param {number} timeOut
   * @param {boolean} closeButton
   * @return {Observable<boolean>} reference of the notice
   */
  viewSnackBar(type: SnackbarNoticeTypes = 'done',
               message: IMultilingual,
               actions: ISnackbarAction[] = [],
               timeOut: number = SNACKBAR_TIMEOUT,
               closeButton: boolean = true): Observable<boolean> {
    const snackbar: ISnackbarNotice = {
      type,
      timeOut,
      closeButton,
      message,
      actions,
      afterDismissed: new Subject()
    };

    this.zSnackBarSrv.setSnackbar(snackbar);
    return snackbar.afterDismissed.asObservable();
  }

  /**
   * Estrae i messaggi della regola di validazione item da una risposta di errore.
   *
   * Il backend restituisce {errorCode, messages[]}, ma ogni microservizio attraversato
   * (engine -> core -> client) reincapsula il corpo della risposta come stringa dentro
   * il proprio campo `message`: il payload che arriva qui è quindi JSON annidato su più
   * livelli. Questo metodo scende nell'annidamento finché non trova l'array `messages`.
   *
   * @param {any} error - corpo dell'errore HTTP (err.error)
   * @return {string[]} messaggi di validazione, array vuoto se l'errore è di altra natura
   */
  extractValidationMessages(error: any): string[] {
    const MAX_DEPTH = 8;
    let current: any = error;

    for (let depth = 0; depth < MAX_DEPTH; depth++) {
      if (current == null) {
        return [];
      }

      if (typeof current === 'string') {
        const trimmed = current.trim();
        if (!trimmed.startsWith('{') && !trimmed.startsWith('[')) {
          return [];
        }
        try {
          current = JSON.parse(trimmed);
        } catch (e) {
          return [];
        }
        continue;
      }

      if (Array.isArray(current.messages) && current.messages.length > 0) {
        return current.messages.filter((message: any) => typeof message === 'string' && !!message.trim());
      }

      // scendi nel livello successivo dell'incapsulamento
      current = current.message ?? current.systemMessage ?? null;
    }

    return [];
  }

  /**
   * Mostra in snackbar gli eventuali messaggi della regola di validazione item.
   *
   * @param {any} error - corpo dell'errore HTTP (err.error)
   * @return {boolean} true se è stato mostrato almeno un messaggio
   */
  viewValidationErrors(error: any): boolean {
    // Eliminazione bloccata: l'item è una cartella che contiene ancora elementi figli.
    // Il codice arriva annidato come testo nel corpo dell'errore, quindi si cerca nella sua serializzazione.
    let serialized = '';
    try {
      serialized = typeof error === 'string' ? error : JSON.stringify(error ?? '');
    } catch (e) {
      serialized = '';
    }
    if (serialized.includes('BUSINESS_RULE_VIOLATION_HIERARCHY_CONTAINER_NOT_EMPTY')) {
      this.viewSnackBar('error', {
        it: 'Non è possibile eliminare l\'elemento poiché contiene altri elementi figli.',
        en: 'The item cannot be deleted because it contains child items.'
      });
      return true;
    }

    const messages = this.extractValidationMessages(error);
    if (messages.length === 0) {
      return false;
    }

    const text = messages.join(' ');
    this.viewSnackBar('error', {it: text, en: text});
    return true;
  }

  /**
   * Reset Label entity Filter Applied
   * @return {ILabelFiltersApplied} labelFilterApplied
   */
  resetLabelEntityFilter(): ILabelFiltersApplied {
    return {
      labelPeriodUpdate: '',
      recordsOrderBy: '',
      system: '',
      general: '',
      generalEntity: '',
      custom: '',
    };
  }
}
