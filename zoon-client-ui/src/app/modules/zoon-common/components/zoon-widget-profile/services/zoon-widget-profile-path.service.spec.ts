import { TestBed } from '@angular/core/testing';

import { ZoonWidgetProfilePathService } from './zoon-widget-profile-path.service';

describe('ZoonWidgetProfilePathService', () => {
  let service: ZoonWidgetProfilePathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetProfilePathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
