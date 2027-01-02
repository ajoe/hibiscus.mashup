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
package de.derrichter.hibiscus.mashup.utils;

public class SWTUtil extends de.willuhn.jameica.gui.util.SWTUtil {
   public static final int scaledPxWidthDPI(int px) {
      double osDPI = 96.0;
      if (System.getProperty("os.name").toLowerCase().contains("mac")) {
         osDPI = 72.0;
      }

      double screenDPI = getDPI();
      if (screenDPI == 72.0) {
         return px;
      }

      double scale = screenDPI / osDPI;
      return (int)Math.round(px * scale);
   }
}
