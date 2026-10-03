/**
 * Interface of config user
 */
export interface IConfigUsers {
  applicationLanguage: string;
  id: number;
  idUser: number;
  notificationQuantityMax: number;
  notificationQuantityValidity: number;
}


/**
 * Interface of settings tag
 */
export interface ISettingsTag {
  jcrUUID: string;
  name: string;
  itemCount: any;
}

/**
 * Date-Time Picker Wrapper interface
 */
export interface IDateTimePickerWrapper {
  disabled:	boolean;
  showSpinners:	boolean;
  showSeconds: boolean;
  disableMinute: boolean;
  defaultTime: number[];
  stepHour:	number;
  stepMinute: number;
  stepSecond:	number;
  color: 'primary' | 'secondary' | 'error' | 'warning' | 'info' | 'success';
  enableMeridian: boolean;
  hideTime: boolean;
  touchUi: boolean;
  // ----------------------------------------------
  startView: string;  // 'month' | 'year' | 'multi-year';
}
