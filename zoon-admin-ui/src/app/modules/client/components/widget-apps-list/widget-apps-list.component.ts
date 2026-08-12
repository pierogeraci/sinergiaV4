import {Component, OnChanges, OnInit, SimpleChanges} from '@angular/core';


// services
import {I18nService} from '../../../shared/services/i18n.service';
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';

// ext libs
import cloneDeep from 'lodash/cloneDeep';
import {isEqual} from 'lodash';

// settings
import {SECOND_LINE_HEADER_APPLICATIONS} from '../../models/settings';


@Component({
  selector: 'app-widget-apps-list',
  standalone: false,
  templateUrl: './widget-apps-list.component.html',
  styleUrl: './widget-apps-list.component.scss'
})
export class WidgetAppsListComponent implements OnInit, OnChanges  {
  // spinner flag
  isLoading: boolean = false;


  /**
   * @constructor
   * @param _I18nSrv
   * @param _SecondHeaderSrv
   */
  constructor(private _I18nSrv: I18nService,
              private _SecondHeaderSrv: SecondHeaderService) {

    // set display second line header
    //this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_APPLICATIONS);

  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {

  }

  ngOnChanges(changes: SimpleChanges): void {
  }

  // Lifecycle hooks - Angular  (end)

}
