import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetAssignCollaboratorComponent } from './sinergia-widget-assign-collaborator.component';

describe('SinergiaWidgetAssignCollaboratorComponent', () => {
  let component: SinergiaWidgetAssignCollaboratorComponent;
  let fixture: ComponentFixture<SinergiaWidgetAssignCollaboratorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetAssignCollaboratorComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetAssignCollaboratorComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
