/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Abruf von Revolut Business über die API. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.revolut;

import de.derrichter.finance.websync.institute.revolut.InstitutOptions;
import de.derrichter.finance.websync.institute.revolut.Kontodaten;
import de.derrichter.finance.websync.institute.revolut.Kontodaten.Bankverbindung;
import de.derrichter.finance.websync.institute.revolut.Umsatzdaten;
import de.derrichter.finance.websync.utils.NummernPruefung;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Collector extends KontoSyncHandler {
   /** Leeren wählt das Konto beim nächsten Abruf neu aus. */
   static final String KONTO_ID = "Konto-ID bei Revolut (wird automatisch gesetzt)";

   @Override
   public String getShortName() {
      return InstitutOptions.SHORT_NAME;
   }

   @Override
   public String getLongName() {
      return InstitutOptions.LONG_NAME;
   }

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> eigenschaften = super.insertProperties(konto);
      eigenschaften.addAll(0, List.of(Zugang.NEU_EINGEBEN + " (true/false)", KONTO_ID, Zugang.SANDBOX + " (true/false)"));
      return eigenschaften;
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return SysUtils.hasRightKontoType(konto) && istRevolut(konto.getBLZ(), konto.getBic());
   }

   /** Konten, die für HibiscusRevolut oder von Hand angelegt wurden, haben eine andere Bankleitzahl, aber eine BIC von Revolut (REVOLT21, REVODEB2 …). */
   static boolean istRevolut(String blz, String bic) {
      return InstitutOptions.BLZ.equals(blz) || bic != null && bic.trim().toUpperCase(Locale.ROOT).startsWith("REVO");
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      try {
         monitor.setPercentComplete(3);
         monitor.log("Verbinde mit der API von Revolut Business ...");
         Zugang.Verbindung verbindung = Zugang.oeffne(konto);
         Kontodaten daten = zuordnung(konto, verbindung);
         monitor.setPercentComplete(20);
         ArrayList<Object> auszug = ctx_umsatz
            ? Umsatzdaten.kontoauszug(verbindung.api(), daten, konto.getKontonummer(), von(konto, monitor))
            : Umsatzdaten.nurSaldo(daten, konto.getKontonummer());
         monitor.setPercentComplete(60);
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");
         DataWorker.syncDataAndAccount(auszug, konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
      } catch (OperationCanceledException abgebrochen) {
         throw abgebrochen;
      } catch (Exception fehler) { // NOPMD - DataWorker und die API melden jeden Fehler als Exception
         Logger.error(this.getShortName() + ": Abruf fehlgeschlagen", fehler);
         throw new ApplicationException(fehler.getMessage(), fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   /** Beim ersten Abruf alles, danach bis zwei Wochen vor dem letzten Abruf */
   private static LocalDate von(Konto konto, ProgressMonitor monitor) throws Exception {
      if (DataWorker.isToDoFullSync(konto)) {
         return null;
      }
      return LocalDate.parse(DataWorker.getSimpleFromDate(konto, monitor, true, InstitutOptions.MAX_DATASYNC_TIME), DateTimeFormatter.ofPattern("dd.MM.yyyy"));
   }

   private static Kontodaten zuordnung(Konto konto, Zugang.Verbindung verbindung) throws Exception {
      String id = konto.getMeta(KONTO_ID, "");
      Kontodaten daten;
      if (id == null || id.isBlank()) {
         daten = waehle(konto, verbindung);
         richteEin(konto, daten, verbindung.api().bankverbindungen(daten));
         konto.setMeta(KONTO_ID, daten.id());
      } else {
         daten = verbindung.konten().stream().filter(k -> k.id().equals(id.trim())).findFirst().orElseThrow(
            () -> new ApplicationException("Dieses Konto gibt es bei Revolut nicht mehr. Leeren Sie in den Synchronisierungsoptionen das Feld „" + KONTO_ID + "“, um es neu auszuwählen")
         );
      }
      if (!daten.waehrung().equals(konto.getWaehrung())) {
         throw new ApplicationException("Das Konto bei Revolut wird in " + daten.waehrung() + " geführt, das Konto in Hibiscus in " + konto.getWaehrung() + ". Bitte legen Sie dafür ein eigenes Konto an");
      }
      return daten;
   }

   /** Das Konto mit passender IBAN oder Kontonummer, sonst das einzige. Bleiben mehrere, entscheidet der Nutzer. */
   private static Kontodaten waehle(Konto konto, Zugang.Verbindung verbindung) throws Exception {
      List<Kontodaten> alle = verbindung.konten();
      if (alle.isEmpty()) {
         throw new ApplicationException("Zu diesem API-Schlüssel gibt es bei Revolut kein Konto in einer Landeswährung");
      }
      List<Kontodaten> passende = new ArrayList<>();
      for (Kontodaten daten : alle) {
         boolean passt = false;
         if (alle.size() > 1) {
            for (Bankverbindung bank : verbindung.api().bankverbindungen(daten)) {
               passt |= Kontodaten.passt(bank, konto.getIban(), konto.getKontonummer());
            }
         }
         if (passt) {
            passende.add(daten);
         }
      }
      List<Kontodaten> auswahl = passende.isEmpty() ? alle : passende;
      return auswahl.size() == 1 ? auswahl.get(0) : frage(konto, auswahl);
   }

   private static Kontodaten frage(Konto konto, List<Kontodaten> auswahl) throws Exception {
      Map<String, Kontodaten> nummern = new LinkedHashMap<>();
      StringBuilder frage = new StringBuilder("Welches Konto bei Revolut gehört zu „").append(konto.getBezeichnung()).append("“?\n");
      for (Kontodaten daten : auswahl) {
         String nummer = String.valueOf(nummern.size() + 1);
         nummern.put(nummer, daten);
         frage.append('\n').append(nummer).append(" = ").append(daten.anzeige());
      }
      String antwort = Application.getCallback().askUser(frage.toString(), "Nummer:");
      Kontodaten gewaehlt = nummern.get(antwort == null ? "" : antwort.trim());
      if (gewaehlt == null) {
         throw new ApplicationException("Es wurde kein Konto ausgewählt. Bitte starten Sie den Abruf noch einmal und geben Sie eine der Nummern ein");
      }
      return gewaehlt;
   }

   /** Übernimmt beim ersten Abruf die Währung und, wenn sie eindeutig ist, die Bankverbindung. */
   private static void richteEin(Konto konto, Kontodaten daten, List<Bankverbindung> banken) throws RemoteException, ApplicationException {
      if (konto.getNumUmsaetze() == 0) {
         konto.setWaehrung(daten.waehrung());
      }
      List<Bankverbindung> eindeutig = banken.stream().distinct().toList();
      boolean ohneIban = konto.getIban() == null || konto.getIban().isBlank();
      if (ohneIban && eindeutig.size() == 1 && NummernPruefung.istGueltigeIban(eindeutig.get(0).iban())) {
         konto.setIban(eindeutig.get(0).iban());
         if (eindeutig.get(0).bic().matches("[A-Z0-9]{8}([A-Z0-9]{3})?")) {
            konto.setBic(eindeutig.get(0).bic());
         }
      }
      konto.store();
   }
}
