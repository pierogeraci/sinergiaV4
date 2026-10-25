import { Injectable } from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {TranslateService} from '@ngx-translate/core';
import {TranslateHttpLoader} from '@ngx-translate/http-loader';

// ext libs
import {Observable} from 'rxjs';

// settings
import {LANGUAGES_AVAILABLE} from '../models/settings';


@Injectable({
  providedIn: 'root'
})
export class I18nService {

  /**
   * @constructor
   * @param {TranslateService} translate
   */
  constructor(private translate: TranslateService) {
    // this language will be used as a fallback when a translation isn't found in the current language
    // translate.setDefaultLang(DEFAULT_LANGUAGE);
  }

  /**
   * Set default Lang
   */
  useDefaultLang(): void {
    this.translate.use(this.translate.getDefaultLang());
  }

  /**
   * Set locale
   * @param {string} locale - locale to set
   */
  public setLocale(locale: string): void {
    if (LANGUAGES_AVAILABLE.includes(locale)) {
      // The supported English locale uses the existing en.json catalogue.
      this.translate.use(locale === 'en-GB' ? 'en' : locale);
    } else if (this.getCurrentLocale() === undefined) {
      this.useDefaultLang();
    }
  }

  /**
   * Gets the translated value of a key  //(or an array of keys)
   * @param key
   * @return {Observable<string>} Observable del metodo getTranslate
   *
   * @example Da utilizzare nel COMPONENTE
   * nomeFunzione(key): any {
   *  this.sinergiaLocaleServ.getTranslate(key)
   *    .subscribe(data => {
   *      this.nomeVariabile = data; // assegnazione della key tradotta
   *    });
   * }
   */
  public getTranslate(key: string | string[]): Observable<string> {
    // @ts-ignore
    const translate = this.translate.get(key);
    // @ts-ignore
    return  translate ? translate : of(key);
  }

  /**
   * Makes join with new keys for specific language
   */
  setTranslation(data: any): void {
    this.translate.setTranslation(this.translate.currentLang, data, true);
  }

  /**
   * Returns the lang currently used
   * @returns {string} return code of the current language
   * @example 'it', 'en'
   */
  getCurrentLanguage(): string {
    return this.translate.currentLang.substring(0, 2);
  }

  /**
   * Returns the current locale (es: it-IT)
   */
  getCurrentLocale(): string {
    return this.translate.currentLang;
  }

}

// AoT requires an exported function for factories
/**
 * Custom loader for ngx-translate
 * @constructor
 * @param {HttpClient} http
 */
export function HttpLoaderFactory(http: HttpClient) {
  return new TranslateHttpLoader(http, './assets/i18n/', '.json');
}
