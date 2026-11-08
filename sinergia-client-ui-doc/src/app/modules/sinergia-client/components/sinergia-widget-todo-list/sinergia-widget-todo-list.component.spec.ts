import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetTodoListComponent } from './sinergia-widget-todo-list.component';

describe('SinergiaWidgetTodoListComponent', () => {
  let component: SinergiaWidgetTodoListComponent;
  let fixture: ComponentFixture<SinergiaWidgetTodoListComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetTodoListComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetTodoListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
