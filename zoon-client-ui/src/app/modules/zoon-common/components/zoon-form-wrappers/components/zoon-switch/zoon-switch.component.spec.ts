import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonSwitchComponent } from './zoon-switch.component';

describe('ZoonSwitchComponent', () => {
  let component: ZoonSwitchComponent;
  let fixture: ComponentFixture<ZoonSwitchComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonSwitchComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonSwitchComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
