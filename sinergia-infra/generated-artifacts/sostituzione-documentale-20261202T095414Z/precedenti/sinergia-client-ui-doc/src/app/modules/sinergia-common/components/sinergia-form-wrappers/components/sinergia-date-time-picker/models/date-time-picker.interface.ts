import {Subscription} from 'rxjs';
import {Moment} from 'moment/moment';

/** start view type */
export type TStartView = 'month' | 'year' | 'multi-year'
/** Time step */
export type TTimeStep = 1 | 5 | 10 | 15 | 20 | 30;
/** Time step */
export type TTimeType = '24H' | '12H';
/** Time source list of available values type */
export type TSource = 'internal' | 'external';

/** date pattern interface */
export interface IDatePattern {
  date: string;
  time: string;
}

/**  */
export interface ISubscriptionCollection {
  valueChanges:   Subscription;
  statusChanges:  Subscription;
}

/**  */
export interface IDateTimeSettings {
  locale?: string;
  datePattern?: string;
  date?: IDateSettings,
  time?: ITimeSettings
}

/**  */
export interface IDateSettings {
  dateValidation?: IDateValidation,
  startView?: TStartView,
  disabled?: IDisabled,
  labels?: ILabels
}

/**  */
export interface ITimeSettings {
  labels?: ILabels,
  type?: TTimeType,
  timeValidation?: ITimeValidation,
  step?: TTimeStep,
  timesList?: ITimesList,
  disabled?: IDisabled
}

/**  */
export interface ITimesList {
  source: TSource,
  autocomplete: boolean // per adesso non vienne gestito
}

/**  */
export interface IDateValidation {
  minDate?: Moment | string,
  maxDate?: Moment | string
}

/**  */
export interface ITimeValidation {
  minTime?: string,  // incluso
  maxTime?: string   // escluso
}

/**  */
export interface IDisabled {
  input?: boolean,
  picker?: boolean
}

/**   */
export interface ILabels {
  input: IMultilingual,
  error: IMultilingual
}

  /** Interface of the labels */
  export interface IMultilingual {
    [locale: string]: string;
  }

/** Contains locale information */
export interface ILocalization {
  locale: string;
  format: string;
  datePattern: IDatePattern;
  timeType: TTimeType;
}
