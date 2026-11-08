import {Pipe, PipeTransform} from '@angular/core';
import {DatePipe} from '@angular/common';
import * as _moment from 'moment';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../sinergia-utilities.service';

/**
 * Formats accepted from the backend. The engine serialises some dates with the
 * Italian `dd/MM/yyyy` pattern (asset versions) while the rest of the platform
 * uses ISO 8601: both must be rendered without throwing in the template,
 * because a pipe exception aborts the whole change detection cycle (NG02100).
 */
const SUPPORTED_INPUT_FORMATS: string[] = [
  'DD/MM/YYYY HH:mm:ss',
  'DD/MM/YYYY HH:mm',
  'DD/MM/YYYY',
  'YYYY-MM-DD HH:mm:ss',
  'YYYY-MM-DD HH:mm',
  'YYYY-MM-DD'
];

@Pipe({
  name: 'sinergiaDate'
})
export class SinergiaDatePipe implements PipeTransform {
  /**
   * @constructor
   */
  constructor(private zLocaleSrv: SinergiaLocaleService,
              private zViewSrv: SinergiaUtilitiesService) {}

  transform(value: any, pattern: string = 'shortDate', datePattern: string | null, fieldName: string): string {
    const parsedValue = this.parseValue(value);

    // Null, empty and unparsable values must render as empty text instead of
    // raising an error inside the template.
    if (parsedValue === null) {
      return '';
    }

    if (datePattern !== null && !!datePattern?.trim()) {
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

    const datePipe: DatePipe = new DatePipe(this.zLocaleSrv.getCurrentLocale());

    try {
      return datePipe.transform(parsedValue.toDate(), pattern) || '';
    } catch {
      // An unknown Angular pattern must not break the page rendering.
      return '';
    }
  }

  /**
   * Normalize every value accepted from the backend into a valid Moment.
   * @param {any} value - raw value (ISO string, `dd/MM/yyyy` string, Date, timestamp)
   * @return {any} a valid Moment instance, or null when the value cannot be interpreted
   */
  private parseValue(value: any): any {
    if (value === null || value === undefined || value === '') {
      return null;
    }

    if (value instanceof Date || typeof value === 'number') {
      const fromNative = _moment(value);
      return fromNative.isValid() ? fromNative : null;
    }

    if (typeof value !== 'string') {
      return null;
    }

    const rawValue = value.trim();
    if (!rawValue) {
      return null;
    }

    // ISO 8601 first (strict), then the explicit backend formats.
    const isoValue = _moment(rawValue, _moment.ISO_8601, true);
    if (isoValue.isValid()) {
      return isoValue;
    }

    const knownFormatValue = _moment(rawValue, SUPPORTED_INPUT_FORMATS, true);
    if (knownFormatValue.isValid()) {
      return knownFormatValue;
    }

    // Last resort: delegate to the native parser (avoids Moment's deprecation
    // warning) so locale specific strings keep working as before.
    const nativeValue = new Date(rawValue);
    return isNaN(nativeValue.getTime()) ? null : _moment(nativeValue);
  }
}
