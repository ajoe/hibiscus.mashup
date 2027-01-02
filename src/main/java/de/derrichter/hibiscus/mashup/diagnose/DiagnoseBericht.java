/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: setzt den Diagnose-Bericht für Fehlermeldungen (GitHub-Issue) zusammen. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import java.util.List;
import java.util.Map;

/**
 * Setzt den Text des Diagnose-Berichts zusammen. Die Angaben sammelt {@link DiagnoseSammler}; die
 * Log-Einträge kommen hier schon maskiert an ({@link DiagnoseMaskierung}).
 */
public final class DiagnoseBericht {
   /**
    * Hinweis, den die Sync-Jobs an jede Fehlermeldung hängen (ersetzt im Fork den Verweis auf das alte
    * Support-Forum und den Download auf derrichter.de). Seit 1.0.14 verweisen auch die Meldungen der
    * Institute über {@link de.derrichter.finance.websync.utils.EntwicklerHinweis} auf dieses Projekt.
    */
   public static final String HINWEIS_BEI_FEHLER =
      "\n\nTipp: Sollten Sie mit dieser Fehlermeldung nichts anfangen können, bitte helfen Sie uns:"
         + "\n- Installieren Sie die neueste Version von Hibiscus.Mashup: https://github.com/ajoe/hibiscus.mashup/releases"
         + "\n- Schauen Sie unter https://github.com/ajoe/hibiscus.mashup/issues, ob der Fehler schon bekannt ist."
         + "\n- Sonst melden Sie ihn mit dem Knopf „Problem melden…“ im Fenster zum Fehler"
         + " (auch später: Menü Mashup -> Diagnose-Bericht)."
         + "\nBitte keine Bildschirmfotos, Support-Pakete oder Protokolle mit Namen, IBAN oder Beträgen veröffentlichen."
         + " Vielen Dank!";

   private DiagnoseBericht() {
   }

   /**
    * Erzeugt den Bericht.
    *
    * @param erstellt Zeitpunkt der Erstellung (lesbar)
    * @param umgebung Bezeichnung → Wert (Versionen, Betriebssystem, Einstellungen), in dieser Reihenfolge
    * @param konten eine Zeile je Mashup-Konto (ohne Bezeichnung, Kontonummer, Inhaber)
    * @param fehlerstellen Beschreibungen der letzten fehlgeschlagenen Abrufe ({@link Fehlerstelle}), neueste zuerst
    * @param gelungeneAbrufe maskierte Schritte der letzten Abrufe ohne Fehler, ältester zuerst
    * @param logEintraege maskierte Warnungen und Fehler des Plugins, älteste zuerst
    * @return der Bericht als Text
    */
   public static String text(
      String erstellt, Map<String, String> umgebung, List<String> konten, List<String> fehlerstellen, List<String> gelungeneAbrufe, List<String> logEintraege
   ) {
      StringBuilder sb = new StringBuilder(4096);
      sb.append("Diagnose-Bericht Hibiscus.Mashup (erstellt ").append(erstellt).append(")\n")
         .append("Automatisch ersetzt: IBAN, E-Mail-Adressen, Beträge, Nummern ab 6 Ziffern, Benutzername, Kontoinhaber.\n")
         .append("Bitte vor dem Absenden durchsehen (z. B. andere Namen in Fehlermeldungen).\n");

      haengeUmgebungAn(sb, umgebung);

      sb.append("\n== Mashup-Konten (").append(konten.size()).append(")\n");
      if (konten.isEmpty()) {
         sb.append("keine\n");
      }

      for (String konto : konten) {
         sb.append(konto).append('\n');
      }

      for (String fehlerstelle : fehlerstellen) {
         sb.append("\n== Fehlgeschlagener Abruf\n").append(fehlerstelle).append('\n');
      }

      sb.append("\n== Letzte Abrufe ohne Fehlermeldung (").append(gelungeneAbrufe.size()).append(")\n");
      sb.append(gelungeneAbrufe.isEmpty() ? "keine im Log (Log-Level INFO nötig)" : String.join("\n\n", gelungeneAbrufe)).append('\n');

      sb.append("\n== Warnungen und Fehler des Plugins aus jameica.log (").append(logEintraege.size()).append(")\n");
      if (logEintraege.isEmpty()) {
         sb.append("keine\n");
      }

      for (String eintrag : logEintraege) {
         sb.append(eintrag).append('\n');
      }

      return sb.toString();
   }

   private static void haengeUmgebungAn(StringBuilder sb, Map<String, String> umgebung) {
      sb.append("\n== Umgebung\n");
      for (Map.Entry<String, String> eintrag : umgebung.entrySet()) {
         sb.append(eintrag.getKey()).append(": ").append(eintrag.getValue()).append('\n');
      }
   }

   /** Bericht zu einem Rundgang durch die Seiten einer Bank. */
   static String rundgang(String erstellt, Map<String, String> umgebung, String protokoll) {
      StringBuilder sb = new StringBuilder(protokoll.length() + 1024);
      sb.append("Rundgang Hibiscus.Mashup (erstellt ").append(erstellt).append(")\n")
         .append("Aufbau der Bankseiten ohne persönliche Inhalte: X = Wort, # = Zahl. Bitte vor dem Absenden durchsehen.\n");
      haengeUmgebungAn(sb, umgebung);
      return sb.append("\n== Rundgang\n").append(protokoll).append('\n').toString();
   }
}
