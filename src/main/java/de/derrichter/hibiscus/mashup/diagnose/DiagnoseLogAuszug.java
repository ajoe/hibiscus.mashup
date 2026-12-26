/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: sucht die Warnungen und Fehler des Plugins aus jameica.log für den Diagnose-Bericht.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und
 * URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liest aus den Zeilen von {@code jameica.log} die Warnungen und Fehler, die aus dem Plugin
 * ({@code de.derrichter.*}) stammen, samt gekürztem Stacktrace. Dazu gehören auch Einträge anderer
 * Herkunft, deren Stacktrace durch das Plugin läuft: Fehler beim Abruf meldet meist Hibiscus
 * ({@code de.willuhn.jameica.hbci.synchronize}).
 *
 * <p>Eine Log-Zeile von Jameica sieht so aus:
 * {@code [Wed Dec 16 12:51:36 CET 2026][ERROR][bg-task:Worker][de.derrichter.Klasse.methode] Text};
 * Zeilen ohne diesen Kopf (Stacktrace) gehören zum vorigen Eintrag.
 */
public final class DiagnoseLogAuszug {
   private static final Pattern KOPF = Pattern.compile("^\\[([^\\]]*)\\]\\[([A-Z]+)\\]\\[[^\\]]*\\]\\[([^\\]]*)\\]\\s?(.*)$");
   private static final Pattern STACK_ZEILE = Pattern.compile("^\\s+at\\s.*");
   private static final String PLUGIN_PAKET = "de.derrichter.";
   /** Harmlose Warnungen von Jameica bei jedem Speichern eines Passworts; sie verdrängten die eigentlichen Fehler (Issue #21). */
   private static final String WALLET_WARNUNG = "de.willuhn.jameica.security.WalletFormat.setXmlProperty";
   /** Höchstens so viele Stacktrace-Zeilen je Eintrag. */
   static final int MAX_STACK_ZEILEN = 12;

   private DiagnoseLogAuszug() {
   }

   /**
    * Ermittelt die letzten Warnungen und Fehler des Plugins.
    *
    * @param zeilen alle Zeilen des Logs, älteste zuerst
    * @param maxEintraege höchstens so viele Einträge (die neuesten)
    * @return die Einträge, jeder als ein oder mehrere Zeilen, älteste zuerst; nie {@code null}
    */
   public static List<String> auszug(List<String> zeilen, int maxEintraege) {
      List<List<String>> eintraege = new ArrayList<>();
      List<String> aktuell = null;
      boolean ausPlugin = false;
      int ausgelassen = 0;
      boolean letzteWarKeinFrame = false;

      for (String zeile : zeilen) {
         Matcher kopf = KOPF.matcher(zeile);
         if (kopf.matches()) {
            abschliessen(eintraege, aktuell, ausPlugin, ausgelassen);
            aktuell = null;
            String stufe = kopf.group(2);
            boolean harmlos = kopf.group(3).equals(WALLET_WARNUNG);
            if (!harmlos && ("WARN".equals(stufe) || "ERROR".equals(stufe) || "FATAL".equals(stufe))) {
               aktuell = new ArrayList<>();
               aktuell.add("[" + kopf.group(1) + "][" + stufe + "][" + kopf.group(3) + "] " + kopf.group(4));
               ausPlugin = kopf.group(3).startsWith(PLUGIN_PAKET);
            }

            ausgelassen = 0;
            letzteWarKeinFrame = true;
         } else if (aktuell != null && !zeile.isBlank()) {
            boolean frame = STACK_ZEILE.matcher(zeile).matches();
            ausPlugin |= frame && zeile.contains(PLUGIN_PAKET);
            // behalten: Ausnahmen und „Caused by“, Frames des Plugins und jeweils der erste Frame danach
            boolean behalten = !frame || zeile.contains(PLUGIN_PAKET) || letzteWarKeinFrame;
            if (behalten && aktuell.size() <= MAX_STACK_ZEILEN) {
               aktuell.add(zeile.stripTrailing());
            } else {
               ausgelassen++;
            }

            letzteWarKeinFrame = !frame;
         }
      }

      abschliessen(eintraege, aktuell, ausPlugin, ausgelassen);
      List<String> ergebnis = new ArrayList<>();
      for (List<String> eintrag : eintraege.subList(Math.max(0, eintraege.size() - maxEintraege), eintraege.size())) {
         ergebnis.add(String.join("\n", eintrag));
      }

      return Collections.unmodifiableList(ergebnis);
   }

   /** Übernimmt den Eintrag, wenn er aus dem Plugin stammt oder sein Stacktrace durch das Plugin läuft. */
   private static void abschliessen(List<List<String>> eintraege, List<String> eintrag, boolean ausPlugin, int ausgelassen) {
      if (eintrag == null || !ausPlugin) {
         return;
      }

      if (ausgelassen > 0) {
         eintrag.add("\t… " + ausgelassen + (ausgelassen == 1 ? " weitere Zeile" : " weitere Zeilen"));
      }

      eintraege.add(eintrag);
   }
}
