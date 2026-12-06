import {Component, EventEmitter, OnChanges, OnInit, Output} from '@angular/core';

// services
import {SinergiaService} from '../../../../services/sinergia.service';

@Component({
  selector: 'sinergia-widget-recaptcha',
  templateUrl: './sinergia-widget-recaptcha.component.html',
  styleUrls: ['./sinergia-widget-recaptcha.component.scss']
})
export class SinergiaWidgetRecaptchaComponent implements OnInit, OnChanges {
  /**
   * Variabile EventEmitter che passa al padre l'esito delle verifica della reCAPTCHA
   */
  @Output() resolved: EventEmitter<any> = new EventEmitter<any>();
  // key for reCAPTCHA
  siteKey: string;

  /**
   * @constructor
   * @param {SinergiaService} _sinergiaSvr
   */
  constructor(private _sinergiaSvr: SinergiaService) {
    this.siteKey = this._sinergiaSvr.getBuildCongif().siteKey;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnChanges(): void {
  }

  // ngOnDestroy(): void {
  //   // effettuare .unsubscribe
  // }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Metodo che imette verso padre l'esito della reCAPTCHA
   * @param {string} captchaResponse
   */
  public resolve(captchaResponse: string): void {
    this.resolved.emit(captchaResponse);
  }
}
