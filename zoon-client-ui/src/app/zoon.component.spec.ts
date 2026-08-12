import { TestBed, async } from '@angular/core/testing';
import { RouterTestingModule } from '@angular/router/testing';
import { ZoonComponent } from './zoon.component';

describe('AppComponent', () => {
  beforeEach(async(() => {
    TestBed.configureTestingModule({
      imports: [
        RouterTestingModule
      ],
      declarations: [
        ZoonComponent
      ],
    }).compileComponents();
  }));

  it('should create the app', () => {
    const fixture = TestBed.createComponent(ZoonComponent);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it(`should have as title 'zoon-client-ui'`, () => {
    const fixture = TestBed.createComponent(ZoonComponent);
    const app = fixture.componentInstance;
    expect(app.title).toEqual('zoon-client-ui');
  });

  it('should render title', () => {
    const fixture = TestBed.createComponent(ZoonComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement;
    expect(compiled.querySelector('.content span').textContent).toContain('zoon-client-ui app is running!');
  });
});
