import {
  AfterViewInit,
  Component,
  Input,
  OnChanges,
  OnDestroy,
  OnInit,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import {AbstractControl, UntypedFormBuilder, UntypedFormGroup} from '@angular/forms';
import {MatDatepicker} from '@angular/material/datepicker';
import {DateAdapter} from '@angular/material/core';
import {CdkOverlayOrigin} from '@angular/cdk/overlay';

// components
import {SinergiaAvailableTimesListComponent} from './components/available-times-list/sinergia-available-times-list.component';

// models
import {IDatePattern, TStartView, ISubscriptionCollection, IDateTimeSettings, ILocalization, IDateValidation,
  IDisabled, ILabels, TTimeStep, ITimeValidation} from './models/date-time-picker.interface';
import {DATE_PATTERNS, DATEPICHER_YEAR_FORMATS, DEFAULT_SETTINGS, TIME_FORMAT_12H, TIME_FORMAT_24H, TIME_PATTERNS} from './settings/settings';
import {OverlayPanelRef} from '../../../../models/overlay-panel-ref';

// services
import {SinergiaOverlayService} from '../../../../services/sinergia-overlay.service';
import {SinergiaWindowOnresizeService} from '../../../../services/sinergia-window-onresize.service';
import {SinergiaUtilitiesService} from "../../../../services/sinergia-utilities.service";

// ext lib
import {cloneDeep, isEqual} from 'lodash';
import * as _moment from 'moment';
import {Moment} from 'moment/moment';
import {asyncScheduler, BehaviorSubject, combineLatest, Observable} from 'rxjs';
import {filter} from 'rxjs/operators';

@Component({
  selector: 'sinergia-date-time-picker',
  templateUrl: './sinergia-date-time-picker.component.html',
  styleUrls: ['./sinergia-date-time-picker.component.scss']
})
export class SinergiaDateTimePickerComponent implements OnInit, OnChanges, AfterViewInit, OnDestroy {
  @Input() formCtrl: AbstractControl;
  @Input() settings?: IDateTimeSettings;
  @Input() extTimesList?: string[];
  @Input() fieldName?: any;
  @Input() useUtc?: boolean = true;

  @ViewChild('picker') picker: MatDatepicker<any>;
  // Overlay
  @ViewChild(CdkOverlayOrigin, {static: false}) private _overlayOrigin: CdkOverlayOrigin;

  // init flag
  isInit: boolean;
  // flag to identify if the date is set internally
  isInternalDateSet: boolean;
  // event output control flag for susbribe 'formStatusChanges' when partial
  formStatusChangesDisabledFlag: boolean;

  // form of the date
  dateForm: UntypedFormGroup;

  // subscribers
  // formCtrlSubscription: ISubscriptionCollection;
  // formSubscription: ISubscriptionCollection;
  // dateFormSubscription: ISubscriptionCollection;
  // timeFormSubscription: ISubscriptionCollection;

  // Dialog ref
  timesListRef: OverlayPanelRef;

  // localization
  localization: ILocalization;

  // start view
  startView: TStartView;

  // date validation
  dateValidation: IDateValidation;
  // date validation
  timeValidation: ITimeValidation;

  // datepicker disabled
  dateDisabled: IDisabled;
  // timepicker disabled
  timeDisabled: IDisabled;

  // date labels
  dateLabels: ILabels;
  // time labels
  timeLabels: ILabels;

  // time lists
  availableTimesList: string[];
  // time step
  timeStep: TTimeStep;

  // sync formCtrl & extTimeList
  extTimeList$: Observable<any>;
  extTimeListSubject: BehaviorSubject<any>;
  formCtrl$: Observable<any>;
  formCtrlSubject: BehaviorSubject<any>;

  subscriptionCollection: ISubscriptionCollection;

  /**
   * @constructor
   * @param _fb
   * @param _dateAdapter
   * @param _zOverlaySrv
   * @param _zWindowOnResizeSrv
   */
  constructor(private _fb: UntypedFormBuilder,
              private _dateAdapter: DateAdapter<Date>,
              private _zOverlaySrv: SinergiaOverlayService,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {

    this.isInit = false;
    this.isInternalDateSet = false;
    this.formStatusChangesDisabledFlag = false;

    // localization
    this.localization = {} as ILocalization;

    // date/time validation
    this.dateValidation = {} as IDateValidation;
    this.timeValidation = {} as ITimeValidation;

    // disabled
    this.dateDisabled = {} as IDisabled;
    this.timeDisabled = {} as IDisabled;

    // date/time labels
    this.dateLabels = {} as ILabels;
    this.timeLabels = {} as ILabels;

    // init form
    this.dateForm = this._fb.group({
        date: [''],
        time: ['']
      }
    );

    // mark form control as touched for manage errors
    this.dateForm.get('date').markAsTouched();
    this.dateForm.get('time').markAsTouched();

    this.extTimeListSubject = new BehaviorSubject<any>(null);
    this.extTimeList$ = this.extTimeListSubject.asObservable();

    this.formCtrlSubject = new BehaviorSubject<any>(null);
    this.formCtrl$ = this.formCtrlSubject.asObservable();

    this.subscriptionCollection = {} as ISubscriptionCollection;

    // set default settings
    this.setSettings(DEFAULT_SETTINGS);
  }

  // Lifecycle hooks
  ngOnInit(): void { }

  /**
   * Manage statusChanges of the form passed control name & valueChanges of the settings
   * @param {SimpleChanges} changes
   */
  ngOnChanges(changes: SimpleChanges): void {
    /** Settings */
    if (!!changes?.settings?.currentValue) {
      this.setSettings(this.settings);
    } else if (!!changes?.settings && changes.settings.currentValue === null) {
      // set default settings
      this.setSettings(DEFAULT_SETTINGS);
    }

    /** Form Control */
    if (!!changes?.formCtrl) {
      if (!isEqual(changes.formCtrl.previousValue, changes.formCtrl.currentValue)) {
        // unsubscribe value/status changes
        this.unsubscribePickerInputEvents();
      } else {
        return;
      }

      if(!!this.subscriptionCollection['combineLatest']) {
        this.subscriptionCollection['combineLatest'].unsubscribe();
      }

      this.subscriptionCollection['combineLatest'] =
        combineLatest([this.formCtrl$, this.extTimeList$])
          .subscribe(responce => {
            if (!!responce[0] && !!responce[1]) {
                this.setDateTimeValue(responce[0]);

                // revedere la validazione al caricamento
                this.validateTimeInput();
            }
            else if (!responce[0]) {
              this.setDateTimeValue();
            }
          })

      // pass value on formCtrl change
      this.formCtrlSubject.next(this.formCtrl.value);

      if(!!this.subscriptionCollection['formCtrlValueChanges']) {
        this.subscriptionCollection['formCtrlValueChanges'].unsubscribe();
      }

      // set subscribe to value change of formCtrl
      this.subscriptionCollection['formCtrlValueChanges'] =
        this.formCtrl.valueChanges
          .subscribe(responce => {
            if (this.isInternalDateSet) {
              this.isInternalDateSet = false;
              return;
            }
            this.formCtrlSubject.next(this.formCtrl.value);
          });


      if(!!this.subscriptionCollection['formCtrlStatusChanges']) {
        this.subscriptionCollection['formCtrlStatusChanges'].unsubscribe();
      }

      // set subscribe to status change of formCtrl
      this.subscriptionCollection['formCtrlStatusChanges'] =
        this.formCtrl.statusChanges
          .subscribe(responce => {
            if (responce !== this.dateForm.controls.date.status || responce !== this.dateForm.controls.time.status) {
              this.formStatusChangesDisabledFlag = true;
              if (responce === 'INVALID') {
                this.dateForm.get('date')?.setErrors({incorrect: true});
                this.dateForm.get('time')?.setErrors({incorrect: true});
              } else {
                this.dateForm.get('date')?.setErrors(null);
                this.dateForm.get('time')?.setErrors(null);
              }
              this.formStatusChangesDisabledFlag = false;
            }
          });


      if(!!this.subscriptionCollection['formStatusChanges']) {
        this.subscriptionCollection['formStatusChanges'].unsubscribe();
      }

      // set subscribe to status change of dateForm
      this.subscriptionCollection['formStatusChanges'] =
        this.dateForm.statusChanges
          .subscribe(response => {
            if (response !== this.formCtrl.status && !this.formStatusChangesDisabledFlag) {
              if (response === 'INVALID') {
                this.formCtrl?.setErrors({incorrect: true});
                this.formCtrl.markAsDirty();
              } else {
                this.formCtrl?.setErrors(null);
                if (this.formCtrl.status !== 'DISABLED') {
                  this.formCtrl.markAsDirty();
                }
              }
            }
          });

      if(!!this.subscriptionCollection['formDateValueChanges']) {
        this.subscriptionCollection['formDateValueChanges'].unsubscribe();
      }

      // set subscribe to value change of field date
      this.subscriptionCollection['formDateValueChanges'] =
        this.dateForm.get('date').valueChanges
          .pipe(
            filter(elem => this.isInit)
          )
          .subscribe(response => {
            if (!!response) {
              let time = this.dateForm.controls.time.value;
              if (!!time && (time !== response.format('HH:mm'))) {
                let HHmm = time.split(':');

                response.set('hour',    Number(HHmm[0]));
                response.set('minute',  Number(HHmm[1]));
              }
              else if (!time) {
                // set time from responce
                if (!!this.availableTimesList && this.availableTimesList.length > 0) {
                  this.dateForm.controls.time.setValue(response.format(this.availableTimesList[0]))
                } else {
                  this.dateForm.controls.time.setValue(response.format('HH:mm'));
                }
              }

              this.isInternalDateSet = true;
              // old  & test
              // this.formCtrl.setValue(response.toISOString());
              // this.formCtrl.setValue(response.format('YYYY-MM-DDTHH:mm:ss.000Z'));

              // Solution
              this.formCtrl.setValue(response.utc(true).toISOString());

              // reset error status
              this.dateForm.get('date')?.setErrors(null);
            } else {
              if(response !== this.formCtrl.value) {
                this.formCtrl.setValue(null);
              }
            }
          });

      if (!!this.subscriptionCollection['formTimeValueChanges']) {
        this.subscriptionCollection['formTimeValueChanges'].unsubscribe();
      }

      // set subscribe to value change of field date
      this.subscriptionCollection['formTimeValueChanges'] =
        this.dateForm.get('time').valueChanges
          .pipe(
            filter(elem => this.isInit)
          )
          .subscribe(responce => {
            if (!!responce) {

              // check validity of the time
              let timeRegex = TIME_FORMAT_24H;
              if (this.localization.timeType === '12H') {
                timeRegex = TIME_FORMAT_24H;
              }

              if (!timeRegex.test(responce)) { // format error
                this.dateForm.get('time')?.setErrors({incorrect: true});
                return;
              } else if (!this.availableTimesList.includes(responce)) { // error for not contains into available list
                this.dateForm.get('time')?.setErrors({incorrect: true});
                return;
              }
              else {
                let HHmm = responce.split(':');

                let date = this.dateForm.controls.date.value;
                if (!date) {
                  date = _moment();
                }

                date.set('hour',    Number(HHmm[0]));
                date.set('minute',  Number(HHmm[1]));

                this.dateForm.controls.date.setValue(date);
              }
            }
            else {
              if(responce !== this.formCtrl.value) {
                this.formCtrl.setValue(null);
              }
            }
          });
    }
    else if (!!changes?.formCtrl && changes.formCtrl.currentValue === null) { // current value null
        // unsubscribe value change & status change
        this.unsubscribePickerInputEvents();

        // set value date value to null
        this.setDateTimeValue();
    }

    /** Set Ext times list */
    if (!!changes?.extTimesList?.currentValue) {
      if (!isEqual(changes.extTimesList.previousValue, changes.extTimesList?.currentValue)) {
        if (this.settings?.time?.timesList?.source === 'external') {
          if (!!this.timesListRef) {
            this.timesListRef.close();
          }

          // Gestione enable/disable con valorizzazione della lista esterna deve essere gestito esternamente

          this.availableTimesList = this.extTimesList;
          this.extTimeListSubject.next('external');
        }
      }
    }
  }

  ngAfterViewInit(): void {
    this.isInit = true;
    this.setDatepickerPattern();
    // asyncScheduler.schedule(() => {
    //   this.isInit = true;
    //   // this.setDatepickerPattern();
    //
    //   // revedere la validazione al caricamento
    //   this.validateTimeInput();
    // });
  }

  ngOnDestroy(): void {
    this.extTimeListSubject.complete();
    this.formCtrlSubject.complete();

    this.unsubscribePickerInputEvents();
  }
  // Lifecycle hooks

  /**
   * Unsubscribe events valueChanges & statusChanges
   */
  unsubscribePickerInputEvents(): void {
    // .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      if (!this.subscriptionCollection[key].closed) {
        this.subscriptionCollection[key].unsubscribe();
      }
    }
  }

  /**
   * Set new passed value
   * @param {string} newValue
   */
  setDateTimeValue(newValue: string = null): void {
    if (!newValue) {
      this.dateForm.controls.date.setValue(null);
      this.dateForm.controls.time.setValue(null);
    }
    else {
      let parsedValue = _moment(newValue);
      if (this.useUtc) {
        this.dateForm.controls.date.setValue(cloneDeep(parsedValue.utc(true)));
        this.dateForm.controls.time.setValue(cloneDeep(parsedValue.utc(true).format('HH:mm')));
      } else {
        let offset = parsedValue.utcOffset();
        let parsedValueDate = parsedValue.clone().subtract(offset, 'minute');

        // set date value
        this.dateForm.controls.date.setValue(cloneDeep(parsedValueDate));
        // get time without utc trasform
        this.dateForm.controls.time.setValue(cloneDeep(parsedValue.utcOffset(0).format('HH:mm')));
      }
    }
  }

  /**
   * Set settings
   */
  setSettings(settings: IDateTimeSettings): void {
    /** set Locale */
    if (!!settings.locale) {
      this.localization.locale = settings.locale;
      this._dateAdapter.setLocale(this.localization.locale);

      this.localization.format = _moment.localeData(this.localization.locale).longDateFormat('L'); // 'L' - Date (in local format)

      // set locale default date pattern
      if (!settings.datePattern) {
        settings.datePattern = 'L';
      }
    }

    /** date pattern */
    if (!!settings.datePattern) {
      let initDatePatternFlag = !!this.localization.datePattern && this.isInit;

      this.localization.datePattern = {} as IDatePattern;

      switch (settings.datePattern) {
        case 'LLLL':
          settings.datePattern = 'dddd,LL LT';
          break;
        case 'llll':
          settings.datePattern = 'dddd,ll LT';
          break;
        case 'LLL':
          settings.datePattern = 'LL LT';
          break;
        case 'lll':
          settings.datePattern = 'll LT';
          break;
        case 'YYYY':
          if (!settings.date) {
            settings.date = {};
          }

          if (!settings.date.startView) {
            settings.date.startView = 'multi-year';
          }
      }

      const patterns = settings.datePattern.split(' ');
      // Long Moment formats are expanded above (for example `llll` becomes
      // `dddd,ll LT`). The date token can therefore have punctuation around
      // it and is no longer an exact whitespace-separated value.
      const dateP = DATE_PATTERNS
        .slice()
        .sort((first, second) => second.length - first.length)
        .filter(pattern => settings.datePattern.includes(pattern));

      if (!!dateP && dateP.length > 0) {
        this.localization.datePattern.date = dateP[0];
      }

      const timeP =
        patterns
          .filter(elem => TIME_PATTERNS.includes(elem));

      if (!!timeP && timeP.length > 0) {
        this.localization.datePattern.time = timeP[0];
      }

      if (initDatePatternFlag) { // executes in case after loading it changes settings
        this.setDatepickerPattern();
      }
    }

    /** startView */
    if (!!settings.date?.startView) {
      this.startView = settings.date.startView;
    }

    /** Set min/max Date */
    if (!!settings.date?.dateValidation) {
      let validation = _moment.utc(settings.date?.dateValidation.minDate, 'YYYY-MM-DDThh:mm:ss.sssZ');
      if (validation.toString() === 'Invalid date') {
        this.dateValidation.minDate = validation;
      }

      validation = _moment.utc(settings.date?.dateValidation.maxDate, 'YYYY-MM-DDThh:mm:ss.sssZ');
      if (validation.toString() === 'Invalid date') {
        this.dateValidation.maxDate = validation;
      }
    }

    /** Disabled */
    // Le impostazioni sono ricalcolate a ogni cambio di permessi (es. lettura -> modifica):
    // un valore assente significa abilitato. Con i reactive form l'attributo [disabled]
    // non ha effetto sugli input, quindi lo stato va applicato ai controlli.
    this.dateDisabled.input = settings.date?.disabled?.input === true;
    this.dateDisabled.picker = settings.date?.disabled?.picker === true;
    this.timeDisabled.input = settings.time?.disabled?.input === true;
    this.timeDisabled.picker = settings.time?.disabled?.picker === true;
    for (const [name, disabled] of [['date', this.dateDisabled.input], ['time', this.timeDisabled.input]] as [string, boolean][]) {
      const control = this.dateForm.controls[name];
      if (disabled && control.enabled) {
        control.disable({emitEvent: false});
      } else if (!disabled && control.disabled) {
        control.enable({emitEvent: false});
      }
    }

    /** Labels */
    // set date labels
    if (!!settings.date?.labels?.input) {
      this.dateLabels.input = settings.date.labels.input;
    }

    if (!!settings.date?.labels?.error) {
      this.dateLabels.error = settings.date.labels.error;
    }

    // set time labels
    if (!!settings.time?.labels?.input) {
      this.timeLabels.input = settings.time.labels.input;
    }

    if (!!settings.time?.labels?.error) {
      this.timeLabels.error = settings.time.labels.error;
    }

    /** set time available list */
    if (!!settings.time?.timesList) {
      if (!!settings?.time?.type) {
        if (settings.time.type === '12H') {
          this.localization.timeType = '12H';
        } else {
          this.localization.timeType = '24H';
        }
      }

      if (settings.time.timesList?.source === 'internal') {

        // set step
        if (!!settings.time?.step) {
          this.timeStep = settings.time.step;
        }

        // set min/max Time
        if (!!settings.time?.timeValidation) {
          this.timeValidation.minTime = settings.time.timeValidation.minTime;
          this.timeValidation.maxTime = settings.time.timeValidation.maxTime;
        }

        // generate list from min to max
        // AM-PM -> gestire seguente stringhe AM- 09:00 PM- 06:00 (AM- 09:00 < PM- 06:00 => true)
        let prefix = ''; // per adesso gestisco solo time
        this.availableTimesList = [];

        // extremes
        let prefixedMinTimeValue = prefix + this.timeValidation.minTime;
        let prefixedMaxTimeValue = prefix + this.timeValidation.maxTime;

        let prefixedTimeValue = prefix + this.timeValidation.minTime;
        let timeValue = this.timeValidation.minTime;
        while(prefixedMinTimeValue <= prefixedTimeValue && prefixedMaxTimeValue > prefixedTimeValue) {
          this.availableTimesList.push(timeValue);

          let timeParts = timeValue.split(':');

          let hh = parseInt(timeParts[0]);
          let mm = parseInt(timeParts[1]);
          if (mm + this.timeStep >= 60) {
            mm = 0;
            hh++;
          }
          else {
            mm += this.timeStep
          }

          // manage 12H/24H
          if (prefix !== '') {
            // 12H
            if (prefix === 'AM' && hh > 12) {
              hh = 1;
              prefix = 'PM';
            }
            else {
              break;
            }
          }
          else { // 24H
            if (hh >= 24) {
              break;
            }
          }

          timeValue = (hh >= 10 ? hh.toString() : '0' + hh) + ':' + (mm >= 10 ? mm.toString() : '0' + mm);
          prefixedTimeValue = prefix + timeValue;
        }

        this.extTimeListSubject.next('internal');

        // this.dateForm.controls.time.setValue(null); // todo dove setto?
      }
      else { // external list
        // set time spinner on
        this.availableTimesList = null;
        if (!!this.timesListRef) {
          this.timesListRef.close();
        }

        this.extTimeListSubject.next(null);
      }
    }
  }

  /**
   * Set datepicker pattern
   */
  setDatepickerPattern(): void {
    if (!!this.localization.datePattern) {
      let dPattern = cloneDeep(DATEPICHER_YEAR_FORMATS);

      // set input date pattern
      if (!!this.localization.datePattern.date) {
        dPattern.parse.dateInput = this.localization.datePattern.date;
        dPattern.display.dateInput = this.localization.datePattern.date;
      }
      else { // set default date format in selected local
        dPattern.parse.dateInput = this.localization.format;
        dPattern.display.dateInput = this.localization.format;
      }

      // @ts-ignore
      this.picker.datepickerInput._dateFormats = dPattern;
    }
  }

  /**
   * View overlay with available time list
   */
  viewAvailableTimesList(): void {
    this.timesListRef = this._zOverlaySrv.open(this._overlayOrigin, SinergiaAvailableTimesListComponent, null, this.availableTimesList);

    this.timesListRef.afterClosed()
      .subscribe(response => {
        if (!!response && response !== 'noop') {
          this.dateForm.controls.time.setValue(response);
        }
        this.timesListRef = null;
      })
  }

  /**
   * Check field validity
   */
  isValid(formControlName: string): boolean {
    return this.dateForm.get(formControlName)?.valid as boolean;
  }

  /**
   * Year datepicker handler
   * @param {Moment} normalizedYear
   * @param {MatDatepicker<Moment>} datepicker
   */
  chosenYearHandler(normalizedYear: _moment.Moment, datepicker: MatDatepicker<any> | any): void {
    if (!!this.localization.datePattern?.date && ['YY', 'YYYY'].includes(this.localization.datePattern.date) && !!normalizedYear) {
      console.log('Normalized year: ', normalizedYear);
      this.dateForm.controls.date.setValue(normalizedYear);
      this.formCtrl.setValue(normalizedYear.toISOString());

      datepicker.close();
    }
  }

  /**
   * Month/Year datepicker handler
   */
  chosenMonthHandler(normalizedMonth: Moment, datepicker: MatDatepicker<any>) {
    if (!!this.localization.datePattern?.date && ['MM/YYYY'].includes(this.localization.datePattern.date) && !!normalizedMonth) {
      console.log('Normalized month: ', normalizedMonth);
      this.dateForm.controls.date.setValue(normalizedMonth);

      this.formCtrl.setValue(normalizedMonth.toISOString());

      datepicker.close();
    }
  }

  /**
   * Validate Time Input
   * @params {any} timeInput
   */
  validateTimeInput(timeInput = null): void {
    // let timeValue = this.dateForm.controls.time.value;
    // if (!!timeValue) {
    //   // check if format is correct
    //   let timeRegex = null;
    //   if (this.settings?.time?.type === '12H') {
    //     timeRegex = TIME_FORMAT_12H;
    //   } else {
    //     timeRegex = TIME_FORMAT_24H;
    //   }
    //
    //   if (!timeRegex.test(timeValue)) { // error
    //     // set error - mess invalid value
    //     this.dateForm.controls.time.setErrors({incorrect: true});
    //     // clear input
    //     this.dateForm.controls.time.setValue('');
    //   }
    //
    //   if (!this.availableTimesList.includes(timeValue)) {
    //     // set error - mess invalid value
    //     this.dateForm.controls.time.setErrors({incorrect: true});
    //
    //   }
    //
    //   if (!!timeInput) {
    //     timeInput.blur();
    //   }
    // }
  }
}
