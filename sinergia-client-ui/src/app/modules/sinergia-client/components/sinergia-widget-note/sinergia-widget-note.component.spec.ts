import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetNoteComponent } from './sinergia-widget-note.component';

describe('SinergiaWidgetNoteComponent', () => {
  let component: SinergiaWidgetNoteComponent;
  let fixture: ComponentFixture<SinergiaWidgetNoteComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetNoteComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetNoteComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
