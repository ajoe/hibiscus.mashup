/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: passt bereits gespeicherte N26-Umsätze an die deutschen Buchungstypen an, damit
 * der nächste Abruf sie wiedererkennt. Nutzung, Veränderung und Weitergabe nur unentgeltlich und
 * nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.n26;

import de.derrichter.finance.websync.institute.n26.N26Buchungstyp;
import de.willuhn.datasource.db.AbstractDBObject;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.logging.Logger;
import java.util.Objects;

/**
 * Bis 1.0.3 wurden die englischen N26-Buchungstypen unverändert als Umsatzart und – bei leerer
 * Zahlungsreferenz – als Verwendungszweck gespeichert (z. B. „Presentment“). Ab 1.0.4 werden sie
 * übersetzt. Weil Hibiscus doppelte Umsätze über eine Prüfsumme erkennt, in die Art und
 * Verwendungszweck eingehen, und diese Prüfsumme beim Anlegen speichert, würden die schon
 * vorhandenen Umsätze beim nächsten Abruf nicht wiedererkannt und doppelt angelegt.
 *
 * <p>Diese Klasse setzt deshalb vor dem Abgleich Art, gegebenenfalls Verwendungszweck und die
 * gespeicherte Prüfsumme der vorhandenen Umsätze des Kontos auf die neuen Werte. Sie ist
 * idempotent: bereits angepasste Umsätze werden nicht mehr verändert.
 */
final class N26Altbuchungen {
   private static final String LOG_PREFIX = "[N26] ";

   private N26Altbuchungen() {
   }

   /**
    * @return Anzahl der angepassten Umsätze
    */
   static int anpassen(Konto konto) {
      int angepasst = 0;
      try {
         DBIterator<Umsatz> umsaetze = konto.getUmsaetze();
         while (umsaetze.hasNext()) {
            Umsatz umsatz = umsaetze.next();
            String alteArt = umsatz.getArt();
            String neueArt = N26Buchungstyp.deutsch(alteArt, umsatz.getBetrag());
            if (alteArt == null || Objects.equals(alteArt, neueArt)) {
               continue;
            }

            umsatz.setArt(neueArt);
            if (alteArt.equals(umsatz.getZweck())) {
               umsatz.setZweck(neueArt);
            }

            if (umsatz instanceof AbstractDBObject) {
               // Gespeicherte Prüfsumme verwerfen, aus den neuen Werten neu berechnen und speichern.
               AbstractDBObject dbObject = (AbstractDBObject)umsatz;
               dbObject.setAttribute("checksum", null);
               dbObject.setAttribute("checksum", Long.valueOf(umsatz.getChecksum()));
            }

            umsatz.store();
            angepasst++;
         }
      } catch (Exception error) {
         Logger.error(
            LOG_PREFIX + "Anpassung vorhandener Umsätze an die deutschen Buchungstypen nach " + angepasst
               + " Umsätzen abgebrochen; beim folgenden Abruf können Umsätze doppelt angelegt werden",
            error
         );
         return angepasst;
      }

      if (angepasst > 0) {
         Logger.info(LOG_PREFIX + angepasst + " vorhandene Umsätze an die deutschen Buchungstypen angepasst (z. B. Presentment -> Kartenzahlung)");
      }

      return angepasst;
   }
}
