import { TestBed } from '@angular/core/testing';

import { ZoonSettingsHttpService } from './zoon-settings-http.service';

describe('ZoonSettingsHttpService', () => {
  let service: ZoonSettingsHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonSettingsHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
