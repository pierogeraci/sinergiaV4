import { TestBed } from '@angular/core/testing';

import { SinergiaNoteHttpService } from './sinergia-note-http.service';

describe('SinergiaNoteHttpService', () => {
  let service: SinergiaNoteHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaNoteHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
