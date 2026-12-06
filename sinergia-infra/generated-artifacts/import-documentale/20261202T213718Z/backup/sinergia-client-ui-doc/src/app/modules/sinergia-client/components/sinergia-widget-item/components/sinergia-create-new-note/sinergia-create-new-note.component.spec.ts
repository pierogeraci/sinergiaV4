import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaCreateNewNoteComponent } from './sinergia-create-new-note.component';

describe('SinergiaCreateNewNoteComponent', () => {
  let component: SinergiaCreateNewNoteComponent;
  let fixture: ComponentFixture<SinergiaCreateNewNoteComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaCreateNewNoteComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaCreateNewNoteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
