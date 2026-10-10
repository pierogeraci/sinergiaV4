export interface LookupSearchContext {
  entityType: string;
  propertyName: string;
  charactersToSearch?: string;
  // ask only for the linkable types of the property (no items)
  targetsOnly?: boolean;
}

/**
 * Linkable type of a lookup property, as resolved by the server from the CURRENT property
 * definition. The configuration travels with it: it is deliberately not published in the shared
 * entity store, so general and folder filter panels are not affected by a lookup being opened.
 */
export interface ILookupTargetType {
  entityName: string;
  includeDescendants: boolean;
  descendant: boolean;
  entityConfig?: any;
}

/**
 * Remove UI-only scope selectors while keeping the expression tree intact.
 * Custom leaves retain their JSON types and operators for the strict server parser.
 */
export function lookupSearchFilters(input: any[], mapSystem: (filter: any) => any): any[] {
  if (!Array.isArray(input)) {
    throw new Error('Lookup filters must be an array');
  }
  const result: any[] = [];
  let separator = 'AND';
  for (const part of input) {
    if (typeof part === 'string') {
      if (part !== 'AND' && part !== 'OR') {
        throw new Error('Invalid lookup filter separator');
      }
      separator = part;
      continue;
    }
    let mapped: any;
    if (Array.isArray(part)) {
      mapped = lookupSearchFilters(part, mapSystem);
      if (mapped.length === 0) { continue; }
    } else if (part && part.rsqlPF === 'entity') {
      continue; // Scope is resolved from the source property, never from the UI.
    } else if (part && part.type === 'generalEntity') {
      continue; // Text is sent separately as a mandatory title constraint.
    } else if (part && part.type === 'system') {
      mapped = mapSystem(part);
      if (mapped == null) {
        const scopeSelector = ['item', 'widget'].includes(part.rsqlPF);
        const anyDate = ['creationDate', 'lastModified'].includes(part.rsqlPF) && part.rsqlSF === 'ANY';
        if (!scopeSelector && !anyDate) {
          throw new Error('Unsupported lookup system filter');
        }
        continue;
      }
    } else {
      mapped = part;
    }
    if (result.length) { result.push(separator); }
    result.push(mapped);
    separator = 'AND';
  }
  return result;
}
