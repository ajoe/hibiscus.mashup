/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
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
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public final class WebPull {
   private static final String KONTOSTAND_FEHLT = "Der Kontostand der Bank Norwegian ließ sich nicht laden.";
   private static final String UMSAETZE_FEHLEN = "Die Umsätze der Bank Norwegian ließen sich nicht laden.";

   private WebPull() {
   }

   /**
    * @param zeilen      Kopf und gebuchte Umsätze für {@code DataWorker}
    * @param vorgemerkte vorgemerkte Umsätze, neueste zuerst. Der Kontostand in den Zeilen enthält sie nicht.
    */
   public record Auszug(ArrayList<Object> zeilen, List<Umsatztabelle.Buchung> vorgemerkte) {
   }

   /**
    * @param karte          Kreditkarte statt Sparkonto; ein Zugang kann beides enthalten
    * @param mitVorgemerkten ohne sie bleibt die Liste leer und der Kontostand der der Bank
    */
   public static Auszug getTransData(
      WebDriver browser, boolean karte, String kontonummer, String iban, String von, String bis, boolean mitVorgemerkten
   ) throws Exception {
      return auszug(new Portal(browser, InstitutOptions.LOGIN_URL), karte, kontonummer, iban, von, bis, mitVorgemerkten, WebProgressMonitor::log);
   }

   static Auszug auszug(
      Portal portal, boolean karte, String kontonummer, String iban, String von, String bis, boolean mitVorgemerkten, Consumer<String> fortschritt
   ) throws Exception {
      JSONObject konto = karte ? karte(portal) : sparkonto(portal, iban, kontonummer);
      BigDecimal verfuegbar = Umsatzdaten.betrag(konto, "amountAvailable");
      BigDecimal saldo = Umsatzdaten.betrag(konto, "balance");
      if (karte) {
         saldo = Umsatztabelle.kartensaldo(saldo, verfuegbar, Umsatzdaten.betrag(konto, "limit"), BigDecimal.ZERO);
      }

      List<JSONArray> listen = umsaetze(
         portal, karte ? "creditcard/transactions/" : "savingsaccount/transactions/?accountNumber=" + kodiert(konto.getString("accountNumber")),
         LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      List<Umsatztabelle.Buchung> buchungen = Umsatzdaten.gebuchte(
         listen.get(0), LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      List<Umsatztabelle.Buchung> vorgemerkte = Umsatzdaten.vorgemerkte(listen);
      Logger.info(
         InstitutOptions.LOGIDENT + "Umsätze der Bank: " + listen.stream().map(liste -> String.valueOf(liste.length())).collect(Collectors.joining(" / "))
            + ", vorgemerkt: " + vorgemerkte.size() + ", gebucht im Zeitraum: "
            + buchungen.size() + (buchungen.isEmpty() ? "" : ", ältester vom " + buchungen.get(buchungen.size() - 1).datum())
      );
      if (!vorgemerkte.isEmpty()) {
         fortschritt.accept(
            "Vorgemerkte Umsätze: " + vorgemerkte.size()
               + (mitVorgemerkten ? ". Sie werden bei jedem Abruf ersetzt, bis die Bank Norwegian sie gebucht hat" : ". Laut Hibiscus-Einstellung werden sie nicht übernommen")
         );
      }
      List<Umsatztabelle.Buchung> uebernommen = mitVorgemerkten ? vorgemerkte : List.of();
      return new Auszug(
         Umsatztabelle.auszug(
            InstitutOptions.SHORT_NAME, kontonummer, saldo.subtract(Umsatztabelle.summe(uebernommen)), verfuegbar, von, bis, buchungen
         ), uebernommen
      );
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

   /** @return zuerst die Umsätze des Zeitraums, dann die Listen der Seite; nur dort stehen die vorgemerkten */
   private static List<JSONArray> umsaetze(Portal portal, String unterseite, LocalDate von, LocalDate bis) throws Exception {
      portal.oeffne(unterseite);
      List<NetworkCapture.Request> anfragen = portal.beideAnfragen(adresse -> adresse.contains("/transaction/GetTransactionsFromTo?"), UMSAETZE_FEHLEN);
      List<JSONArray> listen = new ArrayList<>();
      listen.add((JSONArray) portal.hole(Umsatzdaten.mitZeitraum(anfragen.get(0).getUrl(), von, bis), anfragen.get(0), UMSAETZE_FEHLEN));
      for (NetworkCapture.Request anfrage : anfragen) {
         // Nur diese Angaben, die Adresse enthält auch die Kontonummer
         Logger.info(InstitutOptions.LOGIDENT + "Umsatzabfrage der Seite:" + anfrage.getUrl().replaceAll(".*?[?&]((?:getLastDays|dateFrom|dateTo|coreDown|includeFuture)=[^&]*)|.+", " $1"));
         listen.add((JSONArray) portal.hole(anfrage.getUrl(), anfrage, UMSAETZE_FEHLEN));
      }
      return listen;
   }

   private static String kodiert(String wert) {
      return URLEncoder.encode(wert, StandardCharsets.UTF_8);
   }
}
