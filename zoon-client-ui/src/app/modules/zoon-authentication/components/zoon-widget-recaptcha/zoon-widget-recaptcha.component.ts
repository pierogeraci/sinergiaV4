import {Component, EventEmitter, OnChanges, OnInit, Output} from '@angular/core';

// services
import {ZoonService} from '../../../../services/zoon.service';

@Component({
  selector: 'zoon-widget-recaptcha',
  templateUrl: './zoon-widget-recaptcha.component.html',
  styleUrls: ['./zoon-widget-recaptcha.component.scss']
})
export class ZoonWidgetRecaptchaComponent implements OnInit, OnChanges {
  /**
   * Variabile EventEmitter che passa al padre l'esito delle verifica della reCAPTCHA
   */
  @Output() resolved: EventEmitter<any> = new EventEmitter<any>();
  // key for reCAPTCHA
  siteKey: string;

  /**
   * @constructor
   * @param {ZoonService} _zoonSvr
   */
  constructor(private _zoonSvr: ZoonService) {
    this.siteKey = this._zoonSvr.getBuildCongif().siteKey;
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
