import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAddToItemComponent } from './zoon-add-to-item.component';

describe('ZoonAddToItemComponent', () => {
  let component: ZoonAddToItemComponent;
  let fixture: ComponentFixture<ZoonAddToItemComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAddToItemComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAddToItemComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
