import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAuthenticationComponent } from './sinergia-authentication.component';

describe('SinergiaAuthenticationComponent', () => {
  let component: SinergiaAuthenticationComponent;
  let fixture: ComponentFixture<SinergiaAuthenticationComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaAuthenticationComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAuthenticationComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
