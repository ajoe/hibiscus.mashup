/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Bedient Kreditkartenseite und Postbox des Online-Bankings nach der Umstellung von Santander auf Openbank.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Kreditkarten auf meine.openbank.de (Issue #21). Die Seite hat weder Filter noch Export. Sie zeigt die neuesten Umsätze und
 * lädt ältere über „Weitere Elemente laden“ nach; die Umsätze selbst liest der Abruf aus den Antworten der Bank.
 */
final class NeueKartenseite {
   static final String GELADEN_PATH = "//div[contains(@class,'Movements__movementListWrapper')] | //p[contains(.,'Es sind keine Umsätze vorhanden')]";
   static final String KARTENNUMMER_PATH = "//div[contains(@class,'SBKarten__number')]";
   static final String SALDO_PATH = "//div[contains(@class,'MovementsHeader__kartenAmount')]/span";
   static final String VERFUEGBAR_PATH = "//p[contains(@class,'MovementsHeader__amountAvailable')]";
   static final String UMSATZ_PATH = "//li[contains(@class,'MovementListDropdown__movementElement_wrapper')]";
   static final String UMSATZDATUM_PATH = "//h3[contains(@class,'Movements__movementsListDateTitle')]";
   static final String WEITERE_BEREICH_PATH = "//div[contains(@class,'Movements__onClickLoadMoreWp')]";
   static final String WEITERE_PATH = WEITERE_BEREICH_PATH + "//button";
   static final String POSTBOX_GELADEN_PATH = "//div[contains(@class,'postboxDateWrapper__wrapper') or contains(@class,'postboxEmptyImageWp')]";
   private static final String POSTBOX_ADRESSE = "communications/postbox/card_docs";
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final int MAX_NACHLADEN = 200;

   private final WebDriver browser;
   private final NeueKontoseite seite;
   private final Consumer<String> protokoll;
   private final String anfang;
   private final String ende;

   /** Eine Kartenabrechnung in der Postbox; die Position zählt nur die Abrechnungen dieser Karte, beginnend bei 1. */
   record Abrechnung(LocalDate datum, int position) {
      @Override
      public String toString() {
         return "Kartenabrechnung vom " + datum.format(DATUM);
      }
   }

   /** Kartennummer: 16 Ziffern ohne Leerzeichen */
   NeueKartenseite(WebDriver browser, NeueKontoseite seite, Consumer<String> protokoll, String kartennummer) {
      this.browser = browser;
      this.seite = seite;
      this.protokoll = protokoll;
      this.anfang = kartennummer.substring(0, 6);
      this.ende = kartennummer.substring(12);
   }

   /**
    * Öffnet die Karte aus der Übersicht. Dort und auf der Kartenseite stehen nur die ersten sechs und die letzten vier Ziffern.
    *
    * @throws TimeoutException wenn die Übersicht diese Karte nicht enthält
    */
   void oeffneKarte() throws Exception {
      String linkPath = linkPath();
      seite.warten(30L).until(b -> {
         seite.schliesseMeldungen();
         return seite.vorhanden(linkPath);
      });
      if (browser.findElements(By.xpath(linkPath)).size() > 1) {
         throw new Exception("Abbruch: Mehrere Karten in der Übersicht haben dieselben ersten sechs und letzten vier Ziffern. " + EntwicklerHinweis.TEXT);
      }
      seite.klicke(linkPath);

      try {
         seite.warten(60L).until(b -> {
            seite.schliesseMeldungen();
            return zeigtDieseKarte() && seite.vorhanden(GELADEN_PATH);
         });
      } catch (TimeoutException nichtGeladen) {
         throw new Exception("Die Umsatzseite der Kreditkarte wurde nicht geladen. " + EntwicklerHinweis.TEXT, nichtGeladen);
      }
   }

   String linkPath() {
      return "//*[@data-testid='product-card'][.//*[@data-testid='holder'][contains(.,'" + ende + "')]]//a[contains(@href,'/cards/card/" + anfang + "')]";
   }

   private boolean zeigtDieseKarte() {
      return browser.findElements(By.xpath(KARTENNUMMER_PATH)).stream()
         .anyMatch(nummer -> NeueKontoseite.inhalt(nummer).replaceAll("\\s", "").equals(maskiert()));
   }

   private String maskiert() {
      return anfang + "******" + ende;
   }

   Double saldo() {
      return NeueKontoseite.betrag(seite.text(SALDO_PATH));
   }

   /** Null, wenn die Bank keinen Kreditrahmen anzeigt. */
   Double verfuegbarerBetrag() {
      return NeueKontoseite.betrag(seite.text(VERFUEGBAR_PATH));
   }

   /**
    * Lädt so lange ältere Umsätze nach, bis einer vor dem Startdatum liegt.
    *
    * @return false, wenn die Bank vorher keine weiteren mehr anbietet; dann fehlen womöglich Umsätze ab dem Startdatum
    */
   boolean ladeUmsaetzeBis(LocalDate von) throws Exception {
      for (int i = 0; i < MAX_NACHLADEN; i++) {
         LocalDate aeltester = aeltesterUmsatz();
         if (aeltester != null && aeltester.isBefore(von)) {
            return true;
         }
         if (!seite.vorhanden(WEITERE_PATH)) {
            return false;
         }

         int bisher = browser.findElements(By.xpath(UMSATZ_PATH)).size();
         seite.klicke(WEITERE_PATH);

         try {
            seite.warten(30L).until(b -> b.findElements(By.xpath(UMSATZ_PATH)).size() > bisher || !seite.vorhanden(WEITERE_BEREICH_PATH));
         } catch (TimeoutException nichtsNeues) {
            if (seite.vorhanden(WEITERE_PATH)) {
               protokoll.accept("Die Bank hat auf „Weitere Elemente laden“ keine älteren Umsätze geliefert");
               return false;
            }
            throw new Exception("Die Bank hat ältere Umsätze nicht nachgeladen. " + EntwicklerHinweis.TEXT, nichtsNeues);
         }
      }
      throw new Exception("Die Bank bietet nach " + MAX_NACHLADEN + "-maligem Nachladen immer noch weitere Umsätze an. " + EntwicklerHinweis.TEXT);
   }

   private LocalDate aeltesterUmsatz() {
      return browser.findElements(By.xpath(UMSATZDATUM_PATH)).stream().map(NeueKontoseite::inhalt).map(text -> LocalDate.parse(text, DATUM))
         .min(Comparator.naturalOrder()).orElse(null);
   }

   static boolean istUmsatzAdresse(String url) {
      return url.contains("/my_cards/") && url.contains("/transactions");
   }

   /**
    * Fasst die Antworten der Bank zusammen, neueste Umsätze zuerst. Die Liste „pending“ zeigt die Bank als „Gebuchte Umsätze“ an,
    * „authorized“ als „Autorisierung“; Letztere sind noch nicht gebucht und bleiben weg.
    */
   static JSONArray gebuchteUmsaetze(List<String> antworten) {
      List<JSONObject> umsaetze = new ArrayList<>();
      Set<String> gelesen = new HashSet<>();
      String vorigeMarke = "";
      for (String antwort : antworten) {
         if (antwort == null || antwort.isBlank() || !gelesen.add(antwort)) {
            continue;
         }
         JSONObject inhalt = new JSONObject(antwort);
         JSONObject listen = inhalt.optJSONObject("transactions");
         String marke = inhalt.optString("reposCard", listen == null ? "" : listen.optString("reposCard"));
         // wie das Skript der Bank: Dieselbe Marke noch einmal heißt, dass nichts Neues mehr kam
         boolean wiederholung = !marke.isEmpty() && marke.equals(vorigeMarke);
         vorigeMarke = marke;
         JSONArray gebucht = listen == null || wiederholung ? null : listen.optJSONArray("pending");
         for (int i = 0; gebucht != null && i < gebucht.length(); i++) {
            JSONObject umsatz = gebucht.getJSONObject(i);
            JSONObject original = umsatz.optJSONObject("originalAmount");
            if (original == null || original.optString("currency").isBlank()) {
               umsatz.put("originalAmount", new JSONObject().put("currency", "EUR"));
            }
            umsaetze.add(umsatz);
         }
      }
      umsaetze.sort(Comparator.comparing((JSONObject umsatz) -> umsatz.optString("transactionDate")).reversed());
      return new JSONArray(umsaetze);
   }

   /** Öffnet die Kreditkartendokumente der Postbox und liest die Abrechnungen dieser Karte, neueste zuerst. */
   List<Abrechnung> abrechnungen(String hauptadresse) throws Exception {
      browser.get(hauptadresse + POSTBOX_ADRESSE);

      try {
         seite.warten(60L).until(b -> {
            seite.schliesseMeldungen();
            return seite.vorhanden(POSTBOX_GELADEN_PATH);
         });
      } catch (TimeoutException nichtGeladen) {
         throw new Exception("Die Postbox mit den Kartenabrechnungen wurde nicht geladen. " + EntwicklerHinweis.TEXT, nichtGeladen);
      }

      List<Abrechnung> gefunden = new ArrayList<>();
      for (WebElement datum : browser.findElements(By.xpath(abrechnungPath() + "/ancestor::div[contains(@class,'postboxDateWrapper__group')]"))) {
         String text = NeueKontoseite.inhalt(datum.findElement(By.xpath("./p[contains(@class,'postboxDateWrapper__date')]")));
         int anzahl = datum.findElements(By.xpath("." + abrechnungPath())).size();
         try {
            for (int i = 0; i < anzahl; i++) {
               gefunden.add(new Abrechnung(LocalDate.parse(text, DATUM), gefunden.size() + 1));
            }
         } catch (DateTimeParseException andersAufgebaut) {
            throw new Exception("Das Datum einer Kartenabrechnung in der Postbox ist nicht lesbar. " + EntwicklerHinweis.TEXT, andersAufgebaut);
         }
      }
      return gefunden;
   }

   void ladeAbrechnung(Abrechnung abrechnung) {
      seite.schliesseMeldungen();
      seite.klicke("(" + abrechnungPath() + ")[" + abrechnung.position() + "]//button");
   }

   String abrechnungPath() {
      return "//li[contains(@class,'postboxItem__wrapper')][.//div[contains(@class,'PostboxIBAN')][translate(.,' \u00a0','')='" + maskiert() + "']]";
   }
}
