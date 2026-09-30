import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonTextAreaComponent } from './zoon-text-area.component';

describe('ZoonTextAreaComponent', () => {
  let component: ZoonTextAreaComponent;
  let fixture: ComponentFixture<ZoonTextAreaComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonTextAreaComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonTextAreaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
