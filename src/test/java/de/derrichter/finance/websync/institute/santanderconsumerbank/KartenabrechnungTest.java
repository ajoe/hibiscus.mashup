/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für die anonyme Beschreibung einer Kartenabrechnung. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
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
}
