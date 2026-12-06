/**
 * Layout della form con campi nascosti dai permessi (regola D3): i campi visibili che seguono
 * scorrono al posto di quelli nascosti, senza buchi e senza finire in coda alla riga precedente.
 *
 * Lo stile generato dal motore codifica, per ogni campo e dispositivo, l'interruzione di riga
 * (zs-rb-<bp>-1|0) e lo scarto (offset) rispetto al campo precedente. Se il precedente è nascosto
 * quei valori non hanno più senso: qui vengono ricalcolati solo per i campi visibili.
 */
const BREAKPOINTS = ['xs', 'sm', 'md', 'lg'] as const;

interface Resolved {
    rb: number;
    offset: number;
}

function resolve(tokens: string[], bp: typeof BREAKPOINTS[number]): Resolved {
    const index = BREAKPOINTS.indexOf(bp);
    let rb = 0;
    let offset = 0;
    for (let i = 0; i <= index; i++) {
        const name = BREAKPOINTS[i];
        const rbToken = tokens.find(t => t === `zs-rb-${name}-0` || t === `zs-rb-${name}-1`);
        if (rbToken) {
            rb = rbToken.endsWith('1') ? 1 : 0;
        }
        const pattern = name === 'xs' ? /^offset-(\d+)$/ : new RegExp(`^offset-${name}-(\\d+)$`);
        const offsetToken = tokens.map(t => pattern.exec(t)).find(m => !!m);
        if (offsetToken) {
            offset = Number(offsetToken[1]);
        }
    }
    return {rb, offset};
}

/** Ordine CSS del campo sul dispositivo: come `.zs-ordered`, il valore del dispositivo più piccolo vale per i più grandi. */
function orderOf(tokens: string[], bp: typeof BREAKPOINTS[number]): number {
    let order = 0;
    for (let i = 0; i <= BREAKPOINTS.indexOf(bp); i++) {
        const token = tokens.map(t => new RegExp(`^zs-ord-${BREAKPOINTS[i]}-(\\d+)$`).exec(t)).find(m => !!m);
        if (token) {
            order = Number(token[1]);
        }
    }
    return order;
}

/**
 * @param fields campi del fieldset nell'ordine della form, nascosti compresi
 * @returns stile corretto per i soli campi visibili che lo richiedono (gli altri non compaiono)
 *
 * Ogni dispositivo è ricalcolato nel proprio ordine visivo (token zs-ord-<bp>-N, a parità l'ordine della form):
 * l'interruzione di riga e lo scarto di un campo si riferiscono al campo che lo precede su quel dispositivo.
 */
export function reflowStylesForHiddenFields(
    fields: ReadonlyArray<{ name: string; style: string | null | undefined }>,
    visible: ReadonlySet<string>
): Map<string, string> {
    const result = new Map<string, string>();
    if (fields.every(f => visible.has(f.name))) {
        return result;
    }
    const laidOut = fields
        .map(field => ({field, tokens: (field.style ?? '').split(/\s+/).filter(Boolean)}))
        // form senza layout: nulla da ricalcolare
        .filter(entry => entry.tokens.some(t => t.startsWith('zs-rb-')))
        .map(entry => ({...entry, resolved: BREAKPOINTS.map(bp => resolve(entry.tokens, bp))}));

    // valori ricalcolati per campo visibile e dispositivo
    const next = new Map<string, Resolved[]>();
    laidOut.filter(entry => visible.has(entry.field.name))
        .forEach(entry => next.set(entry.field.name, entry.resolved.map(r => ({...r}))));

    BREAKPOINTS.forEach((bp, i) => {
        // ordinamento stabile: a parità di ordine resta l'ordine della form (come nel DOM)
        const ordered = laidOut
            .map((entry, index) => ({entry, index, order: orderOf(entry.tokens, bp)}))
            .sort((a, b) => a.order - b.order || a.index - b.index)
            .map(item => item.entry);
        // dopo uno o più nascosti: è nascosto anche un inizio riga?
        let pending = {any: false, rowStart: false};
        for (const entry of ordered) {
            const r = entry.resolved[i];
            if (!visible.has(entry.field.name)) {
                pending = {any: true, rowStart: pending.rowStart || r.rb === 1};
                continue;
            }
            if (pending.any && r.rb === 0) {
                next.get(entry.field.name)![i] = {rb: pending.rowStart ? 1 : 0, offset: 0};
            }
            pending = {any: false, rowStart: false};
        }
    });

    laidOut.filter(entry => next.has(entry.field.name)).forEach(entry => {
        const values = next.get(entry.field.name)!;
        if (values.every((r, i) => r.rb === entry.resolved[i].rb && r.offset === entry.resolved[i].offset)) {
            return;
        }
        const kept = entry.tokens.filter(t => !/^zs-rb-(xs|sm|md|lg)-[01]$/.test(t) && !/^offset(-(sm|md|lg))?-\d+$/.test(t));
        values.forEach((r, i) => {
            const bp = BREAKPOINTS[i];
            kept.push(`zs-rb-${bp}-${r.rb}`, bp === 'xs' ? `offset-${r.offset}` : `offset-${bp}-${r.offset}`);
        });
        result.set(entry.field.name, kept.join(' '));
    });
    return result;
}
