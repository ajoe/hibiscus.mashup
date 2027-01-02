/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.22): Name des Instituts im Schlüssel der gespeicherten Passwörter.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import java.util.Locale;
import java.util.Map;

/**
 * Passwörter stehen im Wallet unter {@code mashup.<Kurzname>.<Hash>}. Bekommt ein Institut einen neuen Kurznamen, muss
 * sein alter hier stehen, sonst findet das Plugin gespeicherte Passwörter nicht mehr und kann sie auch nicht löschen.
 */
final class PasswortSchluessel {
   private static final Map<String, String> FRUEHERE_NAMEN = Map.of(
      "ayvensbank", "leaseplanbank",
      "raisin", "weltsparen",
      "easybank", "barclays",
      "nexentbank", "crediteuropebank",
      "openbank", "santander" // Fork 1.0.28: neuer Kurzname, alter Schlüssel bleibt
   );

   private PasswortSchluessel() {
   }

   static String name(String kurzname) {
      String klein = kurzname.toLowerCase(Locale.ROOT);
      return FRUEHERE_NAMEN.getOrDefault(klein, klein);
   }
}
