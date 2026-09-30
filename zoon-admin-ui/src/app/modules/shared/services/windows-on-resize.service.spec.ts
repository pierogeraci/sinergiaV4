import { TestBed } from '@angular/core/testing';

import { WindowsOnResizeService } from './windows-on-resize.service';

describe('WindowsOnResizeService', () => {
  let service: WindowsOnResizeService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(WindowsOnResizeService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
