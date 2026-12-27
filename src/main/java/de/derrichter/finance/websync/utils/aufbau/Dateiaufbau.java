/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.19): beschreibt den Aufbau einer heruntergeladenen Datei oder einer JSON-Antwort ohne persönliche Inhalte.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import de.derrichter.finance.websync.utils.ExcelTextUtils;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.io.FilenameUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** CSV, Text, PDF und Excel zeilenweise wie {@link Anonym#text}; aus JSON bleiben die Namen der Felder und die Art der Werte. */
public final class Dateiaufbau {
   private static final int MAX_ZEILEN = 3000;
   private static final long MAX_BYTES = 20L * 1024 * 1024;
   private static final int MAX_VARIANTEN = 3;
   private static final int MAX_TIEFE = 12;

   private final Anonym anonym;

   public Dateiaufbau(Anonym anonym) {
      this.anonym = anonym;
   }

   /** Beschreibt eine Datei; ist sie nicht lesbar, steht der Grund da. */
   public String von(File datei, int maxZeichen) {
      String endung = FilenameUtils.getExtension(datei.getName()).toLowerCase(Locale.ROOT);
      String kopf = "Datei " + this.anonym.kennung(FilenameUtils.getBaseName(datei.getName()).replace(' ', '_')) + "." + this.anonym.kennung(endung);
      if (datei.length() == 0 || datei.length() > MAX_BYTES) {
         return kopf + (datei.length() == 0 ? ": leer" : ": zu groß");
      }
      try {
         String inhalt = switch (endung) {
            case "csv", "txt", "sta", "mt940", "qif" -> text(datei, maxZeichen);
            case "json" -> json(lies(datei), maxZeichen);
            case "pdf" -> pdf(datei, maxZeichen);
            case "xls" -> zeilen(ExcelTextUtils.getSheetAsText(datei, ExcelTextUtils.Format.XLS, false), maxZeichen);
            case "xlsx" -> zeilen(ExcelTextUtils.getSheetAsText(datei, ExcelTextUtils.Format.XLSX, false), maxZeichen);
            default -> "Inhalt wird für diese Art nicht beschrieben";
         };
         return kopf + "\n" + inhalt;
      } catch (Exception nichtLesbar) { // NOPMD - die Bibliotheken werfen je nach Datei sehr verschiedene Fehler, hier zählt nur die Beschreibung
         return kopf + ": nicht lesbar (" + nichtLesbar.getClass().getSimpleName() + ")";
      }
   }

   private String text(File datei, int maxZeichen) throws IOException {
      byte[] bytes = Files.readAllBytes(datei.toPath());
      return "Zeichensatz " + zeichensatz(bytes) + "\n" + zeilen(new String(bytes, zeichensatz(bytes)), maxZeichen);
   }

   private static String lies(File datei) throws IOException {
      byte[] bytes = Files.readAllBytes(datei.toPath());
      return new String(bytes, zeichensatz(bytes));
   }

   private static Charset zeichensatz(byte[] bytes) {
      try {
         StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes));
         return StandardCharsets.UTF_8;
      } catch (CharacterCodingException keinUtf8) {
         return Charset.forName("windows-1252");
      }
   }

   private String pdf(File datei, int maxZeichen) throws IOException {
      try (PDDocument pdf = Loader.loadPDF(datei)) {
         PDFTextStripper leser = new PDFTextStripper();
         leser.setSortByPosition(true);
         String text = leser.getText(pdf);
         return pdf.getNumberOfPages() + " Seiten\n" + (text.isBlank() ? "kein Text enthalten" : zeilen(text, maxZeichen));
      }
   }

   /** Gleich aufgebaute Zeilen hintereinander stehen nur einmal da. Die Überschriften einer CSV-Datei bleiben lesbar. */
   String zeilen(String text, int maxZeichen) {
      List<String> zeilen = text.replace("\ufeff", "").lines().filter(zeile -> !zeile.isBlank()).limit(MAX_ZEILEN).toList();
      StringBuilder ergebnis = new StringBuilder();
      String vorige = null;
      int anzahl = 0;
      for (int i = 0; i <= zeilen.size(); i++) {
         String zeile = null;
         if (i < zeilen.size()) {
            boolean kopfzeile = i + 1 < zeilen.size() && istKopfzeile(zeilen.get(i), zeilen.get(i + 1)) && !this.anonym.enthaeltVerbotenes(zeilen.get(i));
            zeile = kopfzeile ? zeilen.get(i).trim() : this.anonym.zeile(zeilen.get(i));
         }
         if (zeile != null && zeile.equals(vorige)) {
            anzahl++;
            continue;
         }
         if (vorige != null) {
            ergebnis.append(vorige).append(anzahl > 1 ? " (" + anzahl + "x)\n" : "\n");
         }
         vorige = zeile;
         anzahl = 1;
      }
      String fertig = ergebnis.toString().stripTrailing();
      return fertig.length() > maxZeichen ? fertig.substring(0, maxZeichen) + "\n… gekürzt" : fertig;
   }

   /** Mindestens drei Trennzeichen, keine Ziffern, keine leeren Felder, und darunter eine Zeile mit gleich vielen Trennzeichen und Zahlen. */
   private static boolean istKopfzeile(String zeile, String naechste) {
      for (String trenner : List.of(";", "\t", ",", "|")) {
         long felder = anzahl(zeile, trenner);
         if (felder >= 3) {
            return felder == anzahl(naechste, trenner) && naechste.matches(".*\\d.*") && !zeile.matches(".*[\\d@].*") && !zeile.contains(trenner + trenner);
         }
      }
      return false;
   }

   private static long anzahl(String zeile, String trenner) {
      return zeile.chars().filter(zeichen -> zeichen == trenner.charAt(0)).count();
   }

   /** Feldnamen und Art der Werte einer JSON-Antwort. */
   public String json(String text, int maxZeichen) {
      try {
         String rein = text.trim();
         String ergebnis = rein.startsWith("[") ? wert(new JSONArray(rein), 0) : wert(new JSONObject(rein), 0);
         return ergebnis.length() > maxZeichen ? ergebnis.substring(0, maxZeichen) + "… gekürzt" : ergebnis;
      } catch (JSONException keinJson) {
         return "kein lesbares JSON";
      }
   }

   private String wert(Object wert, int tiefe) {
      if (tiefe > MAX_TIEFE) {
         return "…";
      } else if (wert instanceof JSONObject objekt) {
         return "{" + objekt.keySet().stream().sorted().map(name -> this.anonym.kennung(name) + ": " + wert(objekt.get(name), tiefe + 1)).collect(Collectors.joining(", ")) + "}";
      } else if (wert instanceof JSONArray liste) {
         return liste(liste, tiefe);
      } else if (wert instanceof Number) {
         return wert.toString().contains(".") ? "Kommazahl" : "Zahl";
      } else if (wert instanceof Boolean) {
         return wert.toString();
      } else if (JSONObject.NULL.equals(wert)) {
         return "null";
      }
      String text = wert.toString();
      return text.isEmpty() ? "\"\"" : text.matches("[A-Z][A-Z_]*_[A-Z_]+") ? "\"" + this.anonym.kennung(text) + "\"" : "\"" + this.anonym.text(text) + "\"";
   }

   private String liste(JSONArray liste, int tiefe) {
      Set<String> varianten = new LinkedHashSet<>();
      liste.forEach(eintrag -> varianten.add(wert(eintrag, tiefe + 1)));
      List<String> gezeigt = new ArrayList<>(varianten.stream().limit(MAX_VARIANTEN).toList());
      if (varianten.size() > MAX_VARIANTEN) {
         gezeigt.add("…");
      }
      return "[" + liste.length() + "x " + String.join(" | ", gezeigt) + "]";
   }
}
