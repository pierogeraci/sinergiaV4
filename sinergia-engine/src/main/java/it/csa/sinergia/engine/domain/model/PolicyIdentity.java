package it.csa.sinergia.engine.domain.model;

/**
 * Identità di una policy ricavata da una versione storica dell'entità: nome (immutabile) e
 * chiave stabile se era già persistita. Non porta permessi: quelli si leggono sempre dalla
 * definizione corrente.
 */
public record PolicyIdentity(String name, String key) {
}
