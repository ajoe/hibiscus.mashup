/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): gibt Bestand und Aufträge eines Depots an hibiscus.depotviewer weiter. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.derrichter.finance.websync.utils.Wertpapiere;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.messaging.QueryMessage;
import de.willuhn.jameica.system.Application;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hibiscus selbst kennt keine Wertpapiere. Das Plugin hibiscus.depotviewer nimmt sie über zwei Nachrichten entgegen: Der Bestand ersetzt den
 * vorherigen vollständig, Aufträge erkennt es an ihrer Nummer wieder. Die Umsätze des Depot-Kontos legt es selbst an.
 */
public final class DepotMelder {
   private static final String PLUGIN = "hibiscus.depotviewer";
   private static final String EURO = "EUR";

   private DepotMelder() {
   }

   public static boolean istInstalliert() {
      return Application.getPluginLoader().getManifestByName(PLUGIN) != null;
   }

   public static void melde(Konto konto, List<Wertpapiere.Auftrag> auftraege, List<Wertpapiere.Position> positionen) throws Exception {
      if (!auftraege.isEmpty()) {
         sende("depotviewer.transaction", Map.of("konto", konto, "transactions", auftraege(konto, auftraege)));
      }
      sende("depotviewer.portfolio", Map.of("konto", konto, "portfolio", bestand(konto, positionen)));
   }

   private static void sende(String empfaenger, Map<String, Object> daten) throws Exception {
      Application.getMessagingFactory().getMessagingQueue(empfaenger).sendSyncMessage(new QueryMessage(daten));
   }

   /** Älteste zuerst, damit der Bestand nie unter null fällt. */
   static ArrayList<Map<String, Object>> auftraege(Konto konto, List<Wertpapiere.Auftrag> auftraege) {
      ArrayList<Map<String, Object>> liste = new ArrayList<>();
      for (Wertpapiere.Auftrag auftrag : auftraege) {
         Map<String, Object> eintrag = wertpapier(konto, auftrag.isin(), auftrag.name());
         eintrag.put("aktion", auftrag.aktion());
         eintrag.put("anzahl", auftrag.anzahl());
         eintrag.put("kurs", auftrag.kurs());
         eintrag.put("kursw", EURO);
         eintrag.put("kosten", auftrag.betrag());
         eintrag.put("kostenw", EURO);
         eintrag.put("datetime", zeit(auftrag.zeitpunkt()));
         eintrag.put("orderid", auftrag.kennung());
         eintrag.put("gebuehren", auftrag.gebuehren());
         eintrag.put("gebuehrenw", EURO);
         eintrag.put("steuern", auftrag.steuern());
         eintrag.put("steuernw", EURO);
         liste.add(0, eintrag);
      }
      return liste;
   }

   static ArrayList<Map<String, Object>> bestand(Konto konto, List<Wertpapiere.Position> positionen) {
      ArrayList<Map<String, Object>> liste = new ArrayList<>();
      for (Wertpapiere.Position position : positionen) {
         Map<String, Object> eintrag = wertpapier(konto, position.isin(), position.name());
         eintrag.put("anzahl", position.anzahl());
         eintrag.put("kurs", position.kurs());
         eintrag.put("kursw", EURO);
         eintrag.put("wert", position.wert());
         eintrag.put("wertw", EURO);
         eintrag.put("datum", zeit(Instant.now()));
         eintrag.put("bewertungszeitpunkt", zeit(position.zeitpunkt()));
         liste.add(eintrag);
      }
      return liste;
   }

   private static Map<String, Object> wertpapier(Konto konto, String isin, String name) {
      Map<String, Object> eintrag = new HashMap<>();
      eintrag.put("konto", konto);
      eintrag.put("wkn", ""); // die Banken nennen nur die ISIN
      eintrag.put("isin", isin);
      eintrag.put("name", name);
      return eintrag;
   }

   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // hibiscus.depotviewer erwartet java.util.Date
   private static Date zeit(Instant zeitpunkt) {
      return Date.from(zeitpunkt);
   }
}
