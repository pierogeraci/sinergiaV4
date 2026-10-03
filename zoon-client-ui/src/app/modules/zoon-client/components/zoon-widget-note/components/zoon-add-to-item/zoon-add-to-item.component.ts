import {Component, Inject, OnInit} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {MAT_DIALOG_DATA, MatDialogRef} from '@angular/material/dialog';
import {MatOptionSelectionChange} from '@angular/material/core';

// models
import {NOTE_SELECT_ITEM_FORM_CONFIG} from '../../config/config';
import {IRelateditem, ISuggestedList} from '../../../../../../models';

// services
import {ZoonUtilitiesService} from '../../../../../zoon-common/services/zoon-utilities.service';
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';
import {SinergiaNoteHttpService} from '../../services/zoon-note-http.service';

// config
import {ZOON_NOTES_ITEMS_REFERENCE_LIMIT_FILTER} from '../../../../../../config/config';

// ext lib
import {cloneDeep, keyBy} from 'lodash';
import {debounceTime, distinctUntilChanged, startWith, switchMap} from 'rxjs/operators';
import {of} from 'rxjs';

@Component({
  selector: 'zoon-add-to-item',
  templateUrl: './zoon-add-to-item.component.html',
  styleUrls: ['./zoon-add-to-item.component.scss']
})
export class ZoonAddToItemComponent implements OnInit {
  // field form config
  config: any;
  // form
  zoonForm: UntypedFormGroup;
  // list Item already selected
  listItems: IRelateditem[];
  // current language
  language: string;
  // suggested lists
  suggestedList: any; // ISuggestedList;

  /**
   * constructor
   * @param {ZoonUtilitiesService} _zUtilitiesSrv
   * @param {MAT_DIALOG_DATA} data
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {MatDialogRef} _matDialogRef
   * @param {SinergiaNoteHttpService} _zNoteHttp
   */
  constructor(private _zUtilitiesSrv: ZoonUtilitiesService,
              @Inject(MAT_DIALOG_DATA) public data: any,
              private _zLocaleSrv: ZoonLocaleService,
              private _matDialogRef: MatDialogRef<ZoonAddToItemComponent>,
              private _zNoteHttp: SinergiaNoteHttpService) {
    // init var
    this.listItems = cloneDeep(this.data.items);

    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
    // initialize config form fields
    this.config = keyBy(NOTE_SELECT_ITEM_FORM_CONFIG, 'name');

    // init form
    this.zoonForm = this._zUtilitiesSrv.initializeFormGroup(NOTE_SELECT_ITEM_FORM_CONFIG);

    this.createSubscriptionAutocomplete();
  }

  /**
   * Create subscription for autocomplete input
   */
  createSubscriptionAutocomplete(): void {
    this.suggestedList = {} as ISuggestedList;
    // @ts-ignore
    this.suggestedList.list$ =
      this.zoonForm.get('item').valueChanges
        .pipe(
          startWith(''),
          // delay emits
          debounceTime(500),
          // pass distinct value
          distinctUntilChanged(),
          // uso switch map cosi cancello evento subscribed precedente, prima di creare nuovo
          switchMap(search => {
            if (!!search && typeof search !== 'object') {
              // view spinner
              this.suggestedList.spinner = true;

              const sl$ = this._zNoteHttp.getSuggestedListItem(search, ZOON_NOTES_ITEMS_REFERENCE_LIMIT_FILTER);

              const unsc = sl$
                .subscribe(response => {
                  this.suggestedList.spinner = false;
                  unsc.unsubscribe();
                  return response.items;

                });
              return sl$;
            }
            else {
              // this.suggestedListOptions[field.key] = [];
              // se i dati non ci sono ritorno null
              return of(null);
            }
          })
        );
  }

  /**
   * Event select option
   * @param {MatOptionSelectionChange} $event
   * @param {IRelateditem} option
   */
  selectOptionAutocomplete($event: MatOptionSelectionChange, option: IRelateditem): void {
    this.zoonForm.get('item').setValue(null);
    if (!this.listItems.find(elem => elem.jcrUUID === option.jcrUUID)) {
      this.listItems.push(option);
    }
  }

  /**
   * Close Dialog
   */
  closeDialogAddItem(): void {
    this._matDialogRef.close();
  }

  /**
   * Add item to itemList
   */
  addItem(): void{
    this._matDialogRef.close({items: this.listItems});
  }

  /**
   * Remove item to itemList
   * @param {IRelateditem} item
   */
  removeItem(item: IRelateditem): void{
    this.listItems = this.listItems.filter(elem => elem.jcrUUID !== item.jcrUUID);
  }
}
