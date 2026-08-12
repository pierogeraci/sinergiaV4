import {Component, EventEmitter, Input, OnChanges, OnInit, Output, SimpleChanges} from '@angular/core';
import {UntypedFormGroup} from '@angular/forms';

// const
import {NEW_NOTE_FIELDS} from '../../../../config/config';

// services
import {ZoonUtilitiesService} from '../../../../../zoon-common/services/zoon-utilities.service';
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';
import {ZoonFormValidationService} from '../../../../../zoon-common/services/zoon-form-validation.service';

// ext lib
import * as NoteEditor from '@ckeditor/ckeditor5-build-classic';
import {isEqual, keyBy} from 'lodash';

@Component({
  selector: 'zoon-create-new-note',
  templateUrl: './zoon-create-new-note.component.html',
  styleUrls: ['./zoon-create-new-note.component.scss']
})
export class ZoonCreateNewNoteComponent implements OnInit, OnChanges {
  @Output() closeNote: EventEmitter<any> = new EventEmitter();
  @Output() createNote: EventEmitter<any> = new EventEmitter();
  @Output() updateNote: EventEmitter<any> = new EventEmitter();
  @Output() deleteNote: EventEmitter<any> = new EventEmitter();
  @Input() data: any;

  // CKEditor
  noteEditor: any;
  // note editor config
  noteEditorConfig: any;

  width: string;
  height = '600px';

  widthExpansionPanel: '412px';
  heightExpansionPanel = '600px';

  right: string;
  // form for new note
  newNoteForm: UntypedFormGroup;
  // form config
  config: any;
  // current language
  language: string;
  // verify is new note
  isNew: boolean;
  // confirm for delete note
  confirmDelete: boolean;
  // original note title's value
  originalNoteTitle: string;
  // original note description's value
  originalNoteDescription: string;
  /**
   * @constructor
   * @param {ZoonUtilitiesService} zViewSrv
   * @param {ZoonFormValidationService} _zFormValidationSrv
   * @param {ZoonLocaleService} zLocaleSrv
   */
  constructor(private zViewSrv: ZoonUtilitiesService,
              private _zFormValidationSrv: ZoonFormValidationService,
              private zLocaleSrv: ZoonLocaleService) {
    // init variables
    this.config = NEW_NOTE_FIELDS;
    // set language
    this.language = this.zLocaleSrv.getCurrentLanguage();
    // set new mode
    this.isNew = true;
    this.confirmDelete = false;
    this.originalNoteTitle = '';
    this.originalNoteDescription = '';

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
    this.originalNoteTitle = this.newNoteForm.get('title')?.value;
    this.originalNoteDescription = this.newNoteForm.get('description')?.value;
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes.data !== undefined) {
      if (!isEqual(changes.data.previousValue, changes.data.currentValue)) {
        // initialize form
        this.initializeForm();

        // se siamo in modalità modifica valorizzate i campi della form
        if (this.data?.record) {
          for (const field of Object.keys(this.newNoteForm.controls)) {
            this.newNoteForm.get(field).setValue(this.data.record[field]);
          }
          // set update mode
          this.isNew = false;
        }
      }
    }
  }

  /**
   * Method for initialize Form
   */
  initializeForm(): void {
    this.newNoteForm = this.zViewSrv.initializeFormGroup(NEW_NOTE_FIELDS);
  }

  /**
   * Close dialog
   */
  doClose(): void {
    this.closeNote.emit({id: this.data.id});
  }


  /**
   * Save new note dialog
   */
  doCreateNote(): void {
    const value = {};
    const fields = keyBy(NEW_NOTE_FIELDS, 'name');

    this._zFormValidationSrv.checkReqFormFieldValidity(this.newNoteForm, fields);

    // for now it has no validator except required
    //this._zFormValidationSrv.checkFormValidity(this.newNoteForm, fields);

    if (this.newNoteForm.valid) {

      for (const field of Object.keys(this.newNoteForm.controls)) {
        value[field] =  this.newNoteForm.get(field).value;
      }
      this.createNote.emit({id: this.data.id, value});
    }
  }

  /**
   * Update note dialog
   */
  doUpdateNote(): void {
    const value = {jcrUUID: this.data.record.jcrUUID};

    const fields = keyBy(NEW_NOTE_FIELDS, 'name');

    this._zFormValidationSrv.checkReqFormFieldValidity(this.newNoteForm, fields);

    // for now it has no validator except required
    // this._zFormValidationSrv.checkFormValidity(this.newNoteForm, fields);

    if (this.newNoteForm.valid) {
      for (const field of Object.keys(this.newNoteForm.controls)) {
        value[field] =  this.newNoteForm.get(field).value;
      }
      this.updateNote.emit({id: this.data.id, value});
    }
  }

  /**
   * Checks if the field is valid
   * @param {string} field
   * @return boolean
   */
  isValid(field: string): boolean {
    if (!!this.newNoteForm) {
      return this.newNoteForm.get(field).valid || (!this.newNoteForm.get(field).valid && !this.newNoteForm.get(field).invalid);
    }
    return true;
  }

  /**
   * Return title of popup note
   * @return string
   */
  getTitleNote(): string{
    if (this.data?.record) {
      return this.newNoteForm.get('title').value;
    }
    return 'zoon-item-assets.create-note.title-label';
  }

  /**
   * Confirm delete note
   */
  doConfirmDeleteNote(): void {
    this.confirmDelete = true;
  }

  /**
   * Delete note
   */
  doDeleteNote(): void {
    this.deleteNote.emit({id: this.data.id, value: this.data.record.jcrUUID});
  }

  /**
   * Detect if note has changed
   */
  isChanged(): boolean {
    return this.newNoteForm.get('title')?.value !== this.originalNoteTitle || this.newNoteForm.get('description')?.value !== this.originalNoteDescription;
  }
}
