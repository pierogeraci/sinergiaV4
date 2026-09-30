import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetTodoListComponent } from './zoon-widget-todo-list.component';

describe('ZoonWidgetTodoListComponent', () => {
  let component: ZoonWidgetTodoListComponent;
  let fixture: ComponentFixture<ZoonWidgetTodoListComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetTodoListComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetTodoListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
