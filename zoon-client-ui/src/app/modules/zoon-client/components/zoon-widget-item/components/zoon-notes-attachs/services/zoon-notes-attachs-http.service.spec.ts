import { TestBed } from '@angular/core/testing';
import {HttpClientTestingModule, HttpTestingController} from '@angular/common/http/testing';
import {SinergiaNotesAttachsHttpService} from './zoon-notes-attachs-http.service';
import {ZoonWidgetItemPathService} from '../../../services/zoon-widget-item-path.service';
import {ZoonLocaleService} from '../../../../../../../services/zoon-locale.service';
import {ZoonUtilitiesService} from '../../../../../../zoon-common/services/zoon-utilities.service';



describe('SinergiaNotesAttachmentsHttpService', () => {
  let service: SinergiaNotesAttachsHttpService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        {provide: ZoonWidgetItemPathService, useValue: {getItemNotesAttachs: () => '/notesAttachs/all/'}},
        {provide: ZoonLocaleService, useValue: {getCurrentLanguage: () => 'it'}},
        {provide: ZoonUtilitiesService, useValue: {viewSnackBar: () => undefined}}
      ]
    });
    service = TestBed.inject(SinergiaNotesAttachsHttpService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('sends the headers required by the notes and attachments endpoint', () => {
    service.getNotesAttachs({
      itemId: 'legacy-item',
      collectionName: 'DocumentoInstances',
      note: 'true',
      attachment: 'true'
    }).subscribe();

    const request = httpMock.expectOne('/notesAttachs/all/');
    expect(request.request.headers.get('itemId')).toBe('legacy-item');
    expect(request.request.headers.get('collectionName')).toBe('DocumentoInstances');
    expect(request.request.headers.get('note')).toBe('true');
    expect(request.request.headers.get('attachment')).toBe('true');
    request.flush({data: []});
  });
});
