import {Component, EventEmitter, Input, OnInit, Output} from '@angular/core';
import {CdkDragDrop, moveItemInArray} from '@angular/cdk/drag-drop';

// models
import {IEntity} from '../../../../../../models';


@Component({
  selector: 'sinergia-app-entities',
  templateUrl: './sinergia-app-entities.component.html',
  styleUrls: ['./sinergia-app-entities.component.scss']
})
export class SinergiaAppEntitiesComponent implements OnInit {
  @Input() appEntities: IEntity[];
  @Input() asDefault: boolean;
  @Output() action: EventEmitter<any> = new EventEmitter<any>();
  @Input() hasListModified: boolean;
  checkboxStatus: boolean;

  /**
   * @constructor
   */
  constructor() {}

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // set origial checkbox status
    this.checkboxStatus = this.asDefault;
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Close Dialog
   */
  closeAppEntitiesList(): void {
    this.action.emit({action: 'close'});
  }

  /**
   * Open dialog with available entities list
   */
  openEditingAppEntitiesList(): void {
    this.action.emit({action: 'viewAvailableList'});
  }

  /**
   * Save changes
   */
  saveChanges(): void {
    const payload = {
      flagDefault: this.asDefault,
      entityList: this.appEntities.filter(elem => !!elem.owner).map(elem => elem.key)
    };
    this.action.emit({action: 'update', data: payload});
  }

  /**
   * Cancel changes and close dialog without saving
   */
  cancelChanges(): void {
    this.action.emit({action: 'close'});
  }

  /**
   * Delete owner entity
   * @param {IEntity} entity
   */
  deleteOwnerEntity(entity: IEntity): void {
    this.action.emit({action: 'delete', data: entity, list: this.appEntities});
  }

  /**
   * Get fixed entities of App
   * @return {IEntity[]}
   */
  getPermanentEntities(): IEntity[] {
    return this.appEntities.length !== 0 ? this.appEntities.filter(elem => !elem.owner): [];
  }

  /**
   * Get owner entities
   * @return {IEntity[]}
   */
  getOwnerEntities(): IEntity[] {
    return this.appEntities.length !== 0 ? this.appEntities.filter(elem => !!elem.owner): [];
  }

  /**
   * Order entity owners
   * @param {CdkDragDrop<string[]>} event
   */
  dropEntity(event: CdkDragDrop<string[]>): void {
    let list = this.getOwnerEntities();
    moveItemInArray(list, event.previousIndex, event.currentIndex);

    this.appEntities = this.getPermanentEntities().filter(elem => !elem.owner).concat(list);
    this.hasListModified = true;
  }

  /**
   * Detect if checkbox original status has changed
   */
  detectCheckboxChanges() {
    this.hasListModified = this.checkboxStatus !== this.asDefault;
  }

}
