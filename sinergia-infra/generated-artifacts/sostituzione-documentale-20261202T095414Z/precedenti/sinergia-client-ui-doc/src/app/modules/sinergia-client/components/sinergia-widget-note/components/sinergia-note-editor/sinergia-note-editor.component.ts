import {Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges, ViewChild} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';
import {Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// components
import {SinergiaAddToItemComponent} from '../sinergia-add-to-item/sinergia-add-to-item.component';
import {SinergiaWidgetConfirmDialogComponent} from '../../../../../sinergia-common/components/sinergia-confirm-dialog/sinergia-widget-confirm-dialog.component';
import {SinergiaWidgetNotePreviewComponent} from '../sinergia-widget-note-preview/sinergia-widget-note-preview.component';

// services
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaNoteHttpService} from '../../services/sinergia-note-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaCommonHttpService} from '../../../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaService} from '../../../../../../services/sinergia.service';
import {SinergiaFormValidationService} from '../../../../../sinergia-common/services/sinergia-form-validation.service';

// config
import {ITEM_PATH} from '../../../../../../config/config';
import {FAIL_ERROR_SAVE_NOTE, Z_CONFIRM_DIALOG_CONFIG} from '../../../../../sinergia-common/config/config';
import {NOTE_FORM_CONFIG} from '../../config/config';

// models
import {INote, IRelateditem} from '../../../../../../models';

// ext lib
import * as NoteEditor from '@ckeditor/ckeditor5-build-classic';
import {cloneDeep, isEqual, keyBy} from 'lodash';

@Component({
  selector: 'sinergia-note-editor',
  templateUrl: './sinergia-note-editor.component.html',
  styleUrls: ['./sinergia-note-editor.component.scss']
})
export class SinergiaNoteEditorComponent implements OnInit, OnChanges {
    // current selected note jcrUUID
  @Input() selectedNotejcrUUID: string;

  @Input() setValueDelete: (args: any) => void;

  @Output() deleteNota: EventEmitter<any> = new EventEmitter();

  // event for refresh list
  @Output() updateList: EventEmitter<any> = new EventEmitter();
  // event to condition the spinner
  @Output() eventSpinner: EventEmitter<boolean> = new EventEmitter();

  @Input() InputConfirmRemoveNote: boolean;

  @Input('SinergiaWidgetNotePreviewComponent') private parentSelection;

  // CKEditor
  noteEditor: any;
  // note editor config
  noteEditorConfig: any;

  // field form config
  config: any;
  // form
  sinergiaForm: UntypedFormGroup;
  // note
  note: INote;
  // original note
  originalNote: INote;
  // current language
  language: string;
  // var for view delete config button
  confirmDeleteButton: boolean;

  /**
   * constructor
   * @param {Router} _router
   * @param {MatDialog} _matDialog
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv

   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaNoteHttpService} _zNoteHttp
   * @param {SinergiaLocaleService} _zLocaleSrv
   * @param {SinergiaStoreService} _zStoreSrv
   * @param {SinergiaCommonHttpService} _zCommonHttpSrv
   * @param {SinergiaService} _sinergiaSrv
   */
  constructor(private _router: Router,
              private _matDialog: MatDialog,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zNoteHttp: SinergiaNoteHttpService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zStoreSrv: SinergiaStoreService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _sinergiaSrv: SinergiaService) {
    // init var
    this.confirmDeleteButton = false;
    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();

    this.noteEditor = NoteEditor;
    this.noteEditorConfig = {
      removePlugins: ['CKBox', 'CKFinderUploadAdapter', 'CKFinder', 'CloudServices', 'EasyImage', 'Image', 'ImageCaption', 'ImageStyle', 'ImageToolbar', 'ImageUpload', 'MediaEmbed', 'Table', 'TableToolbar'],
      toolbar: {
        items: [
          'heading', '|',
          'bold', 'italic', 'link', '|',
          'bulletedList', 'numberedList', '|',
          'outdent', 'indent', '|',
          'undo', 'redo'
        ],
        link: {
          // Automatically add target="_blank" and rel="noopener noreferrer" to all external links.
          addTargetToExternalLinks: true,
          defaultProtocol: 'https://'
        },
        shouldNotGroupWhenFull: false,
      },
      language: this.language
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // initialize config form fields
    this.config = keyBy(NOTE_FORM_CONFIG, 'name');

    // init form
    this.sinergiaForm = this._zUtilitiesSrv.initializeFormGroup(NOTE_FORM_CONFIG);

    this.initNote();

  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes?.selectedNotejcrUUID?.currentValue !== undefined) {
      if (!isEqual(changes.selectedNotejcrUUID.previousValue, changes.selectedNotejcrUUID.currentValue)) {
        if (!!this.selectedNotejcrUUID) {
          this.getNote();
        }
        else {
          this.eventSpinner.emit(false);
          this.initNote();
        }
      }
    }
  }
  // Lifecycle hooks - Angular  (end)


  /**
   * Set value form
   */
  setValueForm(): void {
    this.sinergiaForm.get('title').setValue(this.note.title);
    this.sinergiaForm.get('description').setValue(this.note.description);
    this.confirmDeleteButton = false;
  }

  /**
   * Get data of note
   */
  getNote(): void {
    this._zNoteHttp.getNote(this.selectedNotejcrUUID)
      .subscribe(response => {
        this.note = response;
        this.originalNote = cloneDeep(this.note);
        // set value form
        this.setValueForm();
        // emit event for stop spinner
        this.eventSpinner.emit(false);
      });
  }

  /**
   * Remove chip for item related
   * @param {IRelateditem} item
   */
  remove(item: IRelateditem): void {
    this.note.items = this.note.items.filter(elem => elem.jcrUUID !== item.jcrUUID);
  }

  /**
   * Open the component add Item
   */
  openDialogAddItem(): void {
    const config = {data: this.note};
    const addItemNote = this._matDialog.open(SinergiaAddToItemComponent, config);
    addItemNote.afterClosed().subscribe(result => {
      if (!!result?.items) {
        this.note.items = result.items;
      }
    });
  }

  /**
   * Goto details of the selected item
   * @param {IRelateditem} item
   */
  viewItem(item: IRelateditem): void {
    // check for note is modify
    if (!!this.noteIsModified()) {
      const config = Z_CONFIRM_DIALOG_CONFIG;
      config.data = {
        title: 'sinergia-note-editor.confim.title',
        message: 'sinergia-note-editor.confim.subtitle',
        labelButtonConfim: null,
        styleButtonConfim: 'zs-bg-darkblue'
      };
      const confirmDialogRef = this._matDialog.open(SinergiaWidgetConfirmDialogComponent, config);
      confirmDialogRef.afterClosed()
        .subscribe(result => {
          if (!!result) {
            // save note
            this.saveNote(item);
          }
      });
    } else {
      this.navigateToItem(item);
    }
  }

  /**
   * Goto details of the selected item
   * @param {IRelateditem} item
   */
  navigateToItem(item: IRelateditem): void {
    this._zStoreSrv.bufferCurrentState();

    // set in the store id item & id entity to view
    this._zStoreSrv.setItemState('id', item.jcrUUID);
    // save entityName of Item in store
    this._zStoreSrv.setItemState('entityName', item.entityJcrName);

    // navigate to item details
    this._sinergiaSrv.executeNavigate(ITEM_PATH);
  }

  /**
   * Check note is modified
   * @return boolean
   */
  noteIsModified(): boolean {
    return this.sinergiaForm.get('title').value !== this.originalNote.title ||
      this.sinergiaForm.get('description').value !== this.originalNote.description ||
      !isEqual(this.originalNote.items, this.note.items);
  }

  /**
   * Save Note
   * @return boolean
   */
  saveNote(item: IRelateditem = null): void {
    const fields = keyBy(NOTE_FORM_CONFIG, 'name');

    this._zFormValidationSrv.checkReqFormFieldValidity(this.sinergiaForm, fields);

    // for now it has no validator except required
    // this._zFormValidationSrv.checkFormValidity(this.sinergiaForm, fields);

    if (this.sinergiaForm.valid) {

      this.note.title = this.sinergiaForm.get('title').value;
      this.note.description = this.sinergiaForm.get('description').value;

      if (!this.selectedNotejcrUUID) { // new note
        this._zNoteHttp.newNote(this.note)
          .subscribe(response => {
              this.selectedNotejcrUUID = response.jcrUUID;
              this.updateList.emit(response.jcrUUID);
              if (!!item) {
                this.navigateToItem(item);
              }
            });
      } else if (!!this.selectedNotejcrUUID) { // update note
        this._zNoteHttp.updateNote(this.note)
          .subscribe(response => {
              this.getNote();
              this.updateList.emit(this.note.jcrUUID);
              if (!!item) {
                this.navigateToItem(item);
              }
            });
      }
    } else {
      const errorMessage = FAIL_ERROR_SAVE_NOTE;
      this._zUtilitiesSrv.viewSnackBar('error', errorMessage);
    }
  }

  /**
   * Undo modify to note and view first element of list
   */
  undoModify(): void {
    this.note = cloneDeep(this.originalNote);
    // set value form
    this.setValueForm();
    this.updateList.emit(null);
  }

  /**
   * Confirm delete note
   */
  confirmRemoveNote(): void {
    this.confirmDeleteButton = true;
  }

  /**
   * Delete note confirm
   */
  removeNote(): void {
    this.deleteNota.emit({note: this.note, selectFirstNote: true});
  }

  /**
   * Add to favorite
   */
  setFavorite(): void {
    if (!!this.note.jcrUUID) {
      if (this.note.favorite === '0') {
        this._zCommonHttpSrv.postAddFavorites(this.note.jcrUUID, 'sinergiaNoteInstances')
          .subscribe(response => {
            this.note.favorite = '1';
          });
      } else {
        this._zCommonHttpSrv.deleteRemoveFavorites(this.note.jcrUUID, 'sinergiaNoteInstances')
          .subscribe(response => {
            this.note.favorite = '0';
          });
      }
    }
  }

  /**
   * Initialize note
   */
  initNote(): void {
    this.note = {
      jcrUUID: null,
      title: '',
      description: '',
      lastModified: null,
      lastModifiedBy: null,
      items: [],
      favorite: '0',
      pinned: '0'
    };
    this.originalNote = cloneDeep(this.note);
    this.setValueForm();
  }

  /**
   * Checks if the field is valid
   * @param {string} field
   * @return boolean
   */
  isValid(field: string): boolean {
    if (!!this.sinergiaForm) {
      return this.sinergiaForm.get(field).valid || (!this.sinergiaForm.get(field).valid && !this.sinergiaForm.get(field).invalid);
    }
    return true;
  }
}
