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

/**
 * @param fields campi del fieldset nell'ordine della form, nascosti compresi
 * @returns stile corretto per i soli campi visibili che lo richiedono (gli altri non compaiono)
 */
export function reflowStylesForHiddenFields(
    fields: ReadonlyArray<{ name: string; style: string | null | undefined }>,
    visible: ReadonlySet<string>
): Map<string, string> {
    const result = new Map<string, string>();
    if (fields.every(f => visible.has(f.name))) {
        return result;
    }
    const tokensOf = (style: string | null | undefined) => (style ?? '').split(/\s+/).filter(Boolean);
    // per dispositivo: dopo un nascosto, è nascosto anche un inizio riga?
    const pending = BREAKPOINTS.map(() => ({any: false, rowStart: false}));
    for (const field of fields) {
        const tokens = tokensOf(field.style);
        if (!tokens.some(t => t.startsWith('zs-rb-'))) {
            continue; // form senza layout: nulla da ricalcolare
        }
        const resolved = BREAKPOINTS.map(bp => resolve(tokens, bp));
        if (!visible.has(field.name)) {
            resolved.forEach((r, i) => {
                pending[i].any = true;
                pending[i].rowStart = pending[i].rowStart || r.rb === 1;
            });
            continue;
        }
        let changed = false;
        const next = resolved.map((r, i) => {
            const state = pending[i];
            let out = {...r};
            if (state.any && r.rb === 0) {
                out = {rb: state.rowStart ? 1 : 0, offset: 0};
            } else if (state.any && r.rb === 1) {
                out = {...r};
            }
            if (out.rb !== r.rb || out.offset !== r.offset) {
                changed = true;
            }
            pending[i] = {any: false, rowStart: false};
            return out;
        });
        if (changed) {
            const kept = tokens.filter(t => !/^zs-rb-(xs|sm|md|lg)-[01]$/.test(t) && !/^offset(-(sm|md|lg))?-\d+$/.test(t));
            next.forEach((r, i) => {
                const bp = BREAKPOINTS[i];
                kept.push(`zs-rb-${bp}-${r.rb}`, bp === 'xs' ? `offset-${r.offset}` : `offset-${bp}-${r.offset}`);
            });
            result.set(field.name, kept.join(' '));
        }
    }
    return result;
}
