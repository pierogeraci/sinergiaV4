import {IDateTimeSettings} from '../models/date-time-picker.interface';

/** Datepicker year formats */
export const DATEPICHER_YEAR_FORMATS = {
  parse: {
    dateInput: 'DD/MM/YYYY',
  },
  display: {
    dateInput: 'DD/MM/YYYY',
    monthYearLabel: 'YYYY',
    dateA11yLabel: 'LL',
    monthYearA11yLabel: 'MMMM YYYY',
  }
}

/** Date patterns */
export const DATE_PATTERNS = [ 'L', 'l', 'LL', 'll', 'LLL', 'lll', 'LLLL', 'llll', 'YY', 'YYYY', 'MM/YYYY'];
export const TIME_PATTERNS = [ 'LT','LTS',];

/** Time format regex */
export const TIME_FORMAT_12H = /^(0?[1-9]|1[0-2]):[0-5][0-9]$/;             // HH:MM 12-hour format, optional leading 0
export const TIME_FORMAT_24H = /^([0-9]|0[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$/; // HH:MM 24-hour format, optional leading 0

// default settings for date-time-pikers
export const DEFAULT_SETTINGS: IDateTimeSettings = {
  locale: 'it',
  datePattern: null,
  date: {
    dateValidation: {
      minDate: '1900-01-01T00:00:00.000Z',
      maxDate: '2100-01-01T00:00:00.000Z'
    },
    startView: 'month',
    disabled: {
      input: false,
      picker: false
    },
    labels: {
      input: {
        it: 'Seleziona data',
        en: 'Choose a date'
      },
      error: {
        it: 'Informazione non valida',
        en: 'Invalid Information'
      }
    },
  },
  time: {
    labels: {
      input: {
        it: 'Seleziona l\'ora',
        en: 'Choose a time'
      },
      error: {
        it: 'Informazione non valida',
        en: 'Invalid Information'
      }
    },
    type: '24H',
    timeValidation: {
      minTime: '00:00',
      maxTime: '24:00'
    },
    step: 1,
    timesList: {
      source: 'internal',
      autocomplete: false
    },
    disabled: {
      input: false,
      picker: false
    }
  }
}

// export const YEAR_MONTH_DEFAULT_SETTINGS: ISettings = {
//   locale: 'it',
//   datePattern: 'YYYY',
//   date: {
//     dateValidation: {
//       minDate: '1900-01-01T00:00:00.000Z',
//       maxDate: '2100-01-01T00:00:00.000Z'
//     },
//     startView: 'multi-year',
//     disabled: {
//       input: false,
//       picker: false
//     },
//     labels: {
//       input: {
//         it: 'Seleziona anno',
//         en: 'Selecit year',
//         ja: '年を選択'
//       },
//       error: {
//         it: 'Errore',
//         en: 'Error',
//         ja: 'エラー'
//       }
//     },
//   },
//   time: {
//     labels: {
//       input: {
//         it: null,
//         en: null,
//         ja: null
//       },
//       error: {
//         it: null,
//         en: null,
//         ja: null
//       }
//     },
//     type: '24H',
//     timeValidation: {
//       minTime: '00:00',
//       maxTime: '24:00'
//     },
//     step: 5,
//     timesList: {
//       source: 'internal',
//       autocomplete: false
//     },
//     disabled: {
//       input: false,
//       picker: false
//     }
//   }
// }
//
// export const DATE_DEFAULT_SETTINGS: ISettings = {
//   locale: 'it',
//   datePattern: null,
//   date: {
//     dateValidation: {
//       minDate: '1900-01-01T00:00:00.000Z',
//       maxDate: '2100-01-01T00:00:00.000Z'
//     },
//     startView: 'month',
//     disabled: {
//       input: false,
//       picker: false
//     },
//     labels: {
//       input: {
//         it: 'Seleziona data',
//         en: 'Select date',
//         ja: '日付を選択'
//       },
//       error: {
//         it: 'Errore',
//         en: 'Error',
//         ja: 'エラー'
//       }
//     },
//   },
//   time: {
//     labels: {
//       input: {
//         it: null,
//         en: null,
//         ja: null
//       },
//       error: {
//         it: null,
//         en: null,
//         ja: null
//       }
//     },
//     type: '24H',
//     timeValidation: {
//       minTime: '00:00',
//       maxTime: '24:00'
//     },
//     step: 5,
//     timesList: {
//       source: 'internal',
//       autocomplete: false
//     },
//     disabled: {
//       input: false,
//       picker: false
//     }
//   }
// }
//
// export const DATE_TIME_DEFAULT_SETTINGS: ISettings = {
//   locale: 'it',
//   datePattern: 'L LT',
//   date: {
//     dateValidation: {
//       minDate: '1900-01-01T00:00:00.000Z',
//       maxDate: '2100-01-01T00:00:00.000Z'
//     },
//     startView: 'month',
//     disabled: {
//       input: false,
//       picker: false
//     },
//     labels: {
//       input: {
//         it: 'Seleziona data',
//         en: 'Select date',
//         ja: '日付を選択'
//       },
//       error: {
//         it: 'Errore',
//         en: 'Error',
//         ja: 'エラー'
//       }
//     },
//   },
//   time: {
//     labels: {
//       input: {
//         it: 'Seleziona l\'ora',
//         en: 'Select time',
//         ja: '時間を選択'
//       },
//       error: {
//         it: 'Errore',
//         en: 'Error',
//         ja: 'エラー'
//       }
//     },
//     type: '24H',
//     timeValidation: {
//       minTime: '09:00',
//       maxTime: '18:00'
//     },
//     step: 10,
//     timesList: {
//       source: 'internal',
//       autocomplete: false
//     },
//     disabled: {
//       input: false,
//       picker: false
//     }
//   }
// }
