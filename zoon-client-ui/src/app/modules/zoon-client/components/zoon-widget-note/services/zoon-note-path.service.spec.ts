import { TestBed } from '@angular/core/testing';

import { ZoonNotePathService } from './zoon-note-path.service';

describe('ZoonNotePathService', () => {
  let service: ZoonNotePathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonNotePathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
