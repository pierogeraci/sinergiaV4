import { TestBed } from '@angular/core/testing';

import { CanLeaveItemGuard } from './can-leave-item.guard';

describe('CanLeaveItemGuard', () => {
  let guard: CanLeaveItemGuard;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    guard = TestBed.inject(CanLeaveItemGuard);
  });

  it('should be created', () => {
    expect(guard).toBeTruthy();
  });
});
