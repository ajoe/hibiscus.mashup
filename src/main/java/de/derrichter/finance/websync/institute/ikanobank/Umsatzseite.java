/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontostand und Umsätze im neuen Portal der Ikano Bank (Issue #40). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikanobank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Kontostand und Umsatzliste; einen Export bietet die Bank nicht an. */
class Umsatzseite {
   static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final By KONTOSTAND = By.cssSelector("[id='contentForm:creditinfoMinRepayAmo'], [id='contentForm:objgrpBalance']");
   private static final By TABELLE = By.cssSelector(".ui-datatable[id^='contentForm:transList']");
   private static final By ANZAHL = Portalseite.feld("transactionsCount");
   private static final int SUCHEN_HOECHSTENS = 100;

   private static final Pattern BETRAG = Pattern.compile("[+-]?(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}");
   /** Name, dann IBAN/BIC oder früher Kontonummer/BLZ. */
   private static final Pattern GEGENKONTO = Pattern.compile("(?:(.*) - )?([A-Z]{2}\\d{2}[A-Z0-9 ]{11,38}|\\d+) ?/ ?([A-Z0-9 ]*)");

   /** In schmalen Fenstern steht in jeder Zelle zusätzlich die Überschrift der Spalte, sonst ist sie ausgeblendet. */
   private static final String LIES = """
      const teile = td => {
        const zelle = td.cloneNode(true);
        zelle.querySelectorAll('.ui-column-title').forEach(e => e.remove());
        return [...zelle.childNodes].map(n => n.textContent.replace(/\\s+/g, ' ').trim()).filter(t => t);
      };
      const tabelle = document.querySelector(".ui-datatable[id^='contentForm:transList']");
      return JSON.stringify({
        spalten: [...tabelle.querySelectorAll('thead th')].map(e => e.textContent.replace(/\\s+/g, ' ').trim()),
        zeilen: [...tabelle.querySelectorAll('tbody tr[data-ri]')].map(tr => [...tr.cells].map(teile))
      });
      """;

   private final Portalseite seite;
   private final Consumer<String> fortschritt;

   record Buchung(LocalDate datum, LocalDate valuta, String art, String name, String konto, String blz, String zweck, BigDecimal betrag) {
   }

   Umsatzseite(Portalseite seite, Consumer<String> fortschritt) {
      this.seite = seite;
      this.fortschritt = fortschritt;
   }

   /** Der Kontostand steht auf der Seite nach der Anmeldung und über den Umsätzen. */
   BigDecimal kontostand() throws Exception {
      try {
         return seite.warten(30L).until(
            b -> b.findElements(KONTOSTAND).stream().map(e -> betrag(e.getDomProperty("textContent"))).filter(w -> w != null).findFirst().orElse(null)
         );
      } catch (TimeoutException fehlt) {
         throw new Exception(seite.hindernis("Der Kontostand auf der Seite der Ikano Bank ist nicht lesbar."), fehlt);
      }
   }

   void oeffne() throws Exception {
      seite.waehle("Umsatzanzeige");
      try {
         seite.warten(60L).until(b -> seite.ruht() && !b.findElements(TABELLE).isEmpty());
      } catch (TimeoutException fehlt) {
         throw new Exception(seite.hindernis("Die Umsatzanzeige der Ikano Bank wurde nicht geladen."), fehlt);
      }
   }

   /** @return alle Umsätze des Zeitraums, neueste zuerst */
   List<Buchung> umsaetze(LocalDate von, LocalDate bis) throws Exception {
      List<Buchung> alle = new ArrayList<>();
      LocalDate anfang = von;
      LocalDate ende = bis;
      for (int suche = 0; suche < SUCHEN_HOECHSTENS; suche++) {
         suche(anfang, ende);
         List<Buchung> gelesen = lies(String.valueOf(seite.js(LIES)));
         if (!seite.istEingeschraenkt() || gelesen.isEmpty()) {
            pruefeAnzahl(gelesen.size());
            alle.addAll(gelesen);
            return neuesteZuerst(alle);
         }

         // Die Bank zeigt nur einen Teil: ab dem Tag der letzten Zeile neu suchen, denn auch er kann unvollständig sein
         LocalDate rand = gelesen.get(gelesen.size() - 1).datum();
         if (rand.equals(gelesen.get(0).datum())) {
            throw new Exception("Die Ikano Bank zeigt nicht alle Umsätze vom " + rand.format(DATUM) + " an. " + EntwicklerHinweis.TEXT);
         }
         if (gelesen.get(0).datum().isBefore(rand)) {
            anfang = rand;
         } else {
            ende = rand;
         }
         gelesen.removeIf(buchung -> buchung.datum().equals(rand));
         alle.addAll(gelesen);
         fortschritt.accept("Umsätze der Ikano Bank geladen: " + alle.size());
      }
      throw new Exception("Die Umsätze der Ikano Bank ließen sich nicht vollständig laden. " + EntwicklerHinweis.TEXT);
   }

   private void suche(LocalDate von, LocalDate bis) throws Exception {
      seite.fuelle(Portalseite.feld("startdate_input"), "Von", von.format(DATUM));
      seite.fuelle(Portalseite.feld("enddate_input"), "Bis", bis.format(DATUM));
      WebElement bisher = seite.browser().findElement(TABELLE);
      Formularfelder.klicke(seite.browser(), seite.browser().findElement(Portalseite.feld("refreshButton")));
      try {
         seite.warten(60L).until(
            b -> seite.ruht() && (!seite.meldung().isEmpty() || ExpectedConditions.stalenessOf(bisher).apply(b) && !b.findElements(TABELLE).isEmpty())
         );
      } catch (TimeoutException keineAntwort) {
         throw new Exception(seite.hindernis("Die Ikano Bank hat auf die Suche nach Umsätzen nicht reagiert."), keineAntwort);
      }
      if (!seite.meldung().isEmpty()) {
         throw new Exception(seite.hindernis(""));
      }
   }

   private void pruefeAnzahl(int gelesen) {
      String laut = seite.browser().findElements(ANZAHL).stream().map(e -> String.valueOf(e.getDomProperty("textContent")).trim()).findFirst().orElse("");
      Logger.info("[WebSync:IkanoBank] Umsätze gelesen: " + gelesen + ", laut Seite: " + laut);
      if (laut.matches("\\d{1,9}") && Integer.parseInt(laut) != gelesen) {
         fortschritt.accept("Warnung: Die Ikano Bank nennt " + laut + " Umsätze, angezeigt werden " + gelesen + ". Bitte prüfen Sie das Konto");
      }
   }

   /** Bei Umsätzen nur eines Tages ist die Richtung nicht zu erkennen; bisher zeigte die Bank die ältesten zuerst. */
   static List<Buchung> neuesteZuerst(List<Buchung> buchungen) {
      List<Buchung> sortiert = new ArrayList<>(buchungen);
      if (!sortiert.isEmpty() && !sortiert.get(0).datum().isAfter(sortiert.get(sortiert.size() - 1).datum())) {
         Collections.reverse(sortiert);
      }
      return sortiert;
   }

   /** @param json Überschriften und Zeilen aus {@link #LIES}; jede Zelle ist eine Liste ihrer Teile */
   static List<Buchung> lies(String json) throws Exception {
      JSONObject tabelle = new JSONObject(json);
      List<String> spalten = tabelle.getJSONArray("spalten").toList().stream().map(String::valueOf).toList();
      JSONArray zeilen = tabelle.getJSONArray("zeilen");
      List<Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < zeilen.length(); i++) {
         JSONArray zeile = zeilen.getJSONArray(i);
         LocalDate datum = datum(zelle(zeile, spalten, "Buchung"));
         String wertstellung = zelle(zeile, spalten, "Wertstellung");
         LocalDate valuta = wertstellung.isEmpty() ? datum : datum(wertstellung);
         BigDecimal betrag = betrag(zelle(zeile, spalten, "Betrag"));
         if (datum == null || valuta == null || betrag == null) {
            throw new Exception(
               (betrag == null ? "Der Betrag" : "Das Datum") + " eines Umsatzes bei der Ikano Bank ist nicht lesbar (Zeile " + (i + 1) + "). " + EntwicklerHinweis.TEXT
            );
         }
         String gegenkonto = zelle(zeile, spalten, "Absender");
         Matcher teile = GEGENKONTO.matcher(gegenkonto);
         boolean mitKonto = teile.matches();
         buchungen.add(
            new Buchung(
               datum, valuta, zelle(zeile, spalten, "Transaktion"),
               mitKonto ? leerStattNull(teile.group(1)) : gegenkonto.replaceFirst("[\\s/-]+$", ""),
               mitKonto ? teile.group(2).replace(" ", "") : "",
               mitKonto ? teile.group(3).replace(" ", "") : "",
               zelle(zeile, spalten, "Verwendungszweck"), betrag
            )
         );
      }
      return buchungen;
   }

   /** Inhalt der Spalte, deren Überschrift so beginnt; leer, wenn es sie nicht gibt. */
   private static String zelle(JSONArray zeile, List<String> spalten, String ueberschrift) {
      for (int i = 0; i < spalten.size() && i < zeile.length(); i++) {
         if (spalten.get(i).startsWith(ueberschrift)) {
            String trenner = "Absender".equals(ueberschrift) ? " - " : " ";
            return StringCharUtils.shrinkString(String.join(trenner, zeile.getJSONArray(i).toList().stream().map(String::valueOf).toList()));
         }
      }
      return "";
   }

   private static String leerStattNull(String text) {
      return text == null ? "" : text;
   }

   private static LocalDate datum(String text) {
      try {
         return LocalDate.parse(text, DATUM);
      } catch (DateTimeParseException keinDatum) {
         return null;
      }
   }

   static BigDecimal betrag(String text) {
      String zahl = text == null ? "" : text.replaceAll("[\\s\u00a0\u202f€]|EUR", "").replace('\u2212', '-').replace('\u2013', '-');
      return BETRAG.matcher(zahl).matches() ? new BigDecimal(zahl.replace(".", "").replace(',', '.')) : null;
   }

   /**
    * Umsätze im Tabellenformat von {@code StatementWorker}. Art und Verwendungszweck entstehen wie im bisherigen Abruf, sonst hielte Hibiscus
    * schon gespeicherte Umsätze für neu.
    */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen, String kundennummer, String kontonummer) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         String art = buchung.art().replace(kontonummer, "");
         String zweck = buchung.zweck().isEmpty() ? art : StringCharUtils.shrinkString(buchung.zweck().replace(kundennummer, "").replaceAll("<.*?>", ""));
         ArrayList<Object> zeile = new ArrayList<>(
            List.of(datum(buchung.datum()), datum(buchung.valuta()), buchung.betrag().doubleValue(), 0.0, "EUR", art, zweck, buchung.konto(), buchung.blz())
         );
         zeile.add(buchung.name());
         zeile.addAll(Collections.nCopies(8, ""));
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }

   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // siehe alsTabelle
   private static Date datum(LocalDate tag) {
      return Date.from(tag.atStartOfDay(ZoneId.systemDefault()).toInstant());
   }
}
