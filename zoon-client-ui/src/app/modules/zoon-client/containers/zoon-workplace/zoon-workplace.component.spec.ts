import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonWorkplaceComponent } from './zoon-workplace.component';

describe('WorkplaceComponent', () => {
  let component: ZoonWorkplaceComponent;
  let fixture: ComponentFixture<ZoonWorkplaceComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonWorkplaceComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonWorkplaceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
