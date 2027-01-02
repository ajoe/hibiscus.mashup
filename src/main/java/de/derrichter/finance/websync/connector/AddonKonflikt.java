/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): erkennt, ob HtmlUnit aus einem früheren Add-on statt aus diesem Plugin geladen wird, und
 * erklärt die Folgen. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import java.security.CodeSource;
import org.htmlunit.Version;
import org.htmlunit.WebClient;

/**
 * Jameica lädt alle Plugins mit einem gemeinsamen Klassenlader. Ist das Add-on {@code hibiscus.scripting.htmlunit} installiert,
 * kann dessen älteres HtmlUnit vor dem mitgelieferten gefunden werden. Dann fehlen Methoden, und Bankseiten laufen nicht (Issue #40).
 */
public final class AddonKonflikt {
   private static final String ADDONS = "hibiscus.scripting.";

   private AddonKonflikt() {
   }

   /** Meldung eines gescheiterten Abrufs; eine fehlende Klasse oder Methode wird erklärt statt nur genannt. */
   public static String meldung(Throwable fehler) {
      return fehler instanceof LinkageError ? meldung(fehler.toString(), htmlUnitHinweis()) : fehler.getMessage();
   }

   static String meldung(String fehler, String hinweis) {
      return "Eine Programmbibliothek passt nicht zu Hibiscus.Mashup (" + fehler + "). "
         + (hinweis.isEmpty() ? "Vermutlich bringt ein anderes Plugin eine ältere Fassung mit." : hinweis);
   }

   /** Hinweis für den Nutzer oder leer, wenn HtmlUnit aus diesem Plugin kommt. */
   public static String htmlUnitHinweis() {
      CodeSource quelle = WebClient.class.getProtectionDomain().getCodeSource();
      return quelle == null ? "" : htmlUnitHinweis(String.valueOf(quelle.getLocation()), Version.getProductVersion());
   }

   static String htmlUnitHinweis(String ort, String version) {
      return ort.contains(ADDONS)
         ? "HtmlUnit " + version + " wird aus dem früheren Add-on hibiscus.scripting.htmlunit geladen statt aus Hibiscus.Mashup. Abrufe können "
            + "daran scheitern. Bitte deinstallieren Sie das Add-on unter Datei -> Einstellungen -> Plugins, wenn kein anderes Plugin es verlangt, "
            + "und starten Sie Jameica neu."
         : "";
   }
}
