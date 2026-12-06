import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaEmptyComponent } from './sinergia-empty.component';

describe('SinergiaEmptyComponent', () => {
  let component: SinergiaEmptyComponent;
  let fixture: ComponentFixture<SinergiaEmptyComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaEmptyComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaEmptyComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
