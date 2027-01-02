/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest das erste Arbeitsblatt eines Excel-Kontoauszugs (.xlsx) in dasselbe
 * strichpunkt-getrennte Textformat, das die Institute weiterverarbeiten. Der Ablauf war dreimal
 * gleich in Barclays (WebPull_Kk, ohne shrinkString), Bank of Scotland (WebPull, mit
 * shrinkString) und SeleniumUtils.downloadStatementAndConvert (mit shrinkString, von
 * Akbank benutzt) enthalten und liegt hier zentral, damit ein Austausch des Excel-Lesers nur eine
 * Stelle angeht. Seit 1.0.25 liest nur noch XlsxTextLeser, das alte Format .xls entfällt. Ausgabe
 * unverändert: Blatt 1, jede vorhandene Zelle in Spaltenreihenfolge, der Zellwert wie bei
 * Cell.toString() von Apache POI, die Felder durch ";" getrennt und je Zeile ein Umbruch.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ExcelTextUtils {

   /**
    * Liest das erste Arbeitsblatt und gibt den Text zurück, den die Institute parsen: je Zeile eine
    * Zeile Text, je gefundener Zelle ihr Text gefolgt von einem Semikolon, am Zeilenende ein Umbruch.
    *
    * @param datei
    *           die heruntergeladene Auswertung (.xlsx)
    * @param mitShrinkString
    *           true: Leerlauffolgen und Tabulatoren in einer Zelle werden auf ein Leerzeichen
    *           zusammengezogen (Bank of Scotland, Akbank); false: der Zelltext bleibt unverändert
    *           (Barclays-Kreditkarte)
    * @return der Text des ersten Arbeitsblatts
    * @throws IOException
    *            bei einer unlesbaren oder beschädigten Datei
    */
   public static String getSheetAsText(File datei, boolean mitShrinkString) throws IOException {
      StringBuilder doctext = new StringBuilder();
      for (List<String> zeile : XlsxTextLeser.getZellen(datei)) {
         for (String text : zeile) {
            doctext.append(mitShrinkString ? StringCharUtils.shrinkString(text) : text).append(";");
         }
         doctext.append("\n");
      }
      return doctext.toString();
   }

   /**
    * Liest das erste Arbeitsblatt Zelle für Zelle, ohne den Umweg über strichpunkt-getrennten Text. Zellen,
    * die selbst ein Semikolon, Anführungszeichen, einen Backslash oder Umbruch enthalten, bleiben so eine
    * Spalte. Am Zeilenende steht wie beim Zerlegen von {@link #getSheetAsText} eine leere Spalte.
    */
   public static String[][] getSheetAsMatrix(File datei) throws IOException {
      List<List<String>> zellen = XlsxTextLeser.getZellen(datei);
      String[][] matrix = new String[zellen.size()][];
      for (int i = 0; i < matrix.length; i++) {
         List<String> zeile = new ArrayList<>(zellen.get(i));
         zeile.add("");
         matrix[i] = zeile.toArray(new String[0]);
      }
      return matrix;
   }
}
