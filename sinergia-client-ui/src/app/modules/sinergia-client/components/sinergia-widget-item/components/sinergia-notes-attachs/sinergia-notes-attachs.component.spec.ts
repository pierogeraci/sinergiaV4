import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaNotesAttachsComponent } from './sinergia-notes-attachs.component';

describe('SinergiaNotesAttachsComponent', () => {
  let component: SinergiaNotesAttachsComponent;
  let fixture: ComponentFixture<SinergiaNotesAttachsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaNotesAttachsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaNotesAttachsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
