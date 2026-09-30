import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonLookupCreateNewComponent } from './zoon-lookup-create-new.component';

describe('ZoonLookupCreateNewComponent', () => {
  let component: ZoonLookupCreateNewComponent;
  let fixture: ComponentFixture<ZoonLookupCreateNewComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonLookupCreateNewComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonLookupCreateNewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
