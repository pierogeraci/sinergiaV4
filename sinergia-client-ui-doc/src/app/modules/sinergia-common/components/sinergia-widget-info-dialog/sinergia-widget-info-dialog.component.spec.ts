import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWidgetInfoDialogComponent } from './sinergia-widget-info-dialog.component';

describe('SinergiaWidgetInfoDialogComponent', () => {
  let component: SinergiaWidgetInfoDialogComponent;
  let fixture: ComponentFixture<SinergiaWidgetInfoDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetInfoDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetInfoDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
