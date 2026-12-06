import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaWorkplaceComponent } from './sinergia-workplace.component';

describe('WorkplaceComponent', () => {
  let component: SinergiaWorkplaceComponent;
  let fixture: ComponentFixture<SinergiaWorkplaceComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaWorkplaceComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWorkplaceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
