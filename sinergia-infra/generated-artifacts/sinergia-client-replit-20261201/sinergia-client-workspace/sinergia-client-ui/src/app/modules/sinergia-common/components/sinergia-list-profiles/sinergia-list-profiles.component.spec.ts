import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaListProfilesComponent } from './sinergia-list-profiles.component';

describe('SinergiaListProfilesComponent', () => {
  let component: SinergiaListProfilesComponent;
  let fixture: ComponentFixture<SinergiaListProfilesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaListProfilesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaListProfilesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
