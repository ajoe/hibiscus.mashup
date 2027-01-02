/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Bedient Übersicht und Umsatzseite des Online-Bankings nach der Umstellung von Santander auf Openbank.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.io.File;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Giro- und Tagesgeldkonten auf meine.openbank.de (Issue #21). Die Klassennamen beginnen je Kontoart anders
 * (CurrentList__…, MoneyMarketList__…, BusinessList__…), deshalb suchen die Pfade nur nach dem gemeinsamen Teil.
 *
 * <p>Geklickt wird per Skript auf das Element selbst. Ein Mausklick auf dessen Position könnte ein Fenster treffen, das die
 * Bank gerade darüberlegt, etwa „Zustimmen“ in ihrer Nutzungsvereinbarung.
 */
final class NeueKontoseite {
   static final String MELDUNG_SCHLIESSEN_PATH = "//div[@role='dialog']//button[contains(@class,'SBDialogTemplate__crossButton')]";
   static final String LISTE_PATH = "//*[contains(@class,'List__movementsWrapper')]";
   static final String KEINE_UMSAETZE_PATH = "//*[contains(@class,'EmptyList__copy') or contains(@class,'NoContentMovements__copy')]";
   static final String IBAN_PATH = "//*[contains(@class,'Header__iban')]";
   static final String VERFUEGBAR_PATH = "//*[contains(@class,'Header__amount')]";
   static final String FILTER_PATH = "//button[contains(@class,'List__dateFilterContainer')]";
   static final String STARTDATUM_PATH = "//input[@id='startDate-input']";
   static final String ANWENDEN_PATH = "//div[contains(@class,'OverlayFilter__btnWrapper')]//button[contains(@class,'containedPrimary')]";
   static final String FILTER_ANZEIGE_PATH = "//span[@id='filter-date-range']";
   static final String EXPORT_PATH = "//a[@download='transactions.csv']";
   private static final String KOPFZEILE = "Buchungsdatum;Wertstellung;Betrag";
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final DateTimeFormatter TAG_MONAT = DateTimeFormatter.ofPattern("dd.MM.");
   private static final Pattern BETRAG = Pattern.compile("(-?)\\s*(\\d{1,3}(?:\\.\\d{3})+|\\d+),(\\d{2})(?!\\d)");
   private static final int MAX_JAHRE_ZURUECK = 2;

   private final WebDriver browser;
   private final Consumer<String> protokoll;

   NeueKontoseite(WebDriver browser, Consumer<String> protokoll) {
      this.browser = browser;
      this.protokoll = protokoll;
   }

   /**
    * Öffnet das Konto aus der Übersicht und wartet, bis seine Umsätze zu sehen sind. Die Übersicht zeigt nur die letzten vier
    * Ziffern, die ganze IBAN steht im Link. Die Adresse der Umsatzseite wählt kein Konto aus, das tut nur der Link.
    *
    * @return Saldo laut Übersicht oder null, wenn dort keiner lesbar ist
    * @throws TimeoutException wenn die Übersicht kein Konto mit dieser IBAN enthält
    */
   Double oeffneKonto(String iban) throws Exception {
      String gesucht = iban.replaceAll("[^A-Za-z0-9]", "");
      String linkPath = "//a[contains(@href,'/" + gesucht + "/')]";
      warten(30L).until(b -> {
         schliesseMeldungen();
         return vorhanden(linkPath);
      });
      String karte = linkPath + "/ancestor::*[@data-testid='product-card']";
      Double saldo = "Saldo".equals(text(karte + "//*[@data-testid='footer-left-top-label']"))
         ? betrag(text(karte + "//*[@data-testid='footer-right-top-label']"))
         : null;
      klicke(linkPath);

      try {
         warten(60L).until(b -> {
            schliesseMeldungen();
            return gesucht.equals(text(IBAN_PATH).replace(" ", "")) && (vorhanden(LISTE_PATH) || zeigtKeineUmsaetze());
         });
      } catch (TimeoutException nichtGeladen) {
         throw new Exception("Die Umsatzseite des Kontos wurde nicht geladen. " + EntwicklerHinweis.TEXT, nichtGeladen);
      }
      return saldo;
   }

   /** Betrag im Kopf der Umsatzseite; laut dem Skript der Bank der verfügbare Betrag, nicht der Saldo. */
   Double verfuegbarerBetrag() {
      return betrag(text(VERFUEGBAR_PATH));
   }

   /**
    * Setzt nur das Startdatum. Der Export rechnet die Daten in UTC um: Aus dem Enddatum „heute“ würde in Deutschland gestern,
    * die Umsätze von heute fehlten. Ohne Enddatum liefert die Bank alles bis heute.
    */
   void setzeStartdatum(String vonDatum) throws Exception {
      LocalDate gewuenscht = LocalDate.parse(vonDatum, DATUM);
      LocalDate von = fruehestens(gewuenscht, LocalDate.now());
      if (!von.equals(gewuenscht)) {
         protokoll.accept("Die Bank erlaubt höchstens " + MAX_JAHRE_ZURUECK + " Jahre zurück, Umsätze werden ab " + von.format(DATUM) + " abgerufen");
      }

      schliesseMeldungen();
      klicke(FILTER_PATH);

      try {
         WebElement feld = warten(10L).until(ExpectedConditions.elementToBeClickable(By.xpath(STARTDATUM_PATH)));
         for (int i = 0; i < 10; i++) {
            feld.sendKeys(Keys.BACK_SPACE);
         }
         feld.sendKeys(von.format(DATUM));
         feld.sendKeys(Keys.ENTER);
         klicke(ANWENDEN_PATH);
         warten(30L).until(b -> text(FILTER_ANZEIGE_PATH).startsWith(von.format(TAG_MONAT)));
      } catch (TimeoutException nichtUebernommen) {
         throw new Exception("Die Bank hat den Abrufzeitraum nicht übernommen. " + EntwicklerHinweis.TEXT, nichtUebernommen);
      }
   }

   static LocalDate fruehestens(LocalDate gewuenscht, LocalDate heute) {
      LocalDate grenze = heute.minusYears(MAX_JAHRE_ZURUECK);
      return gewuenscht.isBefore(grenze) ? grenze : gewuenscht;
   }

   /**
    * Startet den CSV-Export und wartet auf die Datei. Bleibt sie aus, war die Anforderung der Bank wohl fehlgeschlagen; ein
    * zweiter Klick fordert sie neu an.
    *
    * @return false, wenn keine Datei kommt, weil es im Zeitraum keine Umsätze gibt
    */
   boolean exportiere(Supplier<File> datei) throws Exception {
      schliesseMeldungen();
      klicke(EXPORT_PATH);

      try {
         warten(10L).until(b -> datei.get() != null);
         return true;
      } catch (TimeoutException nochNichts) {
         if (zeigtKeineUmsaetze()) {
            return false;
         }
      }

      try {
         warten(20L).until(b -> datei.get() != null);
         return true;
      } catch (TimeoutException immerNochNichts) {
         protokoll.accept("Die Bank hat noch keine CSV-Datei geliefert, der Export wird ein zweites Mal gestartet");
         klicke(EXPORT_PATH);
      }

      try {
         warten(40L).until(b -> datei.get() != null);
         return true;
      } catch (TimeoutException keineDatei) {
         throw new Exception("Die Bank hat keine CSV-Datei mit den Umsätzen geliefert. " + EntwicklerHinweis.TEXT, keineDatei);
      }
   }

   /** CSV-Daten ab der Kopfzeile. Bei einer unbekannten Kopfzeile nennt die Meldung deren Spalten, aber keine Umsätze. */
   static String abKopfzeile(String csv) throws Exception {
      String ohneAnfuehrungszeichen = csv.replace("\"", "");
      int kopf = ohneAnfuehrungszeichen.indexOf(KOPFZEILE);
      if (kopf >= 0) {
         return ohneAnfuehrungszeichen.substring(kopf);
      }
      String spalten = ohneAnfuehrungszeichen.lines().filter(zeile -> zeile.toLowerCase().contains("datum") && !zeile.matches(".*\\d.*"))
         .findFirst().orElse("keine Kopfzeile gefunden");
      throw new Exception("Die CSV-Datei der Bank ist anders aufgebaut als erwartet (" + spalten + "). " + EntwicklerHinweis.TEXT);
   }

   static Double betrag(String text) {
      Matcher treffer = BETRAG.matcher(text.replace('\u2212', '-'));
      return treffer.find() ? Double.valueOf(treffer.group(1) + treffer.group(2).replace(".", "") + "." + treffer.group(3)) : null;
   }

   /** Schließt Fenster der Bank über das Kreuz, zum Beispiel die Bitte um Zustimmung zur Nutzungsvereinbarung. Stimmt nie zu. */
   void schliesseMeldungen() {
      for (WebElement kreuz : browser.findElements(By.xpath(MELDUNG_SCHLIESSEN_PATH))) {
         try {
            List<WebElement> titel = kreuz.findElements(By.xpath("./ancestor::div[@role='dialog'][1]//h2"));
            String name = titel.isEmpty() ? "ohne Überschrift" : "„" + inhalt(titel.get(0)) + "“";
            ((JavascriptExecutor) browser).executeScript("arguments[0].click();", kreuz);
            warten(3L).until(ExpectedConditions.stalenessOf(kreuz));
            protokoll.accept("Meldung der Bank geschlossen, ohne zuzustimmen: " + name);
         } catch (StaleElementReferenceException schonZu) {
            Logger.debug("[WebSync:Santander] Meldung der Bank war schon geschlossen");
         } catch (TimeoutException bleibtOffen) {
            Logger.warn("[WebSync:Santander] Meldung der Bank ließ sich nicht schließen");
         }
      }
   }

   private boolean zeigtKeineUmsaetze() {
      return vorhanden(KEINE_UMSAETZE_PATH);
   }

   void klicke(String pfad) {
      WebElement element = warten(10L).until(ExpectedConditions.presenceOfElementLocated(By.xpath(pfad)));
      ((JavascriptExecutor) browser).executeScript("arguments[0].click();", element);
   }

   boolean vorhanden(String pfad) {
      return !browser.findElements(By.xpath(pfad)).isEmpty();
   }

   String text(String pfad) {
      List<WebElement> treffer = browser.findElements(By.xpath(pfad));
      return treffer.isEmpty() ? "" : inhalt(treffer.get(0));
   }

   static String inhalt(WebElement element) {
      String text = element.getDomProperty("textContent");
      return text == null ? "" : text.replace('\u00a0', ' ').trim();
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class);
   }
}
