/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Hinweis im Konto-Assistenten bei Instituten, für die noch Daten der Nutzer fehlen. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.wizards;

import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.util.Map;

/** Ist ein Institut angepasst und bestätigt, entfällt nur sein Eintrag in {@link #ADRESSEN}. */
public final class DatenHinweis {
   /** Institut und Adresse seiner Anmeldeseite für den Rundgang. Seit 1.0.24 leer, Consors Finanz ist bestätigt. */
   private static final Map<Class<?>, String> ADRESSEN = Map.of();

   private DatenHinweis() {
   }

   /** Zweite Zeile unter dem Namen in der Bankliste, leer, wenn keine Daten fehlen. */
   public static String zusatz(Class<?> institut) {
      return ADRESSEN.containsKey(institut) ? "\n(ungetestet, bitte Daten übermitteln)" : "";
   }

   static String text(Class<?> institut) {
      String adresse = ADRESSEN.get(institut);
      return adresse == null
         ? ""
         : "Der Abruf für diese Bank ist noch mit keinem Konto getestet und klappt vermutlich nicht.\n\n"
            + "Damit er angepasst werden kann, müssen Sie Daten zu dieser Bank übermitteln, und zwar den Aufbau der Bankseiten:\n\n"
            + "1. Menü „Mashup“ → „Rundgang durch umgebaute Bankseiten…“ öffnen\n"
            + "2. als Adresse " + adresse + " eingeben und den Schritten folgen\n"
            + "3. den Bericht durchsehen und auf GitHub einstellen\n\n"
            + "Passwort und TAN liest das Plugin dabei nicht, Namen, Beträge und Nummern ersetzt es. Von selbst gesendet wird nichts.\n\n"
            + "Das Konto können Sie trotzdem schon anlegen.";
   }

   /** Zeigt den Hinweis, bevor das Konto angelegt wird. Ohne fehlende Daten passiert nichts. */
   static void zeige(Class<?> institut) {
      String text = text(institut);
      if (text.isEmpty()) {
         return;
      }
      try {
         Application.getCallback().notifyUser(text);
      } catch (OperationCanceledException abbruch) {
         throw abbruch;
      } catch (Exception fehler) { // NOPMD - notifyUser deklariert Exception; das Konto lässt sich auch ohne Hinweis anlegen
         Logger.error("Hinweis auf fehlende Daten nicht angezeigt", fehler);
      }
   }
}
