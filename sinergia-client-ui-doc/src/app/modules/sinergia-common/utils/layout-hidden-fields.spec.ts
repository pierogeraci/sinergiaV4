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

    it('con ordine diverso fra dispositivi ricalcola il campo che segue il nascosto su quel dispositivo', () => {
        // laptop: H e Z nella stessa riga, Y sotto; mobile: Z, poi H e Y nella stessa riga
        const fields = [
            f('h', 'col-6 zs-ord-xs-1 zs-rb-xs-1 col-md-6 offset-md-0 zs-ord-md-0 zs-rb-md-0'),
            f('z', 'col-6 zs-ord-xs-0 zs-rb-xs-0 col-md-6 offset-md-0 zs-ord-md-1 zs-rb-md-0'),
            f('y', 'col-6 zs-ord-xs-2 zs-rb-xs-0 col-md-12 offset-md-0 zs-ord-md-2 zs-rb-md-1')];
        const out = reflowStylesForHiddenFields(fields, new Set(['z', 'y']));
        // su mobile Y apre la riga che era di H, invece di salire accanto a Z
        expect(out.has('z')).toBeFalse();
        const y = out.get('y')!;
        expect(y).toContain('zs-rb-xs-1');
        expect(y).toContain('zs-rb-md-1');
        expect(y).toContain('zs-ord-xs-2');
    });

    it('l\'ordine del dispositivo più piccolo vale anche per i più grandi', () => {
        // ordine solo su xs: anche su md B precede A
        const fields = [
            f('a', 'col-12 zs-ord-xs-1 zs-rb-xs-1 col-md-6 offset-md-0 zs-rb-md-0'),
            f('b', 'col-12 zs-ord-xs-0 zs-rb-xs-0 col-md-6 offset-md-0 zs-rb-md-1'),
            f('c', 'col-12 zs-ord-xs-2 zs-rb-xs-1 col-md-6 offset-md-0 zs-rb-md-0')];
        const out = reflowStylesForHiddenFields(fields, new Set(['a', 'c']));
        // su md l'ordine è B, A, C: B (nascosto) apriva la riga, quindi A la apre ora
        expect(out.get('a')).toContain('zs-rb-md-1');
    });

    it('ignora le form senza layout', () => {
        const fields = [f('a', 'col-xs-12'), f('b', 'col-xs-12')];
        expect(reflowStylesForHiddenFields(fields, new Set(['b'])).size).toBe(0);
    });
});
