import {Component, Inject, OnDestroy, OnInit} from '@angular/core';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';

// ext lib
import {TranslateService} from '@ngx-translate/core';

// models
import {IConfirmDialog, IMultilingual} from '../../../../models';

// services
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';

/**
 * Testi di riserva per le chiavi usate dal dialogo.
 *
 * Servono perché il dialogo deve restare leggibile anche quando il dizionario di
 * traduzione non risponde: senza di questi l'utente vedrebbe una finestra con i
 * pulsanti privi di etichetta e non saprebbe quale preme.
 */
const FALLBACK_LABELS: { [key: string]: IMultilingual } = {
  'sinergia-confirm-dialog.accept.label': {it: 'Conferma', en: 'Confirm'},
  'sinergia-confirm-dialog.reject.label': {it: 'Annulla', en: 'Cancel'},
  'sinergia-client.widget-item.title-confirm': {it: 'Attenzione', en: 'Attention'}
};

@Component({
  selector: 'sinergia-widget-confirm-dialog',
  templateUrl: './sinergia-widget-confirm-dialog.component.html',
  styleUrls: ['./sinergia-widget-confirm-dialog.component.scss']
})
export class SinergiaWidgetConfirmDialogComponent implements OnInit, OnDestroy {
  // current language
  language: string;

  /**
   * Testi già risolti.
   *
   * Vengono calcolati qui invece che nel template perché il filtro di traduzione
   * usato in interpolazione restituiva stringa vuota in questo dialogo, lasciando
   * la finestra completamente priva di testo.
   */
  titleText = '';
  messageText = '';
  labelConfirm = '';
  labelReject = '';

  /**
   * Sinergia Common - Confirm dialog
   *
   * @constructor
   * @param {MatDialogRef} _matDialogRef
   * @param data
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {TranslateService} _translateSrv
   */
  constructor(private _matDialogRef: MatDialogRef<SinergiaWidgetConfirmDialogComponent>,
              @Inject(MAT_DIALOG_DATA) public data: IConfirmDialog,
              private _zLocaleSrv: SinergiaLocaleService,
              private _translateSrv: TranslateService
              ) {
    // set current language
    this.language = this.readCurrentLanguage();

    // check labelButtonConfim label
    if (!data.labelButtonConfim) {
      data.labelButtonConfim = 'sinergia-confirm-dialog.accept.label';
    }

    this.titleText = this.resolveText(data.title, 'sinergia-client.widget-item.title-confirm');
    this.messageText = this.resolveText(data.message);
    this.labelConfirm = this.resolveKey(data.labelButtonConfim);
    this.labelReject = this.resolveKey('sinergia-confirm-dialog.reject.label');
  }

  ngOnInit(): void {
  }

  ngOnDestroy(): void {
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Lingua corrente, con ripiego sull'italiano se il servizio non è ancora pronto.
   *
   * @return {string} codice lingua a due lettere
   */
  private readCurrentLanguage(): string {
    try {
      return this._zLocaleSrv.getCurrentLanguage() || 'it';
    } catch (error) {
      return 'it';
    }
  }

  /**
   * Risolve un testo che può essere una chiave di traduzione oppure un contenuto
   * già scritto per lingua (per esempio un messaggio configurato dall'utente).
   *
   * @param {string | IMultilingual} value valore da risolvere
   * @param {string} fallbackKey chiave da usare quando il valore è assente
   * @return {string} testo da mostrare
   */
  private resolveText(value: string | IMultilingual, fallbackKey: string = null): string {
    if (!value) {
      return !!fallbackKey ? this.resolveKey(fallbackKey) : '';
    }

    if (typeof value === 'object') {
      // Testo già pronto: va mostrato così com'è, senza passare dal dizionario,
      // altrimenti verrebbe scambiato per una chiave di traduzione.
      const perLanguage = value[this.language] || value['it'] || value['en'];
      if (!!perLanguage) {
        return perLanguage;
      }

      const anyValue = Object.keys(value).map(k => value[k]).find(v => !!v);
      return !!anyValue ? anyValue : '';
    }

    return this.resolveKey(value);
  }

  /**
   * Traduce una chiave restando leggibile in ogni caso: se il dizionario non
   * risponde usa il testo di riserva, e in mancanza di questo la stringa ricevuta.
   *
   * @param {string} key chiave di traduzione (o testo semplice)
   * @return {string} testo da mostrare
   */
  private resolveKey(key: string): string {
    if (!key) {
      return '';
    }

    let translated: string = null;

    try {
      const value = this._translateSrv.instant(key);
      if (typeof value === 'string' && value.trim() !== '' && value !== key) {
        translated = value;
      }
    } catch (error) {
      translated = null;
    }

    if (!!translated) {
      return translated;
    }

    const fallback = FALLBACK_LABELS[key];
    if (!!fallback) {
      return fallback[this.language] || fallback['it'];
    }

    // Non è una chiave conosciuta: è già il testo da mostrare.
    return key;
  }

  /**
   * Method for close dialog for reject
   */
  doRejectDialog(): void {
    this._matDialogRef.close(false);
  }

  /**
   * Method for close dialog for accept
   */
  doAcceptDialog(): void {
    this._matDialogRef.close(true);
  }
}
