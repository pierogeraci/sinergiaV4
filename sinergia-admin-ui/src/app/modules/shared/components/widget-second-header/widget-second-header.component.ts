import {Component, Input, OnInit} from '@angular/core';
import {Location} from '@angular/common';
import {TranslateModule} from '@ngx-translate/core';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';
import {ISecondLineHeader} from '../../models/general-interface';
import {SECOND_LINE_HEADER_APPLICATIONS} from '../../../client/models/settings';

// services
import {I18nService} from '../../services/i18n.service';
import {SecondHeaderService} from './services/second-header.service';

@Component({
  selector: 'app-widget-second-header',
  imports: [
    TranslateModule,
    ...DEFAULT_IMPORTS
  ],
  standalone: true,
  templateUrl: './widget-second-header.component.html',
  styleUrl: './widget-second-header.component.scss'
})
export class WidgetSecondHeaderComponent implements OnInit {
  @Input() secondLineHeader: ISecondLineHeader;

  // current language
  language: string;

  /**
   * constructor
   * @param {I18nService} _I18nSrv
   * @param {Location} _location
   */
  constructor(private _I18nSrv: I18nService,
              private _location: Location) {
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Navigate to previous page
   */
  goToPreviousPage(): void {
    this._location.back();
  }

}
