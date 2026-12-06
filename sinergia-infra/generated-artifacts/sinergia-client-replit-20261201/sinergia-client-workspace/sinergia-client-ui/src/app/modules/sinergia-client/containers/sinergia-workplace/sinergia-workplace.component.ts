import {Component, OnInit} from '@angular/core';

@Component({
  selector: 'sinergia-workplace',
  templateUrl: './sinergia-workplace.component.html',
  styleUrls: ['./sinergia-workplace.component.scss']
})
export class SinergiaWorkplaceComponent implements OnInit {

  workplaceEntity: any;
  /**
   * @constructor
   */
  constructor() {
    this.workplaceEntity = {
      myItems: 'myItems',
      myFavoritesItems: 'myFavoritesItems'
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }
  // Lifecycle hooks - Angular  (fine)
}

