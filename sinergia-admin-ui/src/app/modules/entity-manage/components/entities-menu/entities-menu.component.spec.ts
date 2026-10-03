import { ComponentFixture, TestBed } from '@angular/core/testing';

import { EntitiesMenuComponent } from './entities-menu.component';

describe('EntitiesMenuComponent', () => {
  let component: EntitiesMenuComponent;
  let fixture: ComponentFixture<EntitiesMenuComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EntitiesMenuComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(EntitiesMenuComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
