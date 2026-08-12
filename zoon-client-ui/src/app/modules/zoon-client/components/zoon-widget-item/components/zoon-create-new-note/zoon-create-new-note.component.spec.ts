import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonCreateNewNoteComponent } from './zoon-create-new-note.component';

describe('ZoonCreateNewNoteComponent', () => {
  let component: ZoonCreateNewNoteComponent;
  let fixture: ComponentFixture<ZoonCreateNewNoteComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonCreateNewNoteComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonCreateNewNoteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
