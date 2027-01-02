/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Umsatz, den die Kartenseite oder Hibiscus schon kennt. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Umsatz, der nicht noch einmal aus einer Kartenabrechnung übernommen werden darf. */
public record BekannterUmsatz(LocalDate datum, LocalDate valuta, BigDecimal betrag) {
}
