import {Component, Inject, OnInit} from '@angular/core';

// models
import {OverlayPanelRef} from '../../../../../../models/overlay-panel-ref';
import {OVERLAY_PANEL_DATA} from '../../../../../../config/config';
import {ILabels} from "../../models/date-time-picker.interface";

@Component({
  selector: 'sinergia-available-times-list',
  templateUrl: './sinergia-available-times-list.component.html',
  styleUrls: ['./sinergia-available-times-list.component.scss']
})
export class SinergiaAvailableTimesListComponent implements OnInit {
  // date labels
  dateLabels: ILabels;

  /**
   * @constructor
   * @param {OverlayPanelRef} _dialogRef
   * @param {string[]} availableTimesList
   */
  constructor(@Inject(OverlayPanelRef) public _dialogRef: OverlayPanelRef,
              @Inject(OVERLAY_PANEL_DATA) public availableTimesList: string[]) {
  }

  ngOnInit(): void { }

  /**
   * Set form input  time value with selected time
   * @param value
   */
  selectTimeValue(value: string): void {
    this._dialogRef.close(value);
  }
}
