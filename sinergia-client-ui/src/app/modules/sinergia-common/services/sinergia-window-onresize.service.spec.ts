import { TestBed } from '@angular/core/testing';

import {SinergiaWindowOnresizeService} from './sinergia-window-onresize.service';

describe('SinergiaWindowOnresizeService', () => {
  let service: SinergiaWindowOnresizeService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWindowOnresizeService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
