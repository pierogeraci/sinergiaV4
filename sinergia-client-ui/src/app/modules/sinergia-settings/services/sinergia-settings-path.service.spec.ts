import { TestBed } from '@angular/core/testing';

import { SinergiaSettingsPathService } from './sinergia-settings-path.service';

describe('SinergiaSettingsPathService', () => {
  let service: SinergiaSettingsPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaSettingsPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
