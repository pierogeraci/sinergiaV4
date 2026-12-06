import {ComponentFixture, TestBed} from '@angular/core/testing';

// components
import {SinergiaWidgetEditAppComponent} from './sinergia-widget-edit-app.component';

describe('SinergiaWidgetEditAppComponent', () => {
  let component: SinergiaWidgetEditAppComponent;
  let fixture: ComponentFixture<SinergiaWidgetEditAppComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaWidgetEditAppComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWidgetEditAppComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
