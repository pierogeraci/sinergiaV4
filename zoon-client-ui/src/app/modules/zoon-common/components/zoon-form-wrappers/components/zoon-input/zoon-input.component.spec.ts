import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonInputComponent } from './zoon-input.component';

describe('ZoonInputComponent', () => {
  let component: ZoonInputComponent;
  let fixture: ComponentFixture<ZoonInputComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonInputComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonInputComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
