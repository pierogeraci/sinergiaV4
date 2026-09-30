import { TestBed } from '@angular/core/testing';

import { ZoonWidgetTodoListPathService } from './zoon-widget-todo-list-path.service';

describe('ZoonWidgetTodoListPathService', () => {
  let service: ZoonWidgetTodoListPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonWidgetTodoListPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
