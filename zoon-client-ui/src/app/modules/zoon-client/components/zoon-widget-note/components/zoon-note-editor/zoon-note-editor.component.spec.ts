import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonNoteEditorComponent } from './zoon-note-editor.component';

describe('ZoonNoteEditorComponent', () => {
  let component: ZoonNoteEditorComponent;
  let fixture: ComponentFixture<ZoonNoteEditorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonNoteEditorComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonNoteEditorComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
