import { TestBed } from '@angular/core/testing';

import { SinergiaCheckViewSpinnerFullPageService } from './sinergia-check-view-spinner-full-page.service';

describe('SinergiaCheckViewSpinnerFullPageService', () => {
  let service: SinergiaCheckViewSpinnerFullPageService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaCheckViewSpinnerFullPageService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
