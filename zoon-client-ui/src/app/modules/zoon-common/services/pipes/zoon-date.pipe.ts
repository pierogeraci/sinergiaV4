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

    if (datePattern !== null) {
      const checkDate = this.zViewSrv.checkTimeNeedDate(datePattern);
      const checkTime = this.zViewSrv.checkDPNeedTime(datePattern);
      const checkYear = this.zViewSrv.checkDPNeedYear(datePattern);
      let tmpStr = '';
      // A datetime field must never lose its date just because its configured
      // pattern contains only a time token (for example `LT`). Some existing
      // entity configurations use that pattern, while the value still
      // represents a complete date and time.
      const showDate = checkDate || checkTime;
      if (showDate) {
        // TODO future - assegnare patern in base al locale
        if (['creationDate', 'lastModified'].includes(fieldName)) {
          tmpStr = !!value ? datePipe.transform(value, pattern) : '';
        } else if (!!value) {
          let parsedValue = _moment(value);
          let offset = parsedValue.utcOffset();
          let tmpDate =  parsedValue.clone().subtract(offset, 'minute').toISOString()
          tmpStr = datePipe.transform(tmpDate,pattern);
        } else {
          tmpStr = '';
        }
      }

      // per adesso solo formato della data corto.
      if (checkTime) {
        let time= '';
        if (!!fieldName) {
          if (['creationDate', 'lastModified'].includes(fieldName)) {
            time = datePipe.transform(value, 'shortTime');
          } else if (!!value) {
            time = value.split('T')?.[1]?.slice(0, 5);
          } else {
            time = '';
          }
        } else {
          time = datePipe.transform(value, 'shortTime');
        }

        tmpStr = !! value ? tmpStr + ' ' + time : '';
      }
      // formato solo per anno
      if (checkYear) {
        tmpStr = !!value ? datePipe.transform(value, datePattern.toLowerCase()) : '';
      }
      return tmpStr;
    }
    else {
      return datePipe.transform(value, pattern);
    }
  }
}
