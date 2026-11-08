import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaItemAllrelatedComponent } from './sinergia-item-allrelated.component';

describe('SinergiaItemAllrelatedComponent', () => {
  let component: SinergiaItemAllrelatedComponent;
  let fixture: ComponentFixture<SinergiaItemAllrelatedComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaItemAllrelatedComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemAllrelatedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
