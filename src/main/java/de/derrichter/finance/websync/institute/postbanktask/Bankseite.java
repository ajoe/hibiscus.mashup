/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Bedient das Online-Banking der Postbank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.connector.Antwortsammler;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/** Die Seite lädt alles als JSON. Der Abruf ruft die Ansichten über ihre Adresse hinter dem {@code #} auf und liest die Antworten mit. */
class Bankseite {
   private static final String UEBERSICHT = "#/banking/financial-overview";
   private static final By WEITERE = By.cssSelector("[data-test='loadMoreTransactionsButton'] button, button[data-test='loadMoreTransactionsButton']");
   private static final int FEHLER_AB = 400;

   private final WebDriver browser;
   private final long geduld;
   private final Antwortsammler sammler;
   private final List<Antwortsammler.Antwort> antworten = new ArrayList<>();

   /** @param geduld Sekunden, die eine Ansicht zum Laden bekommt */
   Bankseite(WebDriver browser, long geduld) {
      this.browser = browser;
      this.geduld = geduld;
      this.sammler = new Antwortsammler(browser, adresse -> adresse.contains("/financial-overview") || adresse.contains("/products/"));
   }

   WebDriver browser() {
      return browser;
   }

   String js(String skript, Object... werte) {
      Object ergebnis = ((JavascriptExecutor) browser).executeScript(skript, werte);
      return ergebnis == null ? "" : ergebnis.toString();
   }

   private void oeffne(String ansicht) {
      js("location.hash = arguments[0];", ansicht);
   }

   /** Nach der Anmeldung kann die Bank erst einen Hinweis zeigen; dann hilft der direkte Weg zur Übersicht. */
   JSONObject uebersicht() throws Exception {
      Predicate<String> gesucht = adresse -> adresse.matches(".*/customers/[^/]+/financial-overview(\\?.*)?");
      try {
         return antwort(gesucht, geduld / 2, "Finanzübersicht");
      } catch (TimeoutException fehlt) {
         oeffne("#/banking");
         oeffne(UEBERSICHT);
         return pflicht(gesucht, "Finanzübersicht");
      }
   }

   /** Ruft die Umsatzseite der Karte auf; erst danach gibt es Salden, Limit und Umsätze. */
   void oeffneKarte(String kennung, LocalDate von, LocalDate bis) {
      antworten.clear();
      oeffne(UEBERSICHT + "/turnovers/" + kodiert(kennung) + "?date_start=" + von + "&date_end=" + bis);
   }

   JSONObject salden(String kennung) throws Exception {
      return pflicht(adresse -> adresse.contains("/products/" + kodiert(kennung) + "/balances"), "Salden der Karte");
   }

   /** @return leer, wenn die Seite kein Limit lädt, zum Beispiel bei einer Partnerkarte */
   JSONObject limits(String kennung) {
      try {
         return antwort(adresse -> adresse.contains("/products/credit-cards/" + kodiert(kennung) + "/limits"), 10L, "Kartenlimit");
      } catch (Exception ohneLimit) { // NOPMD - das Limit ist für den Abruf nicht nötig
         return new JSONObject();
      }
   }

   /** @return die Antworten der Umsatzliste für den Zeitraum, neueste zuerst */
   List<JSONObject> umsaetze(String kennung, LocalDate von) throws Exception {
      String liste = "/products/" + kodiert(kennung) + "/transactions?";
      List<JSONObject> seiten = new ArrayList<>();
      seiten.add(pflicht(adresse -> adresse.contains(liste) && adresse.contains("start_date=" + von) && !adresse.contains("cursor="), "Umsätze"));
      while (Kartendaten.gehtWeiter(seiten.get(seiten.size() - 1))) {
         antworten.clear();
         try {
            warten(geduld).until(b -> !b.findElements(WEITERE).isEmpty());
         } catch (TimeoutException fehlt) {
            throw new Exception("Die Postbank zeigt keinen Knopf „Weitere Umsätze laden“, obwohl es weitere gibt. " + EntwicklerHinweis.TEXT, fehlt);
         }
         Formularfelder.klicke(browser, browser.findElement(WEITERE));
         seiten.add(pflicht(adresse -> adresse.contains(liste) && adresse.contains("cursor="), "weitere Umsätze"));
      }
      return seiten;
   }

   private JSONObject pflicht(Predicate<String> gesucht, String was) throws Exception {
      try {
         return antwort(gesucht, geduld, was);
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Postbank hat nichts geladen für: " + was + ". " + EntwicklerHinweis.TEXT, fehlt);
      }
   }

   private JSONObject antwort(Predicate<String> gesucht, long sekunden, String was) throws Exception {
      Antwortsammler.Antwort antwort = warten(sekunden).until(b -> {
         antworten.addAll(sammler.neue());
         return antworten.stream().filter(a -> gesucht.test(a.antwort().getUrl())).reduce((alt, neu) -> neu).orElse(null);
      });
      String text = antwort.antwort().getBody();
      if (antwort.antwort().getStatus() >= FEHLER_AB || text == null || !text.startsWith("{")) {
         throw new Exception("Die Postbank meldet einen Fehler (HTTP " + antwort.antwort().getStatus() + ") für: " + was + ". Bitte später erneut versuchen.");
      }
      return new JSONObject(text);
   }

   private static String kodiert(String kennung) {
      return URLEncoder.encode(kennung, StandardCharsets.UTF_8);
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
