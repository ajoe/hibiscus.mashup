/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Abruf des Girokontos der BBVA. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.json.JSONObject;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.WebDriver;

public final class WebPull {
   private WebPull() {
   }

   /** @param mitUmsaetzen ohne sie liest der Abruf nur den Kontostand */
   public static ArrayList<Object> getTransData(
      WebDriver browser, String kontonummer, String iban, String von, String bis, boolean mitUmsaetzen
   ) throws Exception {
      return auszug(new Portal(browser, InstitutOptions.LOGIN_URL, WebAuth.GEDULD), kontonummer, iban, von, bis, mitUmsaetzen, WebProgressMonitor::log);
   }

   static ArrayList<Object> auszug(
      Portal portal, String kontonummer, String iban, String von, String bis, boolean mitUmsaetzen, Consumer<String> fortschritt
   ) throws Exception {
      try {
         JSONObject konto = Umsatzdaten.konto(portal.konten(), iban, kontonummer);
         BigDecimal saldo = Umsatzdaten.betrag(konto, "currentBalance");
         BigDecimal verfuegbar = Umsatzdaten.betrag(konto, "availableBalance");
         List<Umsatztabelle.Buchung> buchungen = mitUmsaetzen
            ? buchungen(portal, konto.getString("id"), LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM), fortschritt)
            : List.of();
         return Umsatztabelle.auszug(InstitutOptions.SHORT_NAME, kontonummer, saldo, verfuegbar, von, bis, buchungen);
      } catch (NoSuchWindowException | NoSuchSessionException geschlossen) {
         throw new Exception("Das Browserfenster wurde geschlossen, bevor der Abruf der BBVA fertig war.", geschlossen);
      }
   }

   private static List<Umsatztabelle.Buchung> buchungen(
      Portal portal, String konto, LocalDate von, LocalDate bis, Consumer<String> fortschritt
   ) throws Exception {
      List<JSONObject> antworten = portal.umsaetze(konto, von, bis, fortschritt);
      List<Umsatzdaten.Umsatz> umsaetze = Umsatzdaten.umsaetze(antworten);
      long unstimmige = Umsatzdaten.unstimmige(umsaetze);
      Logger.info(
         InstitutOptions.LOGIDENT + "Umsätze der Bank: " + umsaetze.size() + " in " + antworten.size() + " Teilen, "
            + (antworten.get(0).has("data") ? "neues" : "bisheriges") + " Format, nicht zum Kontostand passend: " + unstimmige
      );
      if (unstimmige > 0) {
         fortschritt.accept(
            "Warnung: Bei " + unstimmige + " Umsätzen passt der Betrag nicht zum Kontostand der BBVA. Bitte prüfen Sie Beträge und Vorzeichen. " + EntwicklerHinweis.TEXT
         );
      }
      return Umsatztabelle.zeitraum(umsaetze.stream().map(Umsatzdaten.Umsatz::buchung).toList(), von, bis);
   }
}
