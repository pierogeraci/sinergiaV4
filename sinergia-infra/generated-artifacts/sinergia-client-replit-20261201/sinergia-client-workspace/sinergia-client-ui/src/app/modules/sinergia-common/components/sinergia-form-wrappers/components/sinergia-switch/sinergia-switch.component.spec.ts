import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaSwitchComponent } from './sinergia-switch.component';

describe('SinergiaSwitchComponent', () => {
  let component: SinergiaSwitchComponent;
  let fixture: ComponentFixture<SinergiaSwitchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaSwitchComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaSwitchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
