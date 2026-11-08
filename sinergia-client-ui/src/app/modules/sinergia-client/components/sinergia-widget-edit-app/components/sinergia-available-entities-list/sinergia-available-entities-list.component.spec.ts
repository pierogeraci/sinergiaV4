import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaAvailableEntitiesListComponent } from './sinergia-available-entities-list.component';

describe('SinergiaAvailableEntitiesListComponent', () => {
  let component: SinergiaAvailableEntitiesListComponent;
  let fixture: ComponentFixture<SinergiaAvailableEntitiesListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaAvailableEntitiesListComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAvailableEntitiesListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
