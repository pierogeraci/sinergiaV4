package it.csa.sinergia.engine.domain.model;

/**
 * Dati minimi di una definizione di entità corrente usati dalla navigazione a cartelle:
 * servono solo il nome, se l'entità è una cartella e se è di sistema. Leggerli senza caricare
 * la definizione completa (centinaia di KB per entità) evita di rileggere megabyte a ogni chiamata.
 */
public record EntityHierarchyInfo(String entityName, boolean sinergiaFolder, boolean systemEntity) {
}
