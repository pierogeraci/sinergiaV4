import {Component, OnInit} from '@angular/core';
import {Router, RouterOutlet} from '@angular/router';

// services
import {I18nService} from './modules/shared/services/i18n.service';
import {WindowsOnResizeService} from './modules/shared/services/windows-on-resize.service';

// const
import {DEFAULT_IMPORTS, SHARED_IMPORTS} from './modules/shared/models/imports';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.scss'],
  imports: [
    RouterOutlet,
    ...DEFAULT_IMPORTS,
    ...SHARED_IMPORTS
  ],
  standalone: true
})
export class AppComponent implements OnInit {
  title = 'sinergia-admin-ui';
  isLoading: boolean = false;

  /**
   * @constructor
   * @param {Router} _router
   * @param {I18nService} _I18nSrv
   * @param {WindowsOnResizeService} _zWindowsOnResizeSrv
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService,
              private _zWindowsOnResizeSrv: WindowsOnResizeService) {
    // this._I18nSrv.addLangs(['en-EN']);
    // this._I18nSrv.setDefaultLang('en');
    this._I18nSrv.setLocale('it-IT');
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // manage onresize events
    window.onresize = () => {
      this._zWindowsOnResizeSrv.setWindowOnResize$({width: window.innerWidth, height: window.innerHeight});
    };
  }
  // Lifecycle hooks - Angular  (end)
}
