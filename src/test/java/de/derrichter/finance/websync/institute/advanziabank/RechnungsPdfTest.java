/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Lesen der PDF-Rechnungen der Advanzia-Kreditkarten (erfundene Daten). Nutzung, Veränderung
 * und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import de.derrichter.finance.websync.institute.advanziabank.RechnungsPdf.Rechnung;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Texte wie von PDFBox mit „;“ als Worttrenner und nach Position sortiert, aus Rechnungen dreier Fassungen. */
class RechnungsPdfTest {
   private static final String NEU = """
      Rechnung Beispielkarte Mastercard Gold (Kreditkartennummer:
      ************0000)
      Abrechnung vom 04.11.2026;bis 03.12.2026;Rechnung vom 03.12.2026
      Datum;Beschreibung;Ort;Betrag EUR
      ALTER SALDO;120,00
      08.11.2026;BEISPIEL CLOUD - USD 11,45 (KURS 1,1127);MUSTERSTADT;10,29
      12.11.2026;ZAHLUNG PER LASTSCHRIFT;-120,00
      17.11.2026;Musterbaecker;Beispielstadt;1.003,40
      20.11.2026;REISE JAPAN - JPY 1.235 (KURS 160,5);TOKIO;7,69
      21.11.2026;SPEICHER - EU1 - USD 0,90 (KURS 1,0588);ATLANTA;0,85
      03.12.2026;NEUER SALDO;1.022,23
      Lastschrifteinzugsbetrag;1.022,23
      Kreditlimit;Verfügbar;Saldo;Lastschrifteinzugsbetrag;Fälligkeit
      1.000,00 EUR;1,00 EUR;1.022,23 EUR;1.022,23 EUR;14.12.2026
      """;

   @Test
   void liestUmsaetzeMitEuroBetragUndFremdwaehrungImKommentar() throws Exception {
      Rechnung rechnung = RechnungsPdf.lies(NEU);
      assertEquals(LocalDate.of(2026, 12, 3), rechnung.datum());
      assertEquals(
         List.of(
            new Umsatz(LocalDate.of(2026, 11, 8), -10.29, "BEISPIEL CLOUD", "Betrag Fremdwährung: -11,45 USD\nWechselkurs: 1,1127\nOrt: MUSTERSTADT"),
            new Umsatz(LocalDate.of(2026, 11, 12), 120.0, "ZAHLUNG PER LASTSCHRIFT", ""),
            new Umsatz(LocalDate.of(2026, 11, 17), -1003.40, "Musterbaecker", "Ort: Beispielstadt"),
            new Umsatz(LocalDate.of(2026, 11, 20), -7.69, "REISE JAPAN", "Betrag Fremdwährung: -1.235 JPY\nWechselkurs: 160,5\nOrt: TOKIO"),
            new Umsatz(LocalDate.of(2026, 11, 21), -0.85, "SPEICHER - EU1", "Betrag Fremdwährung: -0,90 USD\nWechselkurs: 1,0588\nOrt: ATLANTA")
         ),
         rechnung.umsaetze()
      );
   }

   @Test
   void kopfzeileMitGetrenntenFeldernUndUmsatzVorDemZeitraum() throws Exception {
      Rechnung rechnung = RechnungsPdf.lies("""
         Abrechnung vom;04.12.2024;bis;03.01.2025;Rechnung vom;03.01.2025
         Datum;Beschreibung;Ort;Betrag EUR
         ALTER SALDO;50,00
         03.12.2024;IMBISS MUSTER;Beispieldorf;5,50
         12.12.2024;Zahlung per Lastschrift;-50,00
         03.01.2025;NEUER SALDO;5,50
         """);
      assertEquals(LocalDate.of(2025, 1, 3), rechnung.datum());
      assertEquals(List.of(LocalDate.of(2024, 12, 3), LocalDate.of(2024, 12, 12)), rechnung.umsaetze().stream().map(Umsatz::datum).toList());
   }

   @Test
   void alteRechnungOhneZeitraumUndMitMindestbetrag() throws Exception {
      Rechnung rechnung = RechnungsPdf.lies("""
         Kreditkartennummer:;************0000;Rechnung vom;03.02.2021
         Datum;Beschreibung;Ort;Betrag EUR
         ALTER SALDO;10,00
         06.01.2021;PAYPAL *BEISPIEL;35310000000;4,27
         07.01.2021;EINZAHLUNG;-10,00
         03.02.2021;NEUER SALDO;4,27
         Mindestbetrag fällig am;22.02.2021;30,00
         Kreditlimit;Verfügbar;Saldo;Mindestbetrag;Fällig am
         Fällig am: 22.02.2021
         """);
      assertEquals(LocalDate.of(2021, 2, 3), rechnung.datum());
      assertEquals(
         List.of(
            new Umsatz(LocalDate.of(2021, 1, 6), -4.27, "PAYPAL *BEISPIEL", "Ort: 35310000000"),
            new Umsatz(LocalDate.of(2021, 1, 7), 10.0, "EINZAHLUNG", "")
         ),
         rechnung.umsaetze()
      );
   }

   @Test
   void saldoDecktFehlendeUmsaetzeAuf() throws Exception {
      assertTrue(RechnungsPdf.lies(NEU).saldoStimmt());
      assertFalse(RechnungsPdf.lies(NEU.replace("17.11.2026;Musterbaecker;Beispielstadt;1.003,40\n", "17.11.2026;Musterbaecker\nBeispielstadt;1.003,40\n")).saldoStimmt(),
         "eine umbrochene Zeile wird nicht gelesen");
      assertTrue(RechnungsPdf.lies(NEU.replace("ALTER SALDO;120,00\n", "")).saldoStimmt(), "ohne Saldozeile keine Gegenprobe");
   }

   @Test
   void ohneRechnungsdatumOderMitUnlesbaremBetragAbbrechen() {
      assertThrows(Exception.class, () -> RechnungsPdf.lies("Datum;Beschreibung;Ort;Betrag EUR\n08.11.2026;Shop;Ort;1,00\n"));
      assertThrows(Exception.class, () -> RechnungsPdf.lies("Rechnung vom 03.12.2026\nDatum;Beschreibung;Ort;Betrag EUR\n08.11.2026;Shop;Ort;1.00 CHF\n"));
      assertThrows(Exception.class, () -> RechnungsPdf.lies("Rechnung vom 03.12.2026\nKreditlimit;Verfügbar\n"), "ohne Umsatztabelle");
   }
}
