import { TestBed } from '@angular/core/testing';

import { ZoonWidgetTodoListHttpService } from './zoon-widget-todo-list-http.service';

describe('ZoonWidgetTodoListHttpService', () => {
  let service: ZoonWidgetTodoListHttpService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetTodoListHttpService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
