import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetAssignCollaboratorComponent } from './zoon-widget-assign-collaborator.component';

describe('ZoonWidgetAssignCollaboratorComponent', () => {
  let component: ZoonWidgetAssignCollaboratorComponent;
  let fixture: ComponentFixture<ZoonWidgetAssignCollaboratorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetAssignCollaboratorComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetAssignCollaboratorComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
