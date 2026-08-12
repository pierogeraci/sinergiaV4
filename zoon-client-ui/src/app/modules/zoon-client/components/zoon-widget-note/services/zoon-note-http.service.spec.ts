import { TestBed } from '@angular/core/testing';

import { ZoonNoteHttpService } from './zoon-note-http.service';

describe('ZoonNoteHttpService', () => {
  let service: ZoonNoteHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonNoteHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
