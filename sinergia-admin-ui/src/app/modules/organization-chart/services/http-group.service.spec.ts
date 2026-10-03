import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule } from '@angular/common/http/testing';

import { HttpGroupService } from './http-group.service';
import { PathModuleService } from './path-module.service';
import { SnackbarService } from '../../shared/components/widget-snackbar/services/snackbar.service';

describe('HttpGroupService', () => {
  let service: HttpGroupService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [HttpGroupService, PathModuleService, SnackbarService]
    });
    service = TestBed.inject(HttpGroupService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
