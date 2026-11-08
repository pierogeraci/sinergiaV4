import { Component } from '@angular/core';

// settings
import {SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT} from '../../models/settings';

// services
import {SecondHeaderService} from '../../../shared/components/widget-second-header/services/second-header.service';

@Component({
  selector: 'app-widget-organization-chart-home',
  standalone: false,
  templateUrl: './widget-organization-chart-home.component.html',
  styleUrl: './widget-organization-chart-home.component.scss'
})
export class WidgetOrganizationChartHomeComponent {

  /**
   * Constructor
   * @param {SecondHeaderService} _SecondHeaderSrv
   */
  constructor(private _SecondHeaderSrv: SecondHeaderService) {
    // set display second line header
    this._SecondHeaderSrv.setDisplaySecondLineHeader$(SECOND_LINE_HEADER_ORGANIZATION_MANAGEMENT);
  }

}
