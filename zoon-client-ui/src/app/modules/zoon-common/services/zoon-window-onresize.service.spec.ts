import { TestBed } from '@angular/core/testing';

import {ZoonWindowOnresizeService} from './zoon-window-onresize.service';

describe('ZoonWindowOnresizeService', () => {
  let service: ZoonWindowOnresizeService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWindowOnresizeService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
