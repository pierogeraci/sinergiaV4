import { TestBed } from '@angular/core/testing';
import {ZoonNotesAttachsHttpService} from './zoon-notes-attachs-http.service';



describe('ZoonNotesAttachmentsHttpService', () => {
  let service: ZoonNotesAttachsHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonNotesAttachsHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
