import {
  AfterViewInit,
  Component,
  ElementRef, EventEmitter, Injectable,
  Input,
  OnInit, Output,
  ViewChild
} from '@angular/core';

// services
import {ZoonLocaleService} from '../../../../../../services/zoon-locale.service';
import {SinergiaNoteHttpService} from '../../services/zoon-note-http.service';

// models
import {INote} from '../../../../../../models';

@Component({
  selector: 'zoon-widget-note-preview',
  templateUrl: './zoon-widget-note-preview.component.html',
  styleUrls: ['./zoon-widget-note-preview.component.scss']
})

export class ZoonWidgetNotePreviewComponent implements OnInit, AfterViewInit {

  @Input() note: INote;
  @ViewChild('description', {static: false}) description: ElementRef;

  // event for refresh list
  @Output() deleteNota: EventEmitter<any> = new EventEmitter();

  // event to condition the spinner
  @Output() eventSpinner: EventEmitter<boolean> = new EventEmitter();

  // current language
  language: string;

  // var for view delete config button
  confirmDeleteButton: boolean;

  /**
   * @constructor
   * @param {ZoonLocaleService} _zLocaleSrv
   * @param {SinergiaNoteHttpService} _zNoteHttp
   */
  constructor(private _zLocaleSrv: ZoonLocaleService,
              private _zNoteHttp: SinergiaNoteHttpService) {
    // get current language
    this.language = this._zLocaleSrv.getCurrentLanguage();
    this.confirmDeleteButton = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void { }


  ngAfterViewInit(): void {
    if (!!this.note.description) {
      // view description
      const rows = this.note.description.split('\n');
      let numRows = 1;
      if (rows.length >= 2) {
        numRows = 2;
      }

      let note = '';
      for (let i = 0; i < numRows; i++) {
        note += '<pre class="d-flex zoon__text-truncate--notepreview mb-0 overflow-x-hidden zs-font-size--14">'  + rows[i] + '</pre>';
      }
      this.description.nativeElement.innerHTML = note;
    }
  }
  // Lifecycle hooks - Angular  (end)



  /**
   * Confirm delete note Icon to activate the delete button
   */
  confirmRemoveNote(event): void {
    event.stopPropagation();
    this.confirmDeleteButton = true;
  }

  /**
   * Delete note confirm
   */
  removeNote(event: MouseEvent): void {
    event.stopPropagation();

    if (this.confirmRemoveNote) {
      this.deleteNota.emit({note: this.note, selectFirstNote: false});
    }
  }

}

