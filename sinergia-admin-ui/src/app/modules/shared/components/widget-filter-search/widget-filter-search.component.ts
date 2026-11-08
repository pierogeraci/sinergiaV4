import {Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {TranslateModule} from '@ngx-translate/core';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';
import {BOOLEAN_FILTER_COMBOBOX, NEW_CUSTOM_FILTER_FIELDS} from '../../models/settings';

// services
import {I18nService} from '../../services/i18n.service';

// interface
import {OPERATOR_lIST, SearchFilter} from '../../models/general-interface';

// ext lib
import cloneDeep from 'lodash/cloneDeep';

@Component({
  selector: 'app-widget-filter-search',
  standalone: true,
  templateUrl: './widget-filter-search.component.html',
  imports: [
    TranslateModule,
    DEFAULT_IMPORTS
  ],
  styleUrl: './widget-filter-search.component.scss'
})
export class WidgetFilterSearchComponent implements OnInit , OnChanges {
  @Input() filtersSettings: any; // column to view
  @Input() filtersApplied: any;
  @Output() closeFilterSidenav: EventEmitter<any> = new EventEmitter();
  @Output() setNewFilter: EventEmitter<any> = new EventEmitter();
  // Form filter
  newCustomFilterForm: FormGroup;
  // fields of new custom filter form
  newCustomFilterFields: any; // todo rename
  // show/hide form new filter
  hideNewFilterForm: boolean;
  // value for boolean filter
  comboboxOptionsBooleanValue = BOOLEAN_FILTER_COMBOBOX;
  // list of the custom filters
  customFiltersList: any[];
  // filter id for edit mode
  editModeFilterId: any;
  // current language
  language: string;
  // view icon or button for delete filter
  cancelButtonFilter: any[];
  // operator List
  operatorList: any[]

  /**
   * Filter component - visualizza i filtri
   * @constructor
   * @param _I18nSrv
   * @param fb
   */
  constructor(private _I18nSrv: I18nService,
              private fb: FormBuilder
              //private _zSnackBarSrv: SinergiaSnackBarService
              ) {
    this.newCustomFilterFields = cloneDeep(NEW_CUSTOM_FILTER_FIELDS);
    this.operatorList = OPERATOR_lIST;
    this.customFiltersList = [];
    this.editModeFilterId = null;
    this.cancelButtonFilter = [];
    this.hideNewFilterForm = true;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }

  ngOnChanges(changes: SimpleChanges) {
    if (!!changes?.filtersSettings?.currentValue) {
      this.processSettings();
    }

    if (!!changes?.filtersApplied?.currentValue) {
     this.customFiltersList = this.filtersApplied;
    }
  }
  // Lifecycle hooks - Angular  (fine)

  /**
   * Event for close sidenav filters
   */
  closeSideNav(): void {
    this.closeFilterSidenav.emit(true);
  }

  /**
   * Process settings- build form
   */
  processSettings(): void {
    const group: Record<string, FormControl> = {};

    this.newCustomFilterFields.forEach(field => {
      const validator = field.validator === 'required' ? Validators.required : null;
      group[field.name] = new FormControl('', validator);
    });

    this.newCustomFilterForm = this.fb.group(group);
  }

  /**
   * Update custom filter condition
   * @param {SearchFilter} filter
   * @param {number} index
   */
  updateFilter(filter: SearchFilter, index: number): void {
    // set editModeFilterId with filter selected
    this.editModeFilterId = index;

    // set flag for view form & initialize form
    this.hideNewFilterForm = false;

    this.newCustomFilterForm.get('propertyName').setValue(this.filtersSettings.filter(elem => elem.name == filter.fieldName)[0]);
    this.newCustomFilterForm.get('operators').setValue(filter.operationType);
    this.newCustomFilterForm.get('value').setValue(filter.value);
  }

  /**
   * For confirm delete custom filter
   * @param {number} id
   */
  confirmRemoveCustomFilter(id: number) {
    this.cancelButtonFilter[id] = true;
  }

  /**
   * Remove custom filters from the list
   * @param {string} searchedValue
   */
  removeCustomFilter(id: number) {
    let filters = this.filtersApplied;

    filters.splice(id, 1);

    this.cancelButtonFilter[id] = false;
    // reset editModeFilterId
    this.editModeFilterId = null;

    this.setNewFilter.emit(filters);
  }

  /**
   * Close custom filters from the list
   */
  closeNewCustomFilter() {
    this.processSettings();
    this.hideNewFilterForm = true;
  }

  /**
   * Add new custom filter
   */
  saveNewCustomFilter(): void {

    if(this.newCustomFilterForm.invalid) {
      return;
    }

    let filters = this.filtersApplied;
    const newFilter ={
        fieldName: this.newCustomFilterForm.value.propertyName.name,
        operationType: this.newCustomFilterForm.value.operators,
        logicalCondition: 'AND',
        value: this.newCustomFilterForm.value.value
      }

      // todo add controllo this.editModeFilterId e non concat ma sovrascrivere id

    filters = filters.concat(newFilter);

    this.setNewFilter.emit(filters);

    this.closeNewCustomFilter();
  }

  /**
   * Open form 'create new filter'
   */
  openNewCustomFilter(): void {
    this.hideNewFilterForm = false;
  }

  /**
   * Remove search filter
   */
  removeAllCustomFilters() {
      this.setNewFilter.emit([]);
  }

}
