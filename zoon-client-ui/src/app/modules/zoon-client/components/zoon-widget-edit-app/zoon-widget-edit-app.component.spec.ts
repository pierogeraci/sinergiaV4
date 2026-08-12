import {ComponentFixture, TestBed} from '@angular/core/testing';

// components
import {ZoonWidgetEditAppComponent} from './zoon-widget-edit-app.component';

describe('ZoonWidgetEditAppComponent', () => {
  let component: ZoonWidgetEditAppComponent;
  let fixture: ComponentFixture<ZoonWidgetEditAppComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonWidgetEditAppComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetEditAppComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
