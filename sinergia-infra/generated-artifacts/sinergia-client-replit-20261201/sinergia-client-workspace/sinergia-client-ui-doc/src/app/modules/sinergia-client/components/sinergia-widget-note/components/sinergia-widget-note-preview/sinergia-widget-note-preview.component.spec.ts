import {ComponentFixture, TestBed} from '@angular/core/testing';

import {SinergiaWidgetNotePreviewComponent} from './sinergia-widget-note-preview.component';

describe('SinergiaWidgetNotePreviewComponent', () => {
  let component: SinergiaWidgetNotePreviewComponent;
  let fixture: ComponentFixture<SinergiaWidgetNotePreviewComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetNotePreviewComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetNotePreviewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
