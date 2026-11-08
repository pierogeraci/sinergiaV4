import { TestBed } from '@angular/core/testing';

import { SinergiaSettingsHttpService } from './sinergia-settings-http.service';

describe('SinergiaSettingsHttpService', () => {
  let service: SinergiaSettingsHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaSettingsHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
