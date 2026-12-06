import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaNoteEditorComponent } from './sinergia-note-editor.component';

describe('SinergiaNoteEditorComponent', () => {
  let component: SinergiaNoteEditorComponent;
  let fixture: ComponentFixture<SinergiaNoteEditorComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaNoteEditorComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaNoteEditorComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
