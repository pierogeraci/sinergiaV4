import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWidgetEntityComponent } from './zoon-widget-entity.component';

describe('ZoonWidgetEntityComponent', () => {
  let component: ZoonWidgetEntityComponent;
  let fixture: ComponentFixture<ZoonWidgetEntityComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWidgetEntityComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWidgetEntityComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
