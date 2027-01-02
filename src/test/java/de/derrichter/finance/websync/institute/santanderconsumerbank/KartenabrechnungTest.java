/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die anonyme Beschreibung einer Kartenabrechnung. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KartenabrechnungTest {
   @TempDir
   Path ordner;

   private File pdf(String... zeilen) throws Exception {
      File datei = ordner.resolve("abrechnung.pdf").toFile();
      try (PDDocument neu = new PDDocument()) {
         PDPage seite = new PDPage();
         neu.addPage(seite);
         try (PDPageContentStream inhalt = new PDPageContentStream(neu, seite)) {
            for (int i = 0; i < zeilen.length; i++) {
               inhalt.beginText();
               inhalt.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
               inhalt.newLineAtOffset(50, 700 - 20 * i);
               inhalt.showText(zeilen[i]);
               inhalt.endText();
            }
         }
         neu.save(datei);
      }
      return datei;
   }

   @Test
   void aufbauOhnePersoenlicheDaten() {
      String text = """
         Erika Müller-Beispiel
         Beispielweg 12a, 12345 Musterstadt
         Kartennummer 4111 11XX XXXX 1111 IBAN DE02120300000000202051
         Rechnungsdatum 24.11.2026
         SALDOVORTRAG 1.234,56 S
         2510 BÄCKEREI O'BEISPIEL & CO. MUSTERSTADT 2710 12,34

         2610 TANKSTELLE 24 NIRGENDWO 2810 -5,00
         2610 KIOSK 24 NIRGENDWO 2910 -15,00
         2910 SHOP LONDON GBP 10,00 0,87654 3010 11,41 H
         """;

      assertEquals(
         "X | X ##X, ##### X | Kartennummer #### ##X #### X##### | Rechnungsdatum ##.##.#### | SALDOVORTRAG #,## S"
            + " | #### X #### #,## | (2x) #### X ## X #### -#,## | #### X #,## #,##### #### #,## H",
         Kartenabrechnung.aufbau(text)
      );
   }

   @Test
   void unbekannteZeichenUndSehrLangeTexte() {
      assertEquals("? #,## €", Kartenabrechnung.aufbau("\uE001 9,99 €"));
      String lang = Kartenabrechnung.aufbau("Seite 1\nName\n".repeat(2000));
      assertTrue(lang.length() < 6100 && lang.endsWith(" …"), lang.length() + " Zeichen");
   }

   @Test
   void liestPdfUndRaeumtAuf() throws Exception {
      File datei = pdf("Kartenabrechnung", "2510 KIOSK 1,50", "2610 SHOP 2,50");
      PDDocument abrechnung = Loader.loadPDF(datei);

      assertEquals("1 Seiten: Kartenabrechnung | (2x) #### X #,##", Kartenabrechnung.aufbau(abrechnung));

      Kartenabrechnung.raeumeAuf(abrechnung, datei);
      assertFalse(Files.exists(datei.toPath()));
      Kartenabrechnung.raeumeAuf(null, null);
   }

   @Test
   void pdfOhneText() throws Exception {
      try (PDDocument abrechnung = Loader.loadPDF(pdf())) {
         assertEquals("1 Seiten: kein Text enthalten", Kartenabrechnung.aufbau(abrechnung));
      }
   }

   private static final LocalDate RECHNUNG = LocalDate.of(2027, 1, 23);
   private static final String ABRECHNUNG = """
      Neuer Saldo EUR 100,0 0 H
      SALDOVORTRAG 80,00 H
      2212 BÄCKEREI BEISPIEL MUSTERSTADT 2312 1.012,34
      2412 1001 KARTEN MUSTERSTADT 2712 20,00
      ZWISCHENSUMME 952,34
      Seite 2
      S A L D O Ü B E R T R A G 952,34
      0201 SHOP; LONDON GBP 10,00 0,87654 0401 11,41
      0501 Ihr Einkaufsrabatt 0501 1.065,25 H
      FINANZIERUNGSGEBÜHR 1,50
      NEUER SALDO IN EURO 100,00 H
      1234 Fußzeile 1234 9,99
      """;

   private static BekannterUmsatz bekannt(LocalDate tag, String betrag) {
      return new BekannterUmsatz(tag, tag, new BigDecimal(betrag));
   }

   @Test
   void liestUmsaetzeBisZumNeuenSaldo() {
      List<String> zeilen = Kartenabrechnung.lies(ABRECHNUNG, RECHNUNG).stream().map(umsatz -> umsatz.alsZeile(false)).toList();
      assertEquals(
         List.of(
            "23.12.2026;22.12.2026;-1012,34;;BÄCKEREI BEISPIEL MUSTERSTADT;;EUR;;Kauf EURO\n",
            "27.12.2026;24.12.2026;-20,00;;1001 KARTEN MUSTERSTADT;;EUR;;Kauf EURO\n",
            "04.01.2027;02.01.2027;-11,41;;SHOP, LONDON;10,00;GBP;0,87654;Kauf Fremdwährung\n",
            "05.01.2027;05.01.2027;1065,25;;Ihr Einkaufsrabatt;;EUR;;Gutschrift/Einzahlung/Zahlung Lastschrift\n",
            "23.01.2027;23.01.2027;-1,50;;Finanzierungsgebühr;;EUR;;Zinsen/Finanzierungsgebühr\n"
         ),
         zeilen
      );
   }

   @Test
   void falscheSummeUndFehlendeZeilenBrechenOhneDatenAb() {
      for (String text : List.of(ABRECHNUNG.replace("2712 20,00", "2712 20,01"), ABRECHNUNG.replace("2212 B", "9912 B"), "Beispielname 5,00", "SALDOVORTRAG 1,00")) {
         String meldung = assertThrows(IllegalStateException.class, () -> Kartenabrechnung.lies(text, RECHNUNG)).getMessage();
         assertFalse(meldung.contains("BÄCKEREI") || meldung.contains(",") || meldung.contains("Beispielname"), meldung);
      }
   }

   @Test
   void bekannteUmsaetzeZaehlenNurEinmal() {
      List<Kartenabrechnung.Umsatz> gelesen = Kartenabrechnung.lies("""
         SALDOVORTRAG 0,00
         2212 KIOSK 2412 5,00
         2212 KIOSK 2412 5,00
         2212 SHOP 2312 7,00
         2012 SHOP 2112 7,00
         NEUER SALDO IN EURO 24,00
         """, RECHNUNG);
      LocalDate tag = LocalDate.of(2026, 12, 22);

      // ein Kauf auf der Kartenseite: der zweite gleiche bleibt
      assertEquals(3, Kartenabrechnung.ohneKartenseite(gelesen, List.of(bekannt(tag, "-5.0"))).size());
      // gleicher Betrag, anderer Tag
      List<Kartenabrechnung.Umsatz> rest = Kartenabrechnung.ohneKartenseite(gelesen, List.of(bekannt(tag, "-7.00")));
      assertEquals(LocalDate.of(2026, 12, 21), rest.get(2).datum());
      assertEquals(gelesen, Kartenabrechnung.ohneKartenseite(gelesen, List.of(bekannt(tag, "7.00"))));
      // zwei gespeicherte bleiben mit Kennzeichen in der Liste
      assertEquals(2, gespeicherte(gelesen, bekannt(tag, "-5.00"), bekannt(tag.plusDays(1), "-5.00")));
      assertEquals(0, gespeicherte(gelesen, bekannt(tag.minusDays(9), "-5.00")));
      // erneuter Abruf derselben Abrechnung
      assertEquals(4, gespeicherte(gelesen, gelesen.stream().map(u -> new BekannterUmsatz(u.datum(), u.valuta(), u.betrag())).toArray(BekannterUmsatz[]::new)));
   }

   private static long gespeicherte(List<Kartenabrechnung.Umsatz> gelesen, BekannterUmsatz... gespeichert) {
      List<String> zeilen = Kartenabrechnung.alsZeilen(gelesen, new ArrayList<>(List.of(gespeichert)));
      assertEquals(gelesen.size(), zeilen.size());
      return zeilen.stream().filter(zeile -> zeile.endsWith(";gespeichert\n")).count();
   }

   @Test
   void erkenntGespeicherteUmsaetzeDerKartenseite() {
      LocalDate kauf = LocalDate.of(2026, 12, 22);
      // aus einer Abrechnung gespeichert: anderer Text, anderes Buchungsdatum
      List<BekannterUmsatz> gespeichert = new ArrayList<>(List.of(new BekannterUmsatz(kauf.plusDays(1), kauf, new BigDecimal("-5.00"))));

      assertFalse(Kartenabrechnung.istGespeichert(bekannt(kauf, "-5.01"), gespeichert));
      assertFalse(Kartenabrechnung.istGespeichert(bekannt(kauf.minusDays(1), "-5"), gespeichert));
      assertTrue(Kartenabrechnung.istGespeichert(bekannt(kauf, "-5"), gespeichert));
      // ein zweiter gleicher Kauf ist neu
      assertFalse(Kartenabrechnung.istGespeichert(bekannt(kauf, "-5"), gespeichert));
   }

   @Test
   void schreibtNeuesteUmsaetzeZuerst() {
      List<String> zeilen = Kartenabrechnung.alsZeilen(Kartenabrechnung.lies(ABRECHNUNG, RECHNUNG), new ArrayList<>());

      assertEquals(5, zeilen.size());
      assertTrue(zeilen.get(0).startsWith("23.01.2027;"));
      assertTrue(zeilen.get(4).startsWith("23.12.2026;"));
      assertTrue(Kartenabrechnung.alsZeilen(List.of(), new ArrayList<>()).isEmpty());
   }

   @Test
   void liestUmsaetzeAusEinerPdf() throws Exception {
      try (PDDocument abrechnung = Loader.loadPDF(pdf("SALDOVORTRAG 1,00 H", "2212 SHOP 2312 2,50", "NEUER SALDO IN EURO 1,50"))) {
         assertEquals(new BigDecimal("-2.50"), Kartenabrechnung.lies(abrechnung, RECHNUNG).get(0).betrag());
      }
   }
}
