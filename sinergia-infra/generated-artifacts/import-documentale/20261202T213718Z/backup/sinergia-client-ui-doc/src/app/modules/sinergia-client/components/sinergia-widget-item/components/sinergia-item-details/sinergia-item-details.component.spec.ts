import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaItemDetailsComponent } from './sinergia-item-details.component';

describe('SinergiaItemDetailsComponent', () => {
  let component: SinergiaItemDetailsComponent;
  let fixture: ComponentFixture<SinergiaItemDetailsComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaItemDetailsComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemDetailsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
