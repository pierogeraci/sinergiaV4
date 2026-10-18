import {reflowStylesForHiddenFields} from './layout-hidden-fields';

describe('reflowStylesForHiddenFields', () => {
    const f = (name: string, style: string) => ({name, style});

    it('non cambia nulla se tutti i campi sono visibili', () => {
        const fields = [f('a', 'col-12 zs-rb-xs-0'), f('b', 'col-12 zs-rb-xs-1')];
        expect(reflowStylesForHiddenFields(fields, new Set(['a', 'b'])).size).toBe(0);
    });

    it('un campo nascosto che apriva la riga passa l\'inizio riga al successivo', () => {
        const fields = [
            f('a', 'col-12 zs-rb-xs-0 col-md-6 offset-md-0 zs-rb-md-0'),
            f('b', 'col-12 zs-rb-xs-1 col-md-6 offset-md-0 zs-rb-md-1'),
            f('c', 'col-12 zs-rb-xs-1 col-md-6 offset-md-6 zs-rb-md-0')];
        const out = reflowStylesForHiddenFields(fields, new Set(['a', 'c']));
        expect(out.has('a')).toBeFalse();
        const c = out.get('c')!;
        // xs aveva già rb=1: invariato; md: c era nella riga di b, ora la apre a sinistra
        expect(c).toContain('zs-rb-md-1');
        expect(c).toContain('offset-md-0');
        expect(c).not.toContain('offset-md-6');
        expect(c).toContain('zs-rb-xs-1');
    });

    it('un nascosto a metà riga chiude il buco davanti al successivo', () => {
        const fields = [
            f('a', 'col-12 zs-rb-xs-0 col-md-3 offset-md-0 zs-rb-md-0'),
            f('b', 'col-12 zs-rb-xs-0 col-md-3 offset-md-0 zs-rb-md-0'),
            f('c', 'col-12 zs-rb-xs-0 col-md-3 offset-md-2 zs-rb-md-0')];
        const out = reflowStylesForHiddenFields(fields, new Set(['a', 'c']));
        const c = out.get('c')!;
        expect(c).toContain('zs-rb-md-0');
        expect(c).toContain('offset-md-0');
    });

    it('ignora le form senza layout', () => {
        const fields = [f('a', 'col-xs-12'), f('b', 'col-xs-12')];
        expect(reflowStylesForHiddenFields(fields, new Set(['b'])).size).toBe(0);
    });
});
