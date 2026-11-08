import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaTextAreaComponent } from './sinergia-text-area.component';

describe('SinergiaTextAreaComponent', () => {
  let component: SinergiaTextAreaComponent;
  let fixture: ComponentFixture<SinergiaTextAreaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaTextAreaComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaTextAreaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
