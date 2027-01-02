/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): Abruf der Amazon VISA (Zinia) ohne Browser. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.amazonzinia;

import de.derrichter.finance.websync.institute.amazonzinia.InstitutOptions;
import de.derrichter.finance.websync.institute.amazonzinia.JsonAuth;
import de.derrichter.finance.websync.institute.amazonzinia.JsonPull;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.interact.VorgemerkteUmsaetze;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.net.ProxySelector;
import java.net.http.HttpClient;
import java.rmi.RemoteException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.AbstractMap.SimpleEntry;
import java.util.List;
import java.util.Map.Entry;
import org.json.JSONObject;

public class Collector extends KontoSyncHandler {
   @Override
   public String getShortName() {
      return InstitutOptions.SHORT_NAME;
   }

   @Override
   public String getLongName() {
      return InstitutOptions.LONG_NAME;
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return SysUtils.hasRightKontoType(konto) && InstitutOptions.BLZ.equals(konto.getBLZ());
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      try {
         monitor.setPercentComplete(3);
         JsonPull.Auszug auszug = rufeAb(konto, monitor, ctx_umsatz);
         monitor.setPercentComplete(60);
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");
         if (ctx_umsatz) {
            VorgemerkteUmsaetze.entferneOhneSaldo(konto);
         }
         DataWorker.syncDataAndAccount(auszug.zeilen(), konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
         if (ctx_umsatz) {
            VorgemerkteUmsaetze.speichereOhneSaldo(konto, VorgemerkteUmsaetze.isErwuenscht() ? auszug.vorgemerkte() : List.of());
         }
      } catch (Exception fehler) { // NOPMD - jeder Fehler beendet den Abruf mit seiner Meldung
         Logger.error(this.getShortName() + ": Abruf fehlgeschlagen", fehler);
         throw new ApplicationException(fehler.getMessage(), fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   private JsonPull.Auszug rufeAb(Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      HttpClient client = HttpClient.newBuilder().proxy(ProxySelector.getDefault()).connectTimeout(Duration.ofSeconds(30)).build(); // NOPMD - schließbar erst ab Java 21
      Entry<HttpClient, JSONObject> sitzung = null;
      try {
         sitzung = Auth.jsonLogin(
            konto, monitor, new SimpleEntry<>(client, null), this.getShortName(), InstitutOptions.LOGO_PATH, InstitutOptions.LOGIN_URL, JsonAuth.class, "",
            InstitutOptions.MIN_PASS_LENGTH, InstitutOptions.MAX_PASS_LENGTH
         );
         monitor.setPercentComplete(30);
         monitor.log("Anmeldung war erfolgreich. Lese Kontostand und Umsätze ...");
         return JsonPull.getTransData(
            sitzung, konto.getKontonummer(), konto.getUnterkonto(), DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME),
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), mitUmsaetzen
         );
      } catch (Exception fehler) { // NOPMD - nur um eine falsche PIN zu vergessen
         if (String.valueOf(fehler.getMessage()).contains(JsonAuth.ABGELEHNT)) {
            Auth.resetPassword(konto, monitor, this.getShortName(), konto.getKundennummer());
         }
         throw fehler;
      } finally {
         if (sitzung != null) {
            meldeAb(sitzung, monitor);
         }
      }
   }

   private void meldeAb(Entry<HttpClient, JSONObject> sitzung, ProgressMonitor monitor) {
      try {
         JsonAuth.closeSession(sitzung.getKey(), sitzung.getValue());
         monitor.log(this.getShortName() + ": abgemeldet");
      } catch (Exception fehler) { // NOPMD - die Umsätze sind schon gelesen
         Logger.error(this.getShortName() + ": Abmeldung fehlgeschlagen", fehler);
         monitor.log("Warnung: " + fehler.getMessage());
      }
   }
}
