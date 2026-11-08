import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetTodoListHttpService } from './sinergia-widget-todo-list-http.service';

describe('SinergiaWidgetTodoListHttpService', () => {
  let service: SinergiaWidgetTodoListHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetTodoListHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
