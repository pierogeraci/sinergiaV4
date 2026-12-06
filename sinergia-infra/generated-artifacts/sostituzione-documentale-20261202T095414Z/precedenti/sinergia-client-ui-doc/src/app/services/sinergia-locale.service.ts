import {Injectable} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';
import {HttpClient} from '@angular/common/http';

// ext lib
import {TranslateHttpLoader} from '@ngx-translate/http-loader';
import {Observable, of} from 'rxjs';

// consts
import {LANGUAGES_AVAILABLE} from '../config/config';

@Injectable({
  providedIn: 'root'
})
export class SinergiaLocaleService {

  /**
   * @constructor
   * @param {TranslateService} translate
   */
  constructor(private translate: TranslateService) { }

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
      this.translate.use(locale);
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




