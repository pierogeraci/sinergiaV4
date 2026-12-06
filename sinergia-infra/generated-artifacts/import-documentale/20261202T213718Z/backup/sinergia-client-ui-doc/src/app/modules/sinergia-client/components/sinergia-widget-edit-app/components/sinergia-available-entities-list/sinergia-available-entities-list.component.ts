import {Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges} from '@angular/core';
import {UntypedFormControl} from '@angular/forms';
import {MatDialogRef} from "@angular/material/dialog";

// models
import {IEntity, ISubscriptionCollection} from '../../../../../../models';

// components
import {SinergiaWidgetEditAppComponent} from '../../sinergia-widget-edit-app.component';

// services
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

// ext lib
import {isEqual, cloneDeep} from 'lodash';
import {debounceTime, startWith} from 'rxjs/operators';

@Component({
  selector: 'sinergia-available-entities-list',
  templateUrl: './sinergia-available-entities-list.component.html',
  styleUrls: ['./sinergia-available-entities-list.component.scss']
})
export class SinergiaAvailableEntitiesListComponent implements OnInit, OnChanges {
  @Input() availableEntities: IEntity[];
  @Output() action: EventEmitter<any> = new EventEmitter<any>();

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // current language
  language: string;
  // available entities list
  availableEntitiesList: IEntity[];
  // list to view (for filter)
  availableEntitiesToView: IEntity[];
  // filtered value
  filteredValue = new UntypedFormControl();

  /**
   * @constructor
   * @param {SinergiaLocaleService} _localSrv
   * @param {MatDialogRef<SinergiaWidgetEditAppComponent>} _matDialogRef
   */
  constructor(private _localSrv: SinergiaLocaleService,
              private _matDialogRef: MatDialogRef<SinergiaWidgetEditAppComponent>) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.availableEntitiesList = [];

    this.language = this._localSrv.getCurrentLanguage();
    this.clearFilterValue();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // sottoscrizione filteredValue
    this.subscriptionCollection.filteredValue =
      this.filteredValue.valueChanges
        .pipe(
          startWith(''),
          // delay emits
          debounceTime(200))
        .subscribe(value => {
          this.filterEntities();
        });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!!changes.availableEntities && !!changes.availableEntities.currentValue && !isEqual(changes.availableEntities.previousValue, changes.availableEntities.currentValue)) {
      this.availableEntitiesList = cloneDeep(this.availableEntities);
      this.availableEntitiesToView = this.availableEntitiesList;
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Close dialog
   */
  closeAppEntitiesList(): void {
    this._matDialogRef.close();
  }
  /**
   * Add selected entities to app entity's list
   */
  addSelectedEntities(): void {
    const selectedEntities = this.availableEntitiesList.filter(entity => entity.owner);
    this.clearFilterValue();
    this.action.emit({action: 'viewList', data: selectedEntities});
  }

  /**
   * Cancel add operation
   */
  cancelAddOperation(): void {
    this.clearFilterValue();
    this.action.emit({action: 'undo'});
  }

  /**
   * Event emitter for change value of input filteredValue to filter voices of entities list
   * @param {MouseEvent} event
   */
  filterEntities(event?: MouseEvent) {
    this.availableEntitiesToView = this.availableEntitiesList.filter(elem => elem.labelMultilingual[this.language].toLowerCase().includes(this.filteredValue.value.toLowerCase()));
  }

  /**
   * Hidden icon for clear input filter value
   * @return boolean
   */
  clearFilterIconHidden(): boolean {
    return !this.filteredValue.value;
  }

  /**
   * Clear filter value
   */
  clearFilterValue(): void {
    this.filteredValue.setValue('');
  }

  /**
   * Get count entities selected
   * @return number
   */
  getCountEntitiesSelected(): number {
    return this.availableEntitiesList.filter(entity => entity.owner).length;
  }
}
