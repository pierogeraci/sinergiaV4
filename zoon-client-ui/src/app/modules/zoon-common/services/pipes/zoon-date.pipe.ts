import {Pipe, PipeTransform} from '@angular/core';
import {DatePipe} from '@angular/common';
import * as _moment from 'moment';

// services
import {ZoonLocaleService} from '../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../zoon-utilities.service';

@Pipe({
  name: 'zoonDate'
})
export class ZoonDatePipe implements PipeTransform {
  /**
   * @constructor
   */
  constructor(private zLocaleSrv: ZoonLocaleService,
              private zViewSrv: ZoonUtilitiesService) {}

  transform(value: string, pattern: string = 'shortDate', datePattern: string | null, fieldName: string): string {
    const datePipe: DatePipe = new DatePipe(this.zLocaleSrv.getCurrentLocale());

    if (datePattern !== null && !!datePattern?.trim()) {
      if (!value) {
        return '';
      }

      const parsedValue = _moment(value);
      if (!parsedValue.isValid()) {
        return '';
      }

      // datePattern is a Moment format coming from the Admin UI (for example
      // `llll` or `LT`). Format the complete value with that pattern instead
      // of rendering a short date and appending a separately parsed time.
      const locale = this.zLocaleSrv.getCurrentLanguage().split('-')[0];
      parsedValue.locale(locale);

      const checkDate = this.zViewSrv.checkTimeNeedDate(datePattern);
      const checkTime = this.zViewSrv.checkDPNeedTime(datePattern);
      let effectivePattern = datePattern.trim();

      // A datetime value must never be displayed as time only. Existing
      // configurations can contain LT/LTS even though the field is datetime.
      if (checkTime && !checkDate) {
        effectivePattern = `${parsedValue.localeData().longDateFormat('L')} ${effectivePattern}`;
      }

      return parsedValue.format(effectivePattern);
    }

    return datePipe.transform(value, pattern);
  }
}
