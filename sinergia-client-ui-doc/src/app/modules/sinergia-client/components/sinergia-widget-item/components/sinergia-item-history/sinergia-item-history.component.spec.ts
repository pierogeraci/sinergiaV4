import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaItemHistoryComponent } from './sinergia-item-history.component';

describe('SinergiaItemHistoryComponent', () => {
  let component: SinergiaItemHistoryComponent;
  let fixture: ComponentFixture<SinergiaItemHistoryComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaItemHistoryComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaItemHistoryComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
