/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für IbanTeile (iban-commons statt OBanToo, Issue #14).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.speedbanking.iban.Iban;
import de.speedbanking.iban.InvalidIbanException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Die erwarteten Werte stammen aus OBanToo 2.1.12 (bisherige Bibliothek), damit sich für deutsche und die
 * übrigen bisher richtig zerlegten IBANs nichts ändert. Beispiel-IBANs aus öffentlichen Dokumentationen.
 */
class IbanTeileTest {

   @ParameterizedTest(name = "{0} -> BLZ {1}, Konto {2}")
   @CsvSource({
      "DE89370400440532013000, 37040044, 532013000",
      "DE02120300000000202051, 12030000, 202051",
      "DE91100000000123456789, 10000000, 123456789",
      "AT611904300234573201, 19043, 234573201",
      "NL91ABNA0417164300, ABNA, 417164300",
      "CH9300762011623852957, 00762, 11623852957",
      "LU280019400644750000, 001, 9400644750000",
   })
   void wieBisherMitOBanToo(String text, String blz, String konto) throws Exception {
      Iban iban = Iban.of(text);
      assertTrue(IbanTeile.hatBankUndKonto(iban));
      assertEquals(blz, IbanTeile.blz(iban));
      assertEquals(konto, IbanTeile.konto(iban));
   }

   @Test
   void frankreichJetztRichtig() throws Exception {
      // OBanToo lieferte hier Kontonummer "1005" (falsch); iban-commons trennt Bank, Filiale, Konto, Prüfziffer
      Iban iban = Iban.of("FR1420041010050500013M02606");
      assertEquals("20041", IbanTeile.blz(iban));
      assertEquals("500013M026", IbanTeile.konto(iban));
   }

   @Test
   void kontoNurNullenBleibtNull() throws Exception {
      Iban iban = Iban.of("DE77100000000000000000");
      assertEquals("0", IbanTeile.konto(iban));
   }

   @Test
   void falschePruefzifferWirftAusnahme() {
      assertThrows(InvalidIbanException.class, () -> Iban.of("DE00370400440532013000"));
   }

   @Test
   void unbekanntesLandWirftAusnahme() {
      assertThrows(InvalidIbanException.class, () -> Iban.of("XX89370400440532013000"));
   }

   @Test
   void ohneIbanKeineTeile() {
      assertFalse(IbanTeile.hatBankUndKonto(null));
   }
}
