import {ComponentFixture, TestBed} from '@angular/core/testing';

import {WidgetSnackBarComponent} from './widget-snackbar.component';

describe('WidgetSnackBarComponent', () => {
  let component: WidgetSnackBarComponent;
  let fixture: ComponentFixture<WidgetSnackBarComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetSnackBarComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetSnackBarComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
