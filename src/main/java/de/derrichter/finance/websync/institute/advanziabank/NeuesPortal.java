/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Abruf von Saldo und Umsätzen aus dem neuen Kundenportal der Advanzia-Kreditkarten (gebührenfrei.de).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Neues Kundenportal der Advanzia-Kreditkarten (Fork 1.0.17, Issue #25). Der Saldo kommt von der Startseite, gesucht über
 * {@code data-testid}, weil die Klassennamen einen Zusatz tragen, der sich mit jeder Fassung des Portals ändern kann. Die Umsätze
 * kommen seit Fork 1.0.19 aus den Schnittstellen, die auch das Portal nutzt (siehe {@link KartenUmsaetze}): Die Liste auf der Seite
 * zeigt Umsätze in fremder Währung nur in dieser Währung, die Schnittstelle liefert dazu den Euro-Betrag.
 */
final class NeuesPortal {
   static final String UEBERSICHT_PATH = "//*[@data-testid='card-balance']";

   static final String SALDO_SKRIPT = """
      var e = document.querySelector("[data-testid='balance']");
      return e ? e.textContent.replace(/\\s+/g, ' ').trim() : '';
      """;

   /** Ruft eine Schnittstelle des Portals mit dem Anmelde-Cookie auf; liefert Text oder (für PDFs) Base64, sonst „FEHLER …“. */
   static final String ABRUF_SKRIPT = """
      var pfad = arguments[0], binaer = arguments[1], fertig = arguments[arguments.length - 1];
      var kennung = window.crypto && crypto.randomUUID ? crypto.randomUUID() : String(Date.now());
      var frist = window.AbortSignal && AbortSignal.timeout ? AbortSignal.timeout(50000) : undefined;
      fetch(pfad, {headers: {'X-CorrelationId': kennung}, signal: frist}).then(function (antwort) {
         if (!antwort.ok) { fertig('FEHLER HTTP ' + antwort.status + ' für ' + pfad); return; }
         if (!binaer) { return antwort.text().then(fertig); }
         return antwort.blob().then(function (daten) {
            var leser = new FileReader();
            leser.onload = function () { fertig(String(leser.result).replace(/^data:[^,]*,/, '')); };
            leser.readAsDataURL(daten);
         });
      }).catch(function (fehler) { fertig('FEHLER ' + fehler + ' für ' + pfad); });
      """;

   private static final Pattern BETRAG = Pattern.compile("([-+\u2212\u2013]?) ?(\\d[\\d.]*,\\d{2}) ?€");
   private static final DateTimeFormatter DATUM_LANG = DateTimeFormatter.ofPattern("dd.MM.yyyy");

   private NeuesPortal() {
   }

   /** Ein Umsatz; im Kommentar stehen Fremdwährung, Kurs und Ort. */
   record Umsatz(LocalDate datum, double betrag, String haendler, String kommentar) {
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
      browser.manage().timeouts().scriptTimeout(Duration.ofSeconds(60L));
      List<Umsatz> umsaetze = KartenUmsaetze.lies(quelle(seite), LocalDate.parse(von, DATUM_LANG), LocalDate.parse(bis, DATUM_LANG), meldung -> {
         Logger.info("[WebSync:Advanzia] " + meldung);
         WebProgressMonitor.log(meldung);
      });
      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(WebUtils.getShortName(bankArt), bankArt, saldo, verfuegbar, 0.0, von, bis, "")
      );
      auszug.addAll(StatementWorker.sortBankArrayList(alsTabelle(umsaetze), false, "needTransPurpFusion"));
      return auszug;
   }

   static KartenUmsaetze.Quelle quelle(JavascriptExecutor seite) {
      return new KartenUmsaetze.Quelle() {
         @Override
         public String json(String pfad) throws Exception {
            return abruf(seite, pfad, false);
         }

         @Override
         public String pdfText(String pfad) throws Exception {
            return RechnungsPdf.text(Base64.getDecoder().decode(abruf(seite, pfad, true)));
         }
      };
   }

   private static String abruf(JavascriptExecutor seite, String pfad, boolean binaer) throws Exception {
      String antwort = String.valueOf(seite.executeAsyncScript(ABRUF_SKRIPT, pfad, binaer));
      if (antwort.startsWith("FEHLER ")) {
         throw new KartenUmsaetze.Abruffehler(antwort.substring(7).replace(pfad, ohneKennungen(pfad)));
      }
      return antwort;
   }

   /** Konto- und Rechnungs-ID gehören nicht in Fehlermeldungen: Die stehen im Protokoll und im Diagnose-Bericht. */
   static String ohneKennungen(String pfad) {
      return pfad.replaceFirst("^/api/accounts/[^/]+", "/api/accounts/…").replaceFirst("/statements/[^/]+/", "/statements/…/");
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

   /** Umsätze im Tabellenformat von {@link StatementWorker} (Spalten wie in {@link WebPull}). */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // Fork 1.0.17: StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Umsatz> umsaetze) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Umsatz umsatz : umsaetze) {
         Date datum = Date.from(umsatz.datum().atStartOfDay(ZoneId.systemDefault()).toInstant());
         ArrayList<Object> zeile = new ArrayList<>(List.of(
            datum, datum, umsatz.betrag(), 0.0, "EUR", umsatz.betrag() < 0 ? "Abrechnung" : "Zahlung / Überweisung", umsatz.haendler()
         ));
         zeile.addAll(Collections.nCopies(5, ""));
         zeile.add(umsatz.kommentar());
         zeile.addAll(Collections.nCopies(5, ""));
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }
}
