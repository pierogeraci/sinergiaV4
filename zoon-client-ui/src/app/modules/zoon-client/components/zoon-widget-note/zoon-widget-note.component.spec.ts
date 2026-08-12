import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetNoteComponent } from './zoon-widget-note.component';

describe('ZoonWidgetNoteComponent', () => {
  let component: ZoonWidgetNoteComponent;
  let fixture: ComponentFixture<ZoonWidgetNoteComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetNoteComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetNoteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
