import {Component, OnInit} from '@angular/core';

@Component({
  selector: 'zoon-workplace',
  templateUrl: './zoon-workplace.component.html',
  styleUrls: ['./zoon-workplace.component.scss']
})
export class ZoonWorkplaceComponent implements OnInit {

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

