import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonNotesAttachsComponent } from './zoon-notes-attachs.component';

describe('ZoonNotesAttachsComponent', () => {
  let component: ZoonNotesAttachsComponent;
  let fixture: ComponentFixture<ZoonNotesAttachsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonNotesAttachsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonNotesAttachsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
