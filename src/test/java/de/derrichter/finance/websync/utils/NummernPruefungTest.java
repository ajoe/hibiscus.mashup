/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für NummernPruefung (IBAN-, Kontonummer- und Kreditkartenprüfung ohne
 * commons-validator).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Die erwarteten Werte stammen aus commons-validator 1.11 (IBANCheckDigit, LongValidator und
 * CreditCardValidator(7L)) – also aus der Bibliothek, die NummernPruefung ersetzt. Verglichen mit
 * 104 445 IBAN-Texten und 320 000 Kartennummern ergab sich kein abweichendes Ergebnis; bei den
 * Zahlen weichen nur Dezimaltexte ab (siehe zahlKeineDezimalzahl). Alle Nummern sind frei erfunden
 * oder öffentliche Beispielnummern.
 */
class NummernPruefungTest {

   @ParameterizedTest(name = "{0}")
   @ValueSource(strings = {
      "DE89370400440532013000",
      "DE02120300000000202051",
      "AT611904300234573201",
      "NL91ABNA0417164300",
      "CH9300762011623852957",
      "FR1420041010050500013M02606",
      "GB82WEST12345698765432",
      "BE68539007547034",
      "FI2112345600000785",
      "DK5000400440116243",
      "ES9121000418450200051332",
      "IT60X0542811101000000123456",
      "PL61109010140000071219812874",
      // Kleinschreibung ist gleichgültig
      "de89370400440532013000",
      "fr1420041010050500013m02606",
   })
   void ibanGueltig(String text) {
      assertTrue(NummernPruefung.istGueltigeIban(text), "erwartet gültig: " + text);
   }

   @ParameterizedTest(name = "{0}")
   @ValueSource(strings = {
      // Prüfziffer verstellt
      "DE88370400440532013000",
      "DE99370400440532013000",
      // Prüfziffern, die das IBAN-Register nicht vergibt
      "DE00370400440532013000",
      "DE01370400440532013000",
      // norwegische Beispiel-IBAN aus dem Internet: die Prüfziffer geht nicht auf 1
      "NO93860105354041594",
      // zu kurz, leer, nur Buchstaben
      "",
      "DE",
      "DE89370400440532013",
      "XXXXXXXXXX",
      // Leerschritte und Sonderzeichen machen die IBAN kaputt (im Konto-Assistenten werden sie
      // vorher entfernt)
      "DE 89 370400440532013000",
      "DE8937040044053201300 0",
      "DE89370400440532013000.",
      "DE8937040044053201300Ä",
   })
   void ibanUngueltig(String text) {
      assertFalse(NummernPruefung.istGueltigeIban(text), "erwartet ungültig: " + text);
   }

   @Test
   void ibanOhneText() {
      assertFalse(NummernPruefung.istGueltigeIban(null));
   }

   @ParameterizedTest(name = "[{0}]")
   @CsvSource({
      "12345678, true",
      "0, true",
      "0000000000, true",
      "'-123', true",
      "'-0', true",
      "' 12 ', true",
      "'123456789012345678', true",
      // ein Plus akzeptierte die alte Prüfung nicht
      "'+123', false",
      "12x, false",
      "'1 2', false",
      "1_000, false",
      "0x1F, false",
      "'1e3', false",
      "'', false",
      "' ', false",
      // über die Größe eines long hinaus
      "99999999999999999999, false",
   })
   void zahlWieLongValidator(String text, boolean erwartet) {
      assertEquals(erwartet, NummernPruefung.istGueltigeZahl(text), "Ergebnis für [" + text + "]");
   }

   @ParameterizedTest(name = "[{0}]")
   @ValueSource(strings = { "1.234", "12.0", ".5" })
   void zahlKeineDezimalzahl(String text) {
      // Einzige Abweichung von commons-validator: LongValidator ließ wegen der eingestellten Sprache
      // Dezimalzahlen durch, Long.parseLong kurz danach hätte sie aber abgelehnt
      assertFalse(NummernPruefung.istGueltigeZahl(text), "erwartet abgelehnt: " + text);
   }

   @Test
   void zahlOhneText() {
      assertFalse(NummernPruefung.istGueltigeZahl(null));
   }

   @ParameterizedTest(name = "{0}")
   @ValueSource(strings = {
      // Visa (Beispielnummern), Mastercard und American Express
      "4111111111111111",
      "4012888888881881",
      "4222222222222",
      "5555555555554444",
      "5105105105105100",
      "5111111111111118",
      "2221000000000009",
      "2720990000000007",
      "378282246310005",
      "371449635398431",
   })
   void kreditkarteGueltig(String text) {
      assertTrue(NummernPruefung.istGueltigeKreditkartennummer(text), "erwartet gültig: " + text);
   }

   @ParameterizedTest(name = "{0}")
   @ValueSource(strings = {
      // Prüfziffer verstellt
      "4111111111111112",
      "378282246310006",
      // Bereich oder Länge passt nicht (Diners Club, Discover und 19-stellige Nummern sind bei
      // CreditCardValidator(7L) nicht dabei)
      "3111111111111111",
      "3000000000000004",
      "6011111111111117",
      "41111111111111111",
      "41111111111111",
      // bei lauter Nullen ist die Quersumme 0 – das lehnt auch das Vorbild ab
      "0000000000000000",
      "",
      " ",
      // Trennzeichen werden nicht entfernt, abgedeckte Nummern sind nie gültig
      "4111 1111 1111 1111",
      "4111-1111-1111-1111",
      "4111****1111",
      "****11111111",
   })
   void kreditkarteUngueltig(String text) {
      assertFalse(NummernPruefung.istGueltigeKreditkartennummer(text), "erwartet ungültig: " + text);
   }

   @Test
   void kreditkarteOhneText() {
      assertFalse(NummernPruefung.istGueltigeKreditkartennummer(null));
   }

   @ParameterizedTest(name = "[{0}]")
   @CsvSource({
      "'1234567812345670', true",
      "'79927398713', true",
      "'4111111111111111', true",
      "18, true",
      "'1234567812345678', false",
      "'178937299741046', false",
      "12x, false",
      "'', false",
      // eine Quersumme von 0 (also lauter Nullen) gilt wie beim Vorbild als ungültig
      "0, false",
      "'000000', false",
   })
   void luhnPruefziffer(String text, boolean erwartet) {
      assertEquals(erwartet, NummernPruefung.hatLuhnPruefziffer(text), "Ergebnis für [" + text + "]");
   }
}
