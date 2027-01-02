/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

// Fork 1.0.28: ganz neu für die umgebaute Umsatzseite der Postbank; nur noch Kreditkarten, andere Konten ließ der Collector nie zu
public final class WebPull {
   /** Ob die Bank nach Beleg- oder Eingangstag sucht, ist nicht bekannt. Mit etwas Vorlauf fehlt auch kein spät gebuchter Umsatz. */
   private static final long VORLAUF_TAGE = 14L;
   /** Der Filter der Bank lehnt ältere Umsätze ab. */
   private static final long HOECHSTENS_MONATE = 18L;

   private WebPull() {
   }

   /** @return Kopf und Umsätze bis heute für {@code DataWorker}; ohne {@code mitUmsaetzen} nur der Kontostand */
   public static ArrayList<Object> getTransData(WebDriver browser, String kartennummer, String von, boolean mitUmsaetzen) throws Exception {
      return auszug(new Bankseite(browser, 60L), kartennummer, LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.now(), mitUmsaetzen, WebProgressMonitor::log);
   }

   static ArrayList<Object> auszug(
      Bankseite seite, String kartennummer, LocalDate von, LocalDate bis, boolean mitUmsaetzen, Consumer<String> fortschritt
   ) throws Exception {
      String kennung = Kartendaten.karte(Kartendaten.karten(seite.uebersicht()), kartennummer).getString("id");
      LocalDate abfrageVon = abfrageVon(von, bis);
      seite.oeffneKarte(kennung, abfrageVon, bis);
      BigDecimal saldo = Kartendaten.saldo(seite.salden(kennung));
      BigDecimal verfuegbar = Kartendaten.verfuegbar(seite.limits(kennung));
      List<Umsatztabelle.Buchung> buchungen = mitUmsaetzen
         ? Umsatztabelle.zeitraum(umsaetze(seite.umsaetze(kennung, abfrageVon), fortschritt), von, bis)
         : List.of();
      ArrayList<Object> auszug = Umsatztabelle.auszug(
         InstitutOptions.SHORT_NAME, kartennummer, saldo, Objects.requireNonNullElse(verfuegbar, BigDecimal.ZERO), von.format(Umsatztabelle.DATUM),
         bis.format(Umsatztabelle.DATUM), buchungen
      );
      if (verfuegbar == null) {
         ohneVerfuegbarenBetrag(auszug.get(5));
      }
      return auszug;
   }

   static LocalDate abfrageVon(LocalDate von, LocalDate bis) {
      LocalDate mitVorlauf = von.minusDays(VORLAUF_TAGE);
      LocalDate fruehestens = bis.minusMonths(HOECHSTENS_MONATE).plusDays(1L);
      return mitVorlauf.isBefore(fruehestens) ? fruehestens : mitVorlauf;
   }

   private static List<Umsatztabelle.Buchung> umsaetze(List<JSONObject> antworten, Consumer<String> fortschritt) throws Exception {
      List<Umsatztabelle.Buchung> umsaetze = Kartendaten.umsaetze(antworten);
      Logger.info(InstitutOptions.LOGIDENT + "Gebuchte Umsätze der Bank: " + umsaetze.size() + " in " + antworten.size() + " Teilen, davon mit künftigem Buchungstag: "
         + Kartendaten.kuenftige(antworten, LocalDate.now()));
      if (antworten.stream().anyMatch(Kartendaten::istGekuerzt)) {
         fortschritt.accept("Warnung: Die Postbank zeigt nur Umsätze der letzten 90 Tage. Ältere verlangen eine weitere Freigabe und fehlen.");
      }
      return umsaetze;
   }

   @SuppressWarnings("unchecked") // jede Zeile der Tabelle ist eine ArrayList<Object>
   private static void ohneVerfuegbarenBetrag(Object zeile) {
      ((List<Object>)zeile).set(1, Double.NaN);
   }
}
