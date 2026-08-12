import { async, ComponentFixture, TestBed } from '@angular/core/testing';
import {ZoonWidgetWorkplaceEntityComponent} from './zoon-widget-workplace-entity.component';


describe('ZoonWidgetWorkplaceEntityComponent', () => {
  let component: ZoonWidgetWorkplaceEntityComponent;
  let fixture: ComponentFixture<ZoonWidgetWorkplaceEntityComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetWorkplaceEntityComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetWorkplaceEntityComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
