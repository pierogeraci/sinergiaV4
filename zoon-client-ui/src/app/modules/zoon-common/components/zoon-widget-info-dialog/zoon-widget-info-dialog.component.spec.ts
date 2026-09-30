import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetInfoDialogComponent } from './zoon-widget-info-dialog.component';

describe('ZoonWidgetInfoDialogComponent', () => {
  let component: ZoonWidgetInfoDialogComponent;
  let fixture: ComponentFixture<ZoonWidgetInfoDialogComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetInfoDialogComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetInfoDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
