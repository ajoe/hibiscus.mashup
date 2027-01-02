/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.utils;

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.willuhn.jameica.hbci.gui.dialogs.SynchronizeOptionsDialog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SyncPropertiesHelper {
   private static final String SUPPORT_PACK_META_KEY = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   private static final String SUPPORT_PACK_PROPERTY = SUPPORT_PACK_META_KEY + " (true/false)";
   private static final String SUPPORT_PACK_LABEL_PREFIX =
      "Nur im Falle eines Websync-Fehler automatisch ein Support-Paket an Daten hier erstellen: ";

   public static List<String> insertProperties() {
      return new ArrayList<>();
   }

   // Fork 1.0.25: Ablagepfad als nicht speicherbarer Bestandteil des Support-Paket-Anzeigenamens
   public static List<String> addSupportPackPath(List<String> properties) {
      return addSupportPackPath(properties, dialogKenntAnzeigenamen());
   }

   /** Das offizielle Hibiscus speichert den ganzen Text als Schlüssel; der Schalter wäre dann wirkungslos. */
   // Fork 1.0.28: package-private statt private, damit der Test die Erkennung gegen das tatsächlich gebaute Hibiscus prüfen kann
   static boolean dialogKenntAnzeigenamen() {
      try {
         return Arrays.stream(SynchronizeOptionsDialog.class.getDeclaredFields()).anyMatch(feld -> "DATAKEY_WRAPPED_LABEL".equals(feld.getName()));
      } catch (LinkageError nichtLesbar) {
         return false;
      }
   }

   static List<String> addSupportPackPath(List<String> properties, boolean mitAnzeigename) {
      if (properties == null || !mitAnzeigename) {
         return properties;
      }

      List<String> result = new ArrayList<>(properties);
      int supportPack = result.indexOf(SUPPORT_PACK_PROPERTY);
      if (supportPack >= 0) {
         // Der Hibiscus-Dialog verwendet den Text nach "|" nur als Anzeigename.
         // Der Ablagepfad folgt direkt auf "erstellen:" und wird nicht als Meta-Schluessel gespeichert.
         String label = SUPPORT_PACK_LABEL_PREFIX + "Ablagepfad: " + FileSysUtils.getUsersDesktop();
         result.set(supportPack, SUPPORT_PACK_META_KEY + "|" + label + " (true/false)");
      }
      return result;
   }
}
