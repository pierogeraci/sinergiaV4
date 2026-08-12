import { TestBed } from '@angular/core/testing';

import { ZoonNotesAttachsService } from './zoon-notes-attachs.service';

describe('ZoonNotesAttachsService', () => {
  let service: ZoonNotesAttachsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonNotesAttachsService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
