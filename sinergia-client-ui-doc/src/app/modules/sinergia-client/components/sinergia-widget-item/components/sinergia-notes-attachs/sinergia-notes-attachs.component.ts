import {Component, ElementRef, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges, ViewChild} from '@angular/core';
import {MatSidenav} from '@angular/material/sidenav';

// models
import {IItemsNotesAttachs, ISubscriptionCollection} from '../../../../../../models';

// services
import {SinergiaNotesAttachsHttpService} from './services/sinergia-notes-attachs-http.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaNotesAttachsService} from './services/sinergia-notes-attachs.service';
import {SinergiaFormValidationService} from '../../../../../sinergia-common/services/sinergia-form-validation.service';

// ext lib
import {isEqual} from 'lodash';

// const
import {ERROR_MESSAGE_SIZE_NOTES_ACCEPTED, MAX_SIZE_NOTE, NAME_PERMISSION_ATTACHMENT_SYSTEM, NAME_PERMISSION_NOTES_SYSTEM} from '../../../../config/config';

@Component({
  selector: 'sinergia-notes-attachs',
  templateUrl: './sinergia-notes-attachs.component.html',
  styleUrls: ['./sinergia-notes-attachs.component.scss']
})
export class SinergiaNotesAttachsComponent implements OnInit, OnDestroy, OnChanges {
  @ViewChild('fileInput', {static: false}) fileInput: ElementRef;
  @ViewChild('anchorElement', {static: false}) anchor: ElementRef;
  @ViewChild('sidenavNote') sidenav: MatSidenav;
  @Input() item: any;
  @Output() closeNoteSidenav: EventEmitter<any> = new EventEmitter();
  /** Note e allegati caricati: la pagina del record mostra il contatore e gli allegati nel tab dei documenti. */
  @Output() listChange: EventEmitter<any[]> = new EventEmitter();

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // notes & attachs list
  notesAttachsList: IItemsNotesAttachs[];
  // files attached
  files: any;

  // spinner flag
  isLoading: boolean;

  // permission on structuredNotes addable, visible, removable
  permissionStructuredNotes: any;
  // permission on structuredFiles addable, visible, removable
  permissionStructuredFiles: any;
  // counter for id new note
  counterIdDialog: number;

  notesPopup: any[];

  // view icon or button for delete filter
  cancelButtonNoteAttach: any[];

  /**
   * @constructor
   * @param {SinergiaNotesAttachsHttpService} zNotesAttachsHttpSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   * @param {SinergiaFormValidationService} _zFormValidationSrv
   * @param {SinergiaNotesAttachsService} _zNotesAttachsSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   */
  constructor(private zNotesAttachsHttpSrv: SinergiaNotesAttachsHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _zFormValidationSrv: SinergiaFormValidationService,
              private _zNotesAttachsSrv: SinergiaNotesAttachsService,
              private zLocaleSrv: SinergiaLocaleService) {
    // init variables
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.notesAttachsList = [];
    this.counterIdDialog = 0;
    this.notesPopup = [];
    this.cancelButtonNoteAttach = [];
    // default permission on StructuredNotes
    this.permissionStructuredNotes = {
      addable: false,
      removable: false,
      visible: false
    };
    // default permission on permissionStructuredFiles
    this.permissionStructuredFiles = {
      addable: false,
      removable: false,
      visible: false
    };
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!!changes.item) {
      if (!isEqual(changes.item.previousValue, changes.item.currentValue)) {

        // set permission on StructuredFiles
        this.permissionStructuredNotes = this._zFormValidationSrv.setPropertyPermissions(NAME_PERMISSION_NOTES_SYSTEM, this.item.permissions);
        // set permission on StructuredFiles
        this.permissionStructuredFiles = this._zFormValidationSrv.setPropertyPermissions(NAME_PERMISSION_ATTACHMENT_SYSTEM, this.item.permissions);

        // set condition start spinner
        this.isLoading = true;
        this.getNotesAttachs();
      }
    }
  }
  // Lifecycle hooks - Angular  (fine)


  /**
   * Get notes & attachs list
   */
  getNotesAttachs(): void {
    // A form change can start a read before an upload/create/delete completes.
    // Never allow that older response to overwrite the refreshed list.
    this.subscriptionCollection.getNotesAttachs?.unsubscribe();
    // not permission visible for permissionStructuredFiles and permissionStructuredNotes
    if ((!this.permissionStructuredFiles.visible && !this.permissionStructuredNotes.visible) || !this.item.data.jcrUUID) {
      this.notesAttachsList = [];
      this.listChange.emit([]);
      // set condition stop spinner
      this.isLoading = false;
      return;
    }

    const payload = {
      itemId: this.item.data.jcrUUID,
      collectionName: this.getItemCollectionName(),
      attachment: this.permissionStructuredFiles.visible.toString(),
      note: this.permissionStructuredNotes.visible.toString()
    };
    this.isLoading = true;
    this.subscriptionCollection.getNotesAttachs =
      this.zNotesAttachsHttpSrv.getNotesAttachs(payload)
        .subscribe(response => {
            response = response.map(elem => {
              // The technical notes/attachments endpoint returns the generic
              // item names (`entityName` and `itemId`), while this widget
              // historically consumes the item aliases used by the main
              // item response.
              elem.entityJcrName = elem.entityJcrName || elem.entityName;
              elem.jcrUUID = elem.jcrUUID || elem.itemId;
               elem.icon = elem.entityJcrName === 'sinergiaNote' ? 'format_align_left' : this._zNotesAttachsSrv.getIconFromExtension(elem.fileExtension);
              return elem;
            });
            this.notesAttachsList = response;
            this.listChange.emit(response);
            // set condition stop spinner
            this.isLoading = false;

            // reset button delete
            this.cancelButtonNoteAttach = [];
          },
          error => {
            // set condition stop spinner
            this.isLoading = false;
          });
  }

  /**
   * Upload file
   * @param event
   */
  doUploadFile(event): void {
    const selectedFiles = event?.target?.files || event?.files;
    const selectedFile = selectedFiles?.[0];
    if (!selectedFile) {
      return;
    }
    this.files = selectedFile;

    if (selectedFile.size > MAX_SIZE_NOTE) {
      this._zUtilitiesSrv.viewSnackBar('error', ERROR_MESSAGE_SIZE_NOTES_ACCEPTED);
      this.files = null;
      return;
    }
    if (!this.item?.data?.jcrUUID) {
      // error
      this.files = null;
      return;
    }
    // set condition start spinner
    this.isLoading = true;
    const payload = {
      itemId: this.item.data.jcrUUID,
      collectionName: this.getItemCollectionName()
    };
    this.subscriptionCollection.uploadItemsAttachs =
      this.zNotesAttachsHttpSrv.uploadItemsAttachs(payload, this.files)
        .subscribe(response => {
          this.files = null;
          if (this.fileInput?.nativeElement) {
            this.fileInput.nativeElement.value = null;
          }
          // set condition start spinner
          this.isLoading = true;
          this.getNotesAttachs();
        }, error => {
          this.files = null;
          if (this.fileInput?.nativeElement) {
            this.fileInput.nativeElement.value = null;
          }
          // set condition stop spinner
          this.isLoading = false;

        });
  }

  /**
   * Metodo che verifica se il documento e l'eventuale form è valida
   * @return boolean
   */
  doIsDisabledCondition(): boolean {
    return !!this.files;
  }

  /**
   * Insert new note
   * @param {any} newNote
   * @return any - payload
   */
  createPayloadNote(newNote: any): any {
    const payload = {
      itemId: this.item.data.jcrUUID,
      collectionName: this.getItemCollectionName()
    };
    if (!!newNote) {
      for (const property of Object.keys(newNote)) {
        payload[property] = newNote[property];
      }
    }
    return payload;
  }

  /**
   * Insert new note
   * @param {string} jcrUUID
   * @param {any} note
   */
  deleteItemsNotes(jcrUUID: string, note?: any): void {
    const payload = {
      itemId: this.item.data.jcrUUID,
      noteId: jcrUUID,
      collectionName: this.getItemCollectionName()
    };
    this.subscriptionCollection.getDeleteItemsNotes =
      this.zNotesAttachsHttpSrv.getDeleteItemsNotes(payload)
        .subscribe(response => {
          // set condition start spinner
          this.isLoading = true;
          // per la modalità modifica chiudere il popup dopo esecuzione azione di cancellazione della nota
          if (!!note) {
             this.closeNote(note);
          }
          // gat all notes and attach
          this.getNotesAttachs();
        });
  }

  /**
   * Insert new note
   * @param {IItemsNotesAttachs} attachment
   */
  deleteItemsAttachs(attachment: IItemsNotesAttachs): void {
    const payload = {
      itemId: this.item.data.jcrUUID,
      noteId: attachment.jcrUUID,
      collectionName: this.getItemCollectionName()
    };
    this.subscriptionCollection.getDeleteItemsAttachs =
      this.zNotesAttachsHttpSrv.getDeleteItemsAttachs(payload)
        .subscribe({next: response => {
          // set condition start spinner
          this.isLoading = true;
          this.getNotesAttachs();
        }, error: () => {
          this.isLoading = false;
        }});
  }

  /**
   * For confirm delete Notes & Attachs
   * @param {number} JcrUUID
   * @param {any} event
   */
  doConfirmRemoveNotesAttachs(JcrUUID: string, event: any): void {
    // stop propagation
    event.stopPropagation();
    this.cancelButtonNoteAttach[JcrUUID] = true;
  }

  /**
   * Cancel the inline delete confirmation.
   * @param {string} JcrUUID
   * @param {any} event
   */
  doCancelRemoveNotesAttachs(JcrUUID: string, event: any): void {
    event.stopPropagation();
    this.cancelButtonNoteAttach[JcrUUID] = false;
  }

  /**
   * Remove element
   * @param {IItemsNotesAttachs} option
   * @param {any} event
   */
  doRemoveNotesAttachs(option: IItemsNotesAttachs, event: any): void {
    // stop propagation
    event.stopPropagation();
    if (option.entityJcrName === 'sinergiaNote') {
      let found;
      if (this.notesPopup?.length !== 0 ) {
        found = this.notesPopup
           .find(element => element.record?.jcrUUID === option.jcrUUID);
      }
      this.deleteItemsNotes(option.jcrUUID, !!found ? {id: found.id, value: found.record.jcrUUID} : null);
    } else {
      this.deleteItemsAttachs(option);
    }
  }

  /**
   * Download Attachment
   * @param {IItemsNotesAttachs} attachment
   */
  doDownloadAttach(attachment: IItemsNotesAttachs): void {

    this.zNotesAttachsHttpSrv.getDownloadItemsAttach(attachment.jcrUUID).subscribe(
      data => {
        const blob = new Blob([data], {type: 'application/octet-stream'});
        const url = window.URL.createObjectURL(blob);
        this.anchor.nativeElement.href = url;
        this.anchor.nativeElement.target = '_blank';
        this.anchor.nativeElement.download = attachment.originalFilename;
        this.anchor.nativeElement.click();
      },
      err => {
        console.error('Error loading file', err);
        if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
          this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
        }
      });
  }

  /**
   * Open dialog for new note
   * @param {any} event
   * @param {IItemsNotesAttachs} record
   */
  doOpenInsertNewNote(event: any, record?: IItemsNotesAttachs): void {
    event.stopPropagation();
    // nuova nota
    if (!record) {
      this.notesPopup.unshift({
        id: 'note_' + this.counterIdDialog.toString(),
        record: null,
        expandedStatus: true
      });
      this.counterIdDialog++;
    }
    // se voglio modificare una nota esistenza verifico se esiste già il popup er la nota selezionata, in caso non aggiungo
    else if (record.entityJcrName === 'sinergiaNote') {

      for (const popupNote of this.notesPopup) {
        if (popupNote?.record?.jcrUUID === record.jcrUUID) {
          popupNote.expandedStatus =  true;
          return;
        }
      }
        // eseguito per non corrispondenza di jcruuid
      this.notesPopup.unshift({
        id: 'note_' + this.counterIdDialog.toString(),
        record,
        expandedStatus: true
      });
      this.counterIdDialog++;
    }
  }

  /**
   * Closes new note pop-up
   * @param {any} note
   */
  closeNote(note: any): void {
    for (const [ind, value] of this.notesPopup.entries()) {
      if (value.id === note.id) {
        this.notesPopup.splice(ind, 1);
        break;
      }
    }
  }

  /**
   * Event for save new note
   * @param {any} note
   */
  createNote(note: any): void {
    if (!!note.value) {
      const payload = this.createPayloadNote(note.value);

      this.subscriptionCollection.getNewItemsNotes =
        this.zNotesAttachsHttpSrv.getInsertNewItemsNotes(payload)
          .subscribe(response => {
            // set condition start spinner
            this.isLoading = true;
            this.getNotesAttachs();

            this.closeNote({id: note.id});
          });
    }
  }

  /**
   * Event for save updated note
   * @param {any} note
   */
  updateNote(note: any): void {
    if (!!note.value) {
      const payload = this.createPayloadNote(note.value);

      this.subscriptionCollection.getUpdateItemsNotes =
        this.zNotesAttachsHttpSrv.getUpdateItemsNotes(payload)
          .subscribe(response => {
            // set condition start spinner
            this.isLoading = true;
            this.getNotesAttachs();

            this.closeNote({id: note.id});
          });
    }
  }

  /**
   * Event for delete note from popup
   * @param {any} event
   */
  deleteNotes(event: any): void {
    this.deleteItemsNotes(event.value, event);
  }

  /**
   * Event for close sidenav note
   */
  doCloseSideNav(): void {
    this.closeNoteSidenav.emit(true);
  }

  private getItemCollectionName(): string {
    const entityName = this.item.data.entityJcrName;
    return entityName.endsWith('Instances') ? entityName : `${entityName}Instances`;
  }

}
