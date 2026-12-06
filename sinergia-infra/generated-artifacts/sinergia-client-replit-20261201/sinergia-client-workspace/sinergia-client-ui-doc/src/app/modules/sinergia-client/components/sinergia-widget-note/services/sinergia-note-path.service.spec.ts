import { TestBed } from '@angular/core/testing';

import { SinergiaNotePathService } from './sinergia-note-path.service';

describe('SinergiaNotePathService', () => {
  let service: SinergiaNotePathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaNotePathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
