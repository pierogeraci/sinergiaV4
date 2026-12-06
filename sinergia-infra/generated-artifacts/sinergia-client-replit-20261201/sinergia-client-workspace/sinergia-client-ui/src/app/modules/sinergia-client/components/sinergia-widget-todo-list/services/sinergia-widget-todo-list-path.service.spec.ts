import { TestBed } from '@angular/core/testing';

import { SinergiaWidgetTodoListPathService } from './sinergia-widget-todo-list-path.service';

describe('SinergiaWidgetTodoListPathService', () => {
  let service: SinergiaWidgetTodoListPathService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaWidgetTodoListPathService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
