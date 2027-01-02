/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: ruft Umsätze, Kontostand und Depot von Trade Republic ab. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.finance.websync.utils.Wertpapiere;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/** Der Export ist derselbe, den die Bank unter „Umsätze exportieren“ anbietet: mit fester Nummer je Umsatz, Gebühren und Steuern. */
public final class WebPull {
   private static final String EXPORT = "/api/v1/portfolio-analytics/transactions/export/";
   private static final String LAEUFT = "PENDING";
   private static final String STATUS = "status";
   /** Älter ist kein Konto bei Trade Republic. */
   private static final LocalDate BEGINN = LocalDate.of(2019, 1, 1);

   private final Zugang zugang;
   private final Duration abstand;
   private final Kontowahl kontowahl;
   private final Map<String, List<Exportzeile>> exporte = new HashMap<>();

   public WebPull(WebDriver browser) {
      this(new Seite(browser), Duration.ofSeconds(2L));
   }

   WebPull(Zugang zugang, Duration abstand) {
      this.zugang = zugang;
      this.abstand = abstand;
      this.kontowahl = new Kontowahl(zugang);
   }

   /**
    * Wechselt zu dem Konto mit dieser Konto- oder Depotnummer, bei Bedarf zum Gemeinschaftskonto. Gilt für alle folgenden Abfragen.
    *
    * @return Kennung des Kontos bei der Bank, für {@link #umsaetze}
    */
   public String oeffne(String nummer) throws Exception {
      return kontowahl.oeffne(nummer);
   }

   /** Der Export des gerade geöffneten Kontos; Giro- und Depotkonto teilen ihn sich. */
   public List<Exportzeile> umsaetze(String kennung, LocalDate ab) throws Exception {
      List<Exportzeile> zeilen = exporte.get(kennung);
      if (zeilen == null) {
         zeilen = export(ab);
         if (kontowahl.istGemeinsam(kennung) && !zeilen.isEmpty() && zeilen.stream().noneMatch(Exportzeile::istHauptkonto)) {
            throw new Exception(
               "Der Umsatz-Export des Gemeinschaftskontos hat einen unbekannten Aufbau (Kontoart "
                  + zeilen.stream().map(zeile -> zeile.text("account_type")).distinct().toList() + "). " + EntwicklerHinweis.TEXT
            );
         }
         exporte.put(kennung, zeilen);
      }
      return zeilen;
   }

   /** @return die Zeilen des Exports ab diesem Tag bis heute, neueste zuerst */
   List<Exportzeile> export(LocalDate ab) throws Exception {
      LocalDate von = ab.isBefore(BEGINN) ? BEGINN : ab;
      JSONObject auftrag = new JSONObject(
         zugang.hole(EXPORT + "request", new JSONObject().put("from", von.toString()).put("to", LocalDate.now().toString()), "Umsatz-Export")
      );
      String nummer = auftrag.getString("jobId");
      String status = LAEUFT.equals(auftrag.optString(STATUS)) ? warteAufExport(nummer) : auftrag.optString(STATUS);
      if (!"COMPLETED".equals(status)) {
         throw new Exception("Trade Republic konnte den Umsatz-Export nicht erstellen (" + status + "). " + EntwicklerHinweis.TEXT);
      }
      List<Exportzeile> zeilen = Exportzeile.lies(zugang.hole(EXPORT + "download?jobId=" + nummer, null, "Abholen des Umsatz-Exports"));
      Logger.info(InstitutOptions.LOGIDENT + "Zeilen im Umsatz-Export: " + zeilen.size());
      return zeilen;
   }

   private String warteAufExport(String nummer) throws Exception {
      try {
         return new FluentWait<>(zugang).withTimeout(Duration.ofMinutes(5L)).pollingEvery(abstand).until(z -> {
            String status = new JSONObject(z.hole(EXPORT + "status?jobId=" + nummer, null, "Stand des Umsatz-Exports")).optString(STATUS);
            return LAEUFT.equals(status) ? null : status;
         });
      } catch (TimeoutException dauertZuLange) {
         throw new Exception("Trade Republic hat den Umsatz-Export nicht innerhalb von 5 Minuten erstellt. Bitte später erneut versuchen.", dauertZuLange);
      }
   }

   /** @return Kontoauszug, wie {@code DataWorker} ihn erwartet */
   public ArrayList<Object> konto(List<Exportzeile> zeilen, String kontonummer, LocalDate von) throws Exception {
      BigDecimal stand = Depotdaten.kontostand(zugang, kontonummer);
      LocalDate heute = LocalDate.now();
      return Umsatztabelle.auszug(
         InstitutOptions.SHORT_NAME, kontonummer, stand, stand, von.format(Umsatztabelle.DATUM), heute.format(Umsatztabelle.DATUM),
         Umsatztabelle.zeitraum(Umsatzdaten.konto(zeilen), von, heute)
      );
   }

   public List<Wertpapiere.Auftrag> auftraege(List<Exportzeile> zeilen, LocalDate von) {
      return Umsatzdaten.depot(zeilen, von);
   }

   public List<Wertpapiere.Position> bestand(String depotnummer) throws Exception {
      return Depotdaten.bestand(zugang, depotnummer);
   }
}
