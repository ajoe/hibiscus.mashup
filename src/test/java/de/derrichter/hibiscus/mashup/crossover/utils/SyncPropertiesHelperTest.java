/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.25): Test der Infozeile mit dem Ablagepfad des Support-Pakets. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.derrichter.finance.websync.utils.FileSysUtils;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SyncPropertiesHelperTest {
   private static final String SUPPORT_PACK = "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)";
   private static final String SUPPORT_PACK_WITH_LABEL =
      "Erstelle ein Support-Paket bei einem Websync-Fehler|Nur im Falle eines Websync-Fehler automatisch ein Support-Paket an Daten hier erstellen: Ablagepfad: "
         + FileSysUtils.getUsersDesktop() + " (true/false)";

   @Test
   void ablagepfadStehtDirektHinterDemSupportPackSchalter() {
      List<String> original = new ArrayList<>(List.of("Erste Option", SUPPORT_PACK, "Letzte Option"));
      List<String> result = SyncPropertiesHelper.addSupportPackPath(original, true);

      assertEquals(
         List.of("Erste Option", SUPPORT_PACK_WITH_LABEL, "Letzte Option"),
         result
      );
      assertEquals(List.of("Erste Option", SUPPORT_PACK, "Letzte Option"), original);
   }

   @Test
   void ohneSupportPackSchalterBleibtDieListeUnveraendert() {
      List<String> properties = List.of("Erste Option", "Letzte Option");
      assertEquals(properties, SyncPropertiesHelper.addSupportPackPath(properties, true));
   }

   // Fork 1.0.28: Erwartung aus der tatsächlichen Erkennung ableiten statt „offizielles Hibiscus“ vorauszusetzen –
   // lokal gebaute Hibiscus-Nightlies kennen DATAKEY_WRAPPED_LABEL, die offiziellen Pakete nicht.
   @Test
   void einparametrigeVarianteFolgtDerAnzeigenamenErkennung() {
      List<String> properties = List.of("Erste Option", SUPPORT_PACK);
      boolean mitAnzeigename = SyncPropertiesHelper.dialogKenntAnzeigenamen();
      assertEquals(SyncPropertiesHelper.addSupportPackPath(properties, mitAnzeigename), SyncPropertiesHelper.addSupportPackPath(properties));
      if (!mitAnzeigename) {
         assertEquals(properties, SyncPropertiesHelper.addSupportPackPath(properties));
      }
   }

   @Test
   void ohneOptionenBleibtEsBeiNull() {
      assertNull(SyncPropertiesHelper.addSupportPackPath(null));
   }
}
