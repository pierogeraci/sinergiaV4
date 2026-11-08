import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAddToItemComponent } from './sinergia-add-to-item.component';

describe('SinergiaAddToItemComponent', () => {
  let component: SinergiaAddToItemComponent;
  let fixture: ComponentFixture<SinergiaAddToItemComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaAddToItemComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAddToItemComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
