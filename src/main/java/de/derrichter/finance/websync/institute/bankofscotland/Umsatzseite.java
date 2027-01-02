/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Kontostand, Umsätze (Excel-Datei) und Abmeldung im neuen Banking der Bank of Scotland (Issue #38).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/** Die Umsätze stehen vollständig in der Excel-Datei, solange auf der Seite kein Zeitraum gewählt ist. */
class Umsatzseite {
   static final String PORTAL = "portal/";
   static final String UMSAETZE = PORTAL + "iasa/turnover";

   static final By MENUE = By.cssSelector("a[href='/" + UMSAETZE + "']");
   static final By KONTOSTAND = By.xpath("//*[contains(@class,'ic-element__label')][normalize-space()='Kontostand']/following-sibling::*[1]");
   static final By GESAMTSALDO = By.cssSelector("[data-testid='total-balance-value']");
   static final By ZEILEN = By.cssSelector("[data-testid='table-item']");
   static final By ANZAHL = By.cssSelector(".pagination__count");
   /** Der Knopf neben „PDF“; seine Beschriftung nennt der Rundgang nicht. */
   static final By EXCEL = By.xpath("//*[contains(@class,'actions-container__actions')]//button[normalize-space()!='PDF']");
   static final By ABMELDEN = By.cssSelector("button[aria-label^='Abmelden']");

   static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final String KOPFZEILE = "Buchungstag;Wertstellung;Umsatzart;Verwendungszweck;Betrag";
   private static final Pattern UMSATZ = Pattern.compile("(\\d\\d\\.\\d\\d\\.\\d{4});(\\d\\d\\.\\d\\d\\.\\d{4});(.*)");
   private static final Pattern ZEILE_MIT_DATUM = Pattern.compile("\\d{1,2}[.-].*");
   private static final Pattern GESAMTZAHL = Pattern.compile("von ([\\d.]+)");

   private final WebDriver browser;
   private final String basis;

   /** Ein Umsatz aus der Excel-Datei. */
   record Buchung(LocalDate datum, LocalDate valuta, String art, String zweck, BigDecimal betrag) {
   }

   Umsatzseite(WebDriver browser, String basis) {
      this.browser = browser;
      this.basis = basis;
   }

   void oeffne() throws Exception {
      try {
         Formularfelder.klicke(browser, warten(45L).until(ExpectedConditions.presenceOfElementLocated(MENUE)));
      } catch (TimeoutException keinMenue) {
         Logger.info("[WebSync:BankOfScotland] Menüpunkt „Umsätze“ nicht gefunden, rufe die Seite direkt auf");
         browser.get(basis + UMSAETZE);
      }
      try {
         warten(60L).until(ExpectedConditions.presenceOfElementLocated(ZEILEN));
      } catch (TimeoutException leer) {
         throw new Exception("Die Bank of Scotland zeigt keine Umsätze des Tagesgeldkontos an. " + EntwicklerHinweis.TEXT, leer);
      }
   }

   /**
    * Der Kontostand. Zeigt die Bank dort nur „-“ (Issue #38), wird er aus Gesamtsaldo und Umsätzen hergeleitet.
    *
    * @param summe Summe aller Umsätze des Kontos oder null, wenn nicht alle vorliegen
    */
   double kontostand(BigDecimal summe) throws Exception {
      try {
         return betrag(warten(15L).until(b -> zahl(KONTOSTAND))).doubleValue();
      } catch (TimeoutException fehlt) {
         String gesamt = zahl(GESAMTSALDO);
         BigDecimal hergeleitet = leiteHer(gesamt == null ? null : betrag(gesamt), summe);
         if (hergeleitet == null) {
            throw new Exception(
               "Die Bank of Scotland zeigt den Kontostand nicht an, und er lässt sich nicht sicher aus Gesamtsaldo und Umsätzen herleiten. "
                  + EntwicklerHinweis.TEXT, fehlt
            );
         }
         Logger.info("[WebSync:BankOfScotland] Kontostand nicht angezeigt, aus Gesamtsaldo und Umsätzen hergeleitet");
         return hergeleitet.doubleValue();
      }
   }

   /**
    * Der Gesamtsaldo kann Festgeld enthalten und gilt deshalb nur, wenn die Umsätze ihn bestätigen. Ist er oder die Summe der Umsätze
    * null Euro, ist das Tagesgeldkonto leer.
    *
    * @return null, wenn beides nicht zusammenpasst
    */
   static BigDecimal leiteHer(BigDecimal gesamtsaldo, BigDecimal summe) {
      if (gesamtsaldo != null && gesamtsaldo.signum() == 0 || summe != null && summe.signum() == 0) {
         return BigDecimal.ZERO;
      }
      return gesamtsaldo != null && summe != null && gesamtsaldo.compareTo(summe) == 0 ? gesamtsaldo : null;
   }

   static BigDecimal summe(List<Buchung> buchungen) {
      return buchungen.stream().map(Buchung::betrag).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
   }

   /** Text des ersten Elements, das eine Ziffer enthält, oder null. */
   private String zahl(By stelle) {
      return browser.findElements(stelle).stream().map(Umsatzseite::inhalt).filter(t -> t.matches(".*\\d.*")).findFirst().orElse(null);
   }

   private static BigDecimal betrag(String text) throws Exception {
      return new BigDecimal(StringCharUtils.parseAndFormatAmount(text));
   }

   /** Anzahl aller Umsätze laut Seite. */
   int anzahl() {
      String text = browser.findElements(ANZAHL).stream().map(Umsatzseite::inhalt).findFirst().orElse("");
      return anzahl(text, browser.findElements(ZEILEN).size());
   }

   static int anzahl(String blaettern, int sichtbar) {
      Matcher treffer = GESAMTZAHL.matcher(blaettern);
      return treffer.find() ? Integer.parseInt(treffer.group(1).replace(".", "")) : sichtbar;
   }

   /** @param neueste liefert die zuletzt geänderte Datei im Download-Ordner oder null */
   File ladeExcel(Supplier<File> neueste) throws Exception {
      try {
         Formularfelder.klicke(browser, warten(15L).until(ExpectedConditions.presenceOfElementLocated(EXCEL)));
         return warten(60L).until(b -> {
            File datei = neueste.get();
            return datei != null && datei.length() > 0L && !datei.getName().matches(".*\\.(crdownload|tmp)|\\..*") ? datei : null;
         });
      } catch (TimeoutException keineDatei) {
         throw new Exception("Die Bank of Scotland hat keine Excel-Datei mit den Umsätzen geliefert. " + EntwicklerHinweis.TEXT, keineDatei);
      }
   }

   void abmelden() throws Exception {
      try {
         Formularfelder.klicke(browser, warten(15L).until(ExpectedConditions.presenceOfElementLocated(ABMELDEN)));
         warten(30L).until(b -> !String.valueOf(b.getCurrentUrl()).startsWith(basis + PORTAL));
      } catch (TimeoutException unbekannt) {
         throw new Exception("Die Bank of Scotland hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }

   /** @param tabelle Text aus {@code ExcelTextUtils}: je Zeile die Zellen, jede gefolgt von einem Semikolon */
   static List<Buchung> lies(String tabelle) throws Exception {
      List<Buchung> buchungen = new ArrayList<>();
      boolean kopf = false;
      for (String zeile : tabelle.lines().toList()) {
         kopf |= zeile.startsWith(KOPFZEILE);
         Matcher umsatz = UMSATZ.matcher(zeile);
         if (kopf && umsatz.matches()) {
            buchungen.add(buchung(umsatz));
         } else if (kopf && ZEILE_MIT_DATUM.matcher(zeile).matches()) {
            throw new Exception("Das Datum eines Umsatzes in der Excel-Datei der Bank of Scotland ist nicht lesbar. " + EntwicklerHinweis.TEXT);
         }
      }
      if (!kopf) {
         throw new Exception(
            "Die Excel-Datei der Bank of Scotland ist anders aufgebaut als erwartet, die Kopfzeile „" + KOPFZEILE + "“ fehlt. " + EntwicklerHinweis.TEXT
         );
      }
      return buchungen;
   }

   /** Umsatzart, Verwendungszweck (darf fehlen und selbst Semikolons enthalten) und zuletzt der Betrag. */
   private static Buchung buchung(Matcher umsatz) throws Exception {
      String[] rest = umsatz.group(3).split(";");
      int letzte = rest.length - 1;
      try {
         if (letzte < 1) {
            throw new NumberFormatException("kein Betrag");
         }
         return new Buchung(
            LocalDate.parse(umsatz.group(1), DATUM),
            LocalDate.parse(umsatz.group(2), DATUM),
            rest[0].trim(),
            String.join(";", Arrays.asList(rest).subList(1, letzte)).trim(),
            new BigDecimal(rest[letzte].trim())
         );
      } catch (NumberFormatException keineZahl) {
         throw new Exception(
            "Der Betrag eines Umsatzes vom " + umsatz.group(1) + " in der Excel-Datei der Bank of Scotland ist nicht lesbar. " + EntwicklerHinweis.TEXT, keineZahl
         );
      }
   }

   /** Umsätze im Tabellenformat von {@code StatementWorker}, Spalten wie bisher in {@link WebPull}. */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen, LocalDate von, LocalDate bis) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         if (buchung.datum().isBefore(von) || buchung.datum().isAfter(bis)) {
            continue;
         }
         ArrayList<Object> zeile = new ArrayList<>(
            List.of(datum(buchung.datum()), datum(buchung.valuta()), buchung.betrag().doubleValue(), 0.0, "EUR", buchung.art(), buchung.zweck())
         );
         zeile.addAll(Collections.nCopies(11, ""));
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

   private static String inhalt(WebElement element) {
      String text = element.getDomProperty("textContent");
      return text == null ? "" : text.replace('\u00a0', ' ').trim();
   }

   private FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class);
   }
}
