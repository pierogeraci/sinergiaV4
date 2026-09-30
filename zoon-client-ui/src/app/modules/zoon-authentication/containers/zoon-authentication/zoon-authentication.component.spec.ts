import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAuthenticationComponent } from './zoon-authentication.component';

describe('ZoonAuthenticationComponent', () => {
  let component: ZoonAuthenticationComponent;
  let fixture: ComponentFixture<ZoonAuthenticationComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonAuthenticationComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAuthenticationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
