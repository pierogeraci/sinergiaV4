import { TestBed } from '@angular/core/testing';

import { SinergiaNotesAttachsService } from './zoon-notes-attachs.service';

describe('SinergiaNotesAttachsService', () => {
  let service: SinergiaNotesAttachsService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaNotesAttachsService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
