import {ConfiguredLogo, DEFAULT_LOGO, FALLBACK_LOGO} from './logo';

describe('ConfiguredLogo', () => {
  it('usa il percorso impostato in environment.json', () => {
    const logo = new ConfiguredLogo({LOGO_LOGIN: ' /branding/cliente.svg '}, 'LOGO_LOGIN');
    expect(logo.src).toBe('/branding/cliente.svg');
  });

  it('senza chiave o con valore vuoto resta il logo predefinito', () => {
    expect(new ConfiguredLogo({}, 'LOGO_HEADER').src).toBe(DEFAULT_LOGO);
    expect(new ConfiguredLogo(undefined, 'LOGO_HEADER').src).toBe(DEFAULT_LOGO);
    expect(new ConfiguredLogo({LOGO_HEADER: '  '}, 'LOGO_HEADER').src).toBe(DEFAULT_LOGO);
    expect(new ConfiguredLogo({LOGO_HEADER: 42}, 'LOGO_HEADER').src).toBe(DEFAULT_LOGO);
  });

  it('file mancante: passa al logo Sinergia una sola volta', () => {
    const logo = new ConfiguredLogo({LOGO_HEADER: '/branding/assente.svg'}, 'LOGO_HEADER');
    logo.useFallback();
    expect(logo.src).toBe(FALLBACK_LOGO);
    logo.useFallback();
    expect(logo.src).toBe(FALLBACK_LOGO);
  });
});
