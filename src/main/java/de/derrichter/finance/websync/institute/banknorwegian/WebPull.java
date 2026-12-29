/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Abruf von Kreditkarte und Sparkonto der Bank Norwegian. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import de.derrichter.finance.websync.connector.NetworkCapture;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public final class WebPull {
   private static final String KONTOSTAND_FEHLT = "Der Kontostand der Bank Norwegian ließ sich nicht laden.";
   private static final String UMSAETZE_FEHLEN = "Die Umsätze der Bank Norwegian ließen sich nicht laden.";

   private WebPull() {
   }

   /** @param karte Kreditkarte statt Sparkonto; ein Zugang kann beides enthalten */
   public static ArrayList<Object> getTransData(
      WebDriver browser, boolean karte, String kontonummer, String iban, String von, String bis
   ) throws Exception {
      return auszug(new Portal(browser, InstitutOptions.LOGIN_URL), karte, kontonummer, iban, von, bis, WebProgressMonitor::log);
   }

   static ArrayList<Object> auszug(
      Portal portal, boolean karte, String kontonummer, String iban, String von, String bis, Consumer<String> fortschritt
   ) throws Exception {
      JSONObject konto = karte ? karte(portal) : sparkonto(portal, iban, kontonummer);
      BigDecimal verfuegbar = Umsatzdaten.betrag(konto, "amountAvailable");
      BigDecimal saldo = Umsatzdaten.betrag(konto, "balance");
      if (karte) {
         saldo = Umsatztabelle.kartensaldo(saldo, verfuegbar, Umsatzdaten.betrag(konto, "limit"), BigDecimal.ZERO);
      }

      JSONArray umsaetze = umsaetze(
         portal, karte ? "creditcard/transactions/" : "savingsaccount/transactions/?accountNumber=" + kodiert(konto.getString("accountNumber")),
         LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      List<Umsatztabelle.Buchung> buchungen = Umsatzdaten.gebuchte(
         umsaetze, LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      long offene = Umsatzdaten.offene(umsaetze);
      Logger.info(
         InstitutOptions.LOGIDENT + "Umsätze der Bank: " + umsaetze.length() + ", davon noch nicht endgültig gebucht: " + offene + ", gebucht im Zeitraum: "
            + buchungen.size() + (buchungen.isEmpty() ? "" : ", ältester vom " + buchungen.get(buchungen.size() - 1).datum())
      );
      if (offene > 0) {
         fortschritt.accept("Noch nicht endgültig gebuchte Umsätze: " + offene + ". Sie werden übernommen, sobald die Bank Norwegian sie gebucht hat");
      }
      return Umsatztabelle.auszug(InstitutOptions.SHORT_NAME, kontonummer, saldo, verfuegbar, von, bis, buchungen);
   }

   private static JSONObject karte(Portal portal) throws Exception {
      NetworkCapture.Request anfrage = portal.anfrage(adresse -> adresse.contains("/api/mypage/creditcard/"), KONTOSTAND_FEHLT);
      JSONObject karte = (JSONObject) portal.hole(anfrage.getUrl(), anfrage, KONTOSTAND_FEHLT);
      if (karte.optBoolean("noAccount")) {
         throw new Exception("Zu diesem Zugang gehört keine Kreditkarte der Bank Norwegian.");
      }
      return karte;
   }

   private static JSONObject sparkonto(Portal portal, String iban, String kontonummer) throws Exception {
      NetworkCapture.Request anfrage = portal.anfrage(adresse -> adresse.matches(".*/api/v[^/]*/savingsaccount/(\\?.*)?"), KONTOSTAND_FEHLT);
      JSONObject antwort = (JSONObject) portal.hole(anfrage.getUrl(), anfrage, KONTOSTAND_FEHLT);
      return Umsatzdaten.sparkonto(antwort.optJSONArray("list", new JSONArray()), iban, kontonummer);
   }

   private static JSONArray umsaetze(Portal portal, String unterseite, LocalDate von, LocalDate bis) throws Exception {
      portal.oeffne(unterseite);
      NetworkCapture.Request anfrage = portal.anfrage(adresse -> adresse.contains("/transaction/GetTransactionsFromTo?"), UMSAETZE_FEHLEN);
      // Nur diese Angaben, die Adresse enthält auch die Kontonummer
      Logger.info(InstitutOptions.LOGIDENT + "Umsatzabfrage der Seite:" + anfrage.getUrl().replaceAll(".*?[?&]((?:getLastDays|dateFrom|dateTo|coreDown|includeFuture)=[^&]*)|.+", " $1"));
      return (JSONArray) portal.hole(Umsatzdaten.mitZeitraum(anfrage.getUrl(), von, bis), anfrage, UMSAETZE_FEHLEN);
   }

   private static String kodiert(String wert) {
      return URLEncoder.encode(wert, StandardCharsets.UTF_8);
   }
}
