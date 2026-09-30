import { TestBed } from '@angular/core/testing';

import { ZoonSettingsPathService } from './zoon-settings-path.service';

describe('ZoonSettingsPathService', () => {
  let service: ZoonSettingsPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonSettingsPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
