import {ComponentFixture, TestBed} from '@angular/core/testing';

import {ZoonWidgetNotePreviewComponent} from './zoon-widget-note-preview.component';

describe('ZoonWidgetNotePreviewComponent', () => {
  let component: ZoonWidgetNotePreviewComponent;
  let fixture: ComponentFixture<ZoonWidgetNotePreviewComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetNotePreviewComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetNotePreviewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
