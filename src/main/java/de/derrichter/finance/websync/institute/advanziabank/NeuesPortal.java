/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Abruf von Saldo und Umsätzen aus dem neuen Kundenportal der Advanzia-Kreditkarten (gebührenfrei.de).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Neues Kundenportal der Advanzia-Kreditkarten (Fork 1.0.17, Issue #25). Es zeigt die Umsätze monatsweise an und bietet sie nur
 * als PDF an; gelesen werden deshalb Saldo und Umsätze direkt aus der Seite. Gesucht wird über {@code data-testid}, weil die
 * Klassennamen einen Zusatz tragen, der sich mit jeder Fassung des Portals ändern kann.
 */
final class NeuesPortal {
   static final String UEBERSICHT_PATH = "//*[@data-testid='card-balance']";

   static final String SALDO_SKRIPT = """
      var e = document.querySelector("[data-testid='balance']");
      return e ? e.textContent.replace(/\\s+/g, ' ').trim() : '';
      """;

   static final String OEFFNEN_SKRIPT = """
      var alle = document.querySelector("[data-testid='transactions-view-all']");
      if (alle) { alle.click(); } else { location.hash = '#/transactions'; }
      """;

   static final String ZURUECK_SKRIPT = "document.querySelector(\"[data-testid='previousmonthbutton']\").click();";

   /**
    * Liefert Monat, ob es einen früheren Monat gibt, und je Umsatz Händler, Datum, Betrag sowie die Kennzeichen der Zeile: Texte
    * außer dem Händler, Klassennamen, {@code data-*}-, {@code aria-label}- und {@code title}-Werte (für abgelehnte Umsätze).
    */
   static final String STAND_SKRIPT = """
      var text = function (e) { return e ? e.textContent.replace(/\\s+/g, ' ').trim() : ''; };
      var teil = function (e, name) { return text(e.querySelector("[data-testid='" + name + "']")); };
      var kennzeichen = function (z) {
         var werte = [];
         [z].concat(Array.from(z.querySelectorAll('*'))).forEach(function (e) {
            if (e.getAttribute('data-testid') === 'transaction-merchant') { return; }
            Array.from(e.attributes).forEach(function (a) {
               if (a.name === 'class' || a.name === 'title' || a.name === 'aria-label' || a.name.indexOf('data-') === 0) { werte.push(a.value); }
            });
            Array.from(e.childNodes).forEach(function (k) { if (k.nodeType === 3) { werte.push(k.nodeValue); } });
         });
         return werte.join(' ').replace(/\\s+/g, ' ').trim();
      };
      var monate = document.querySelector("[data-testid='month-navigation']");
      if (!monate) { return null; }
      var zurueck = monate.querySelector("[data-testid='previousmonthbutton']");
      var zeilen = Array.from(document.querySelectorAll("main [data-testid='transaction']"));
      if (zeilen.length) { zeilen[zeilen.length - 1].scrollIntoView(); }
      return {
         monat: text(monate.querySelector("[role='combobox']")),
         zurueck: !!zurueck && !zurueck.disabled,
         umsaetze: zeilen.map(function (z) {
            return [teil(z, 'transaction-merchant'), teil(z, 'transaction-date'), teil(z, 'transaction-amount'), kennzeichen(z)];
         })
      };
      """;

   private static final Pattern BETRAG = Pattern.compile("([-+\u2212\u2013]?) ?(\\d[\\d.]*,\\d{2}) ?€");
   /** Kennzeichen abgelehnter oder stornierter Umsätze; ohne den Händlernamen gesucht. */
   private static final Pattern ABGELEHNT = Pattern.compile("(?i)abgelehnt|declin|reject|refus|storn|cancel");
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yy");
   private static final DateTimeFormatter DATUM_LANG = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final int ABFRAGEN_GLEICH = 4;
   private static final int ABFRAGEN_LEER = 20;

   private NeuesPortal() {
   }

   record Umsatz(LocalDate datum, double betrag, String haendler) {
   }

   /** Gelesene Umsätze und die Summe der Einträge ohne Datum (noch nicht gebucht, werden nicht übernommen). */
   record Ergebnis(List<Umsatz> umsaetze, double nichtGebucht) {
   }

   record Stand(String monat, boolean zurueck, List<List<String>> zeilen) {
   }

   static boolean istAktiv(WebDriver browser) {
      return !browser.findElements(By.xpath(UEBERSICHT_PATH)).isEmpty();
   }

   static ArrayList<Object> getTransData(WebDriver browser, String bankArt, String von, String bis) throws Exception {
      WebUtils.schliesseEinwilligungsOverlay(browser, bankArt, WebUtils.PPMS_WART_SECONDS_NACH_ANMELDUNG);
      JavascriptExecutor seite = (JavascriptExecutor) browser;
      FluentWait<JavascriptExecutor> warten = new FluentWait<>(seite).withTimeout(Duration.ofSeconds(60L)).pollingEvery(Duration.ofMillis(500L));
      List<Double> salden = leseSalden(warten);
      double saldo = salden.get(0);
      double verfuegbar = salden.get(1);
      WebProgressMonitor.setPercentComplete(30);
      Ergebnis ergebnis = leseUmsaetze(seite, warten, LocalDate.parse(von, DATUM_LANG), LocalDate.parse(bis, DATUM_LANG), meldung -> {
         Logger.info("[WebSync:Advanzia] " + meldung);
         WebProgressMonitor.log(meldung);
      });
      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(WebUtils.getShortName(bankArt), bankArt, saldo, verfuegbar, ergebnis.nichtGebucht(), von, bis, "")
      );
      auszug.addAll(StatementWorker.sortBankArrayList(alsTabelle(ergebnis.umsaetze()), false, "needTransPurpFusion"));
      return auszug;
   }

   /** Saldo und verfügbarer Betrag (NaN, wenn die Seite ihn nicht nennt). */
   static List<Double> leseSalden(FluentWait<JavascriptExecutor> warten) throws Exception {
      String[] vorher = {""};
      try {
         return warten.until(seite -> {
            String text = String.valueOf(seite.executeScript(SALDO_SKRIPT));
            List<Double> salden = salden(betraege(text));
            boolean fertig = !salden.isEmpty() && text.equals(vorher[0]); // die Beträge werden nach dem Laden eingeblendet
            vorher[0] = text;
            return fertig ? salden : null;
         });
      } catch (TimeoutException keinSaldo) {
         throw new Exception("Auf der Startseite des Kundenportals wurde kein Saldo gefunden", keinSaldo);
      }
   }

   /**
    * Ordnet die Beträge aus dem Saldo-Block zu: Saldo, Kreditrahmen, verfügbar. Ist nichts offen, lässt die Seite den Saldo weg
    * und beginnt mit dem Kreditrahmen (Issue #2); der Saldo ist dann der Unterschied zum verfügbaren Betrag.
    *
    * @return Saldo und verfügbarer Betrag; leer, wenn die Beträge (noch) nicht zuzuordnen sind
    */
   static List<Double> salden(List<Double> betraege) {
      int anzahl = betraege.size();
      if (anzahl > 2) {
         return List.of(betraege.get(0), betraege.get(anzahl - 1));
      }
      if (anzahl == 2 && betraege.get(0) > 0) {
         return List.of(Math.round((betraege.get(1) - betraege.get(0)) * 100.0) / 100.0, betraege.get(1));
      }
      return anzahl > 0 && betraege.get(0) <= 0 ? List.of(betraege.get(0), anzahl == 2 ? betraege.get(1) : Double.NaN) : List.of();
   }

   static List<Double> betraege(String text) {
      List<Double> liste = new ArrayList<>();
      Matcher treffer = BETRAG.matcher(text);
      while (treffer.find()) {
         double wert = Double.parseDouble(treffer.group(2).replace(".", "").replace(',', '.'));
         liste.add(treffer.group(1).isEmpty() || treffer.group(1).equals("+") ? wert : -wert);
      }
      return liste;
   }

   static Ergebnis leseUmsaetze(
      JavascriptExecutor seite, FluentWait<JavascriptExecutor> warten, LocalDate von, LocalDate bis, Consumer<String> meldung
   ) throws Exception {
      seite.executeScript(OEFFNEN_SKRIPT);
      Stand stand = warteAufMonat(warten, null);
      YearMonth monat = angezeigterMonat(stand.monat(), YearMonth.from(bis));
      List<Umsatz> umsaetze = new ArrayList<>();
      double nichtGebucht = 0.0;

      while (true) {
         int ohneDatum = 0;
         int abgelehnt = 0;
         for (List<String> zeile : stand.zeilen()) {
            if (ABGELEHNT.matcher(zeile.get(3)).find()) {
               abgelehnt++;
               continue;
            }
            List<Double> betrag = betraege(zeile.get(2));
            if (betrag.size() != 1) {
               throw new Exception("Der Betrag eines Umsatzes im " + stand.monat() + " ist nicht lesbar, das Kundenportal wurde womöglich geändert");
            }
            LocalDate datum = datum(zeile.get(1));
            if (datum == null) {
               ohneDatum++;
               nichtGebucht += betrag.get(0);
            } else if (!datum.isBefore(von)) {
               umsaetze.add(new Umsatz(datum, betrag.get(0), zeile.get(0)));
            }
         }

         if (abgelehnt > 0) {
            meldung.accept(abgelehnt + " abgelehnte Umsätze im " + stand.monat() + " werden nicht übernommen");
         }
         if (ohneDatum > 0 && ohneDatum + abgelehnt == stand.zeilen().size()) {
            throw new Exception("Im " + stand.monat() + " ist bei keinem Umsatz ein Datum lesbar. Bitte im Kundenportal die Sprache Deutsch einstellen");
         }
         if (ohneDatum > 0) {
            meldung.accept(ohneDatum + " Umsätze ohne Datum im " + stand.monat() + " gelten als noch nicht gebucht und werden nicht übernommen");
         }
         if (stand.zeilen().isEmpty()) {
            meldung.accept("Für " + stand.monat() + " zeigt die Bank keine Umsätze an");
         }
         if (!monat.isAfter(YearMonth.from(von))) {
            break;
         }
         if (!stand.zurueck()) {
            meldung.accept("Die Bank zeigt Umsätze erst ab " + stand.monat() + " an. Ältere stehen nur in den PDF-Rechnungen im Kundenportal und werden nicht abgerufen");
            break;
         }

         seite.executeScript(ZURUECK_SKRIPT);
         stand = warteAufMonat(warten, stand);
         monat = monat.minusMonths(1);
      }

      return new Ergebnis(umsaetze, nichtGebucht);
   }

   /** Wartet, bis der nächste Monat samt Umsätzen angezeigt wird und sich nicht mehr ändert. */
   private static Stand warteAufMonat(FluentWait<JavascriptExecutor> warten, Stand vorher) throws Exception {
      Stand[] letzter = {null};
      int[] gleich = {0};
      try {
         return warten.until(seite -> {
            Stand stand = leseStand(seite);
            boolean nochAlt = stand == null || stand.monat().isEmpty()
               || vorher != null && (stand.monat().equals(vorher.monat()) || !stand.zeilen().isEmpty() && stand.zeilen().equals(vorher.zeilen()));
            gleich[0] = !nochAlt && stand.equals(letzter[0]) ? gleich[0] + 1 : 0;
            letzter[0] = stand;
            // Eine leere Liste kann auch „lädt noch“ heißen, deshalb dort länger warten
            return !nochAlt && gleich[0] >= (stand.zeilen().isEmpty() ? ABFRAGEN_LEER : ABFRAGEN_GLEICH) ? stand : null;
         });
      } catch (TimeoutException nichtGeladen) {
         throw new Exception(
            vorher == null
               ? "Die Umsatzseite des Kundenportals wurde nicht angezeigt"
               : "Der Monat vor " + vorher.monat() + " wurde im Kundenportal nicht angezeigt",
            nichtGeladen
         );
      }
   }

   @SuppressWarnings("unchecked")
   private static Stand leseStand(JavascriptExecutor seite) {
      Map<String, Object> stand = (Map<String, Object>) seite.executeScript(STAND_SKRIPT);
      return stand == null ? null : new Stand((String) stand.get("monat"), (Boolean) stand.get("zurueck"), (List<List<String>>) stand.get("umsaetze"));
   }

   /** Die Seite nennt nur den Monatsnamen; gemeint ist der letzte Monat dieses Namens. */
   static YearMonth angezeigterMonat(String name, YearMonth heute) throws Exception {
      for (int i = 0; i < 12; i++) {
         YearMonth monat = heute.minusMonths(i);
         if (name.startsWith(monat.getMonth().getDisplayName(TextStyle.FULL, Locale.GERMAN))) {
            return monat;
         }
      }
      throw new Exception("Unbekannter Monat '" + name + "' im Kundenportal. Bitte dort die Sprache Deutsch einstellen");
   }

   private static LocalDate datum(String text) {
      try {
         return LocalDate.parse(text, DATUM);
      } catch (DateTimeParseException keinDatum) {
         return null;
      }
   }

   /** Umsätze im Tabellenformat von {@link StatementWorker} (Spalten wie in {@link WebPull}). */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // Fork 1.0.17: StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Umsatz> umsaetze) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Umsatz umsatz : umsaetze) {
         Date datum = Date.from(umsatz.datum().atStartOfDay(ZoneId.systemDefault()).toInstant());
         ArrayList<Object> zeile = new ArrayList<>(List.of(
            datum, datum, umsatz.betrag(), 0.0, "EUR", umsatz.betrag() < 0 ? "Abrechnung" : "Zahlung / Überweisung", umsatz.haendler()
         ));
         zeile.addAll(Collections.nCopies(11, ""));
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }
}
