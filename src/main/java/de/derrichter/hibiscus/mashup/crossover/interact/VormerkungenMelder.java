/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Meldet vorgemerkte Umsätze, die nicht in Hibiscus gespeichert werden, an andere Plugins. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.messaging.QueryMessage;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.rmi.RemoteException;
import java.util.List;
import java.util.Map;

/**
 * Vorgemerkte Umsätze werden nicht als Umsatz gespeichert, weil sie sonst in Dublettenprüfung und Saldo
 * eingingen. Ist die Option am Konto eingeschaltet, gehen sie stattdessen als {@link QueryMessage} an die
 * Queue {@link #QUEUE}: Name = ID des Kontos, Daten = Liste mit den Schlüsseln datum (JJJJ-MM-TT), betrag
 * (mit Punkt), zweck, art und inhaber. Jede Meldung ist der vollständige aktuelle Stand, auch die leere.
 */
public final class VormerkungenMelder {
   public static final String QUEUE = "hibiscus.mashup.umsatz.vorgemerkt";
   /** Sync-Option am Konto, Standard: aus. */
   public static final String OPTION = "Vorgemerkte Umsätze an andere Plugins melden";

   private VormerkungenMelder() {
   }

   public static boolean isAktiv(Konto konto) throws RemoteException {
      return Boolean.parseBoolean(konto.getMeta(OPTION, "false"));
   }

   /** Ohne Liste (Option aus) passiert nichts. Fehler beim Empfänger stören den Abruf nicht. */
   public static void melde(Konto konto, List<Map<String, String>> vormerkungen) {
      if (vormerkungen == null) {
         return;
      }

      try {
         Application.getMessagingFactory().getMessagingQueue(QUEUE).sendSyncMessage(new QueryMessage(konto.getID(), vormerkungen));
      } catch (Exception e) { // NOPMD - ein Fehler beim Empfänger, einem fremden Plugin, darf den Abruf nicht stören
         Logger.warn("Vorgemerkte Umsätze konnten nicht gemeldet werden: " + e.getClass().getSimpleName());
      }
   }
}
