/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Übernimmt Amex-Umsätze aus einer CSV-Datei, die der Nutzer in seinem eigenen Browser heruntergeladen hat. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.americanexpress;

import de.derrichter.finance.websync.institute.americanexpress.InstitutOptions;
import de.derrichter.finance.websync.institute.americanexpress.Kartendateien;
import de.derrichter.finance.websync.institute.americanexpress.UmsatzCsv;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.gui.dialogs.CsvAuswahlDialog;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/** Amex lässt den gesteuerten Browser oft nicht hinein (Issue #55). Hier meldet sich der Nutzer selbst an, das Plugin liest nur die Datei. */
final class CsvAbruf {
   /** Sync-Option am Konto, Standard: aus. */
   static final String OPTION = "Umsätze aus einer CSV-Datei übernehmen (Anmeldung im eigenen Browser)";

   /** Die zuletzt ausgewählten Dateien; für die übrigen Karten desselben Abrufs fragt das Plugin nicht noch einmal. */
   private static final Dateimerker GEMERKT = new Dateimerker();

   private CsvAbruf() {
   }

   /** Ergänzt eine Meldung der fehlgeschlagenen Anmeldung um den Ausweg, außer der Nutzer hat selbst abgebrochen. */
   static String mitHinweis(String meldung) {
      return meldung.contains("OperationCanceled") ? meldung
         : meldung + "\n\nLässt American Express die Anmeldung durch das Plugin nicht zu? Dann in den Synchronisierungsoptionen des Kontos „" + OPTION + "“ aktivieren.";
   }

   static boolean isAktiv(Konto konto) throws RemoteException {
      return Boolean.parseBoolean(konto.getMeta(OPTION, "false"));
   }

   static void run(Konto konto, ProgressMonitor monitor, boolean saldo, boolean umsaetze) throws ApplicationException {
      try {
         if (!umsaetze) {
            monitor.log("American Express: Der Kontostand allein lässt sich nicht aus einer CSV-Datei übernehmen, bitte auch die Umsätze abrufen");
            return;
         }
         uebernimm(konto, monitor, saldo);
      } catch (OperationCanceledException abgebrochen) {
         throw new ApplicationException("[OperationCanceled] " + abgebrochen.getMessage(), abgebrochen);
      } catch (ApplicationException | IllegalArgumentException unpassend) { // die Meldung ist schon für den Nutzer geschrieben
         Logger.error("Amex-CSV nicht übernommen", unpassend);
         throw new ApplicationException(unpassend.getMessage(), unpassend);
      } catch (Exception fehler) { // NOPMD - DataWorker und das Fenster werfen Exception
         Logger.error("Amex-CSV nicht übernommen", fehler);
         throw new ApplicationException("Die CSV-Datei ließ sich nicht übernehmen: " + fehler, fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   private static void uebernimm(Konto konto, ProgressMonitor monitor, boolean saldo) throws Exception {
      if (Application.inServerMode()) {
         throw new ApplicationException("Der CSV-Import für American Express braucht die Oberfläche von Jameica");
      }
      String karte = UmsatzCsv.endziffern(konto.getUnterkonto());
      if (karte.isEmpty()) {
         throw new ApplicationException("Bitte im Konto als Unterkonto die ganze Kartennummer mit 15 Ziffern eintragen");
      }
      Set<String> andereKarten = andereKarten(konto, karte);
      String von = DataWorker.getSimpleFromDate(konto, monitor, true, InstitutOptions.MAX_DATASYNC_TIME);

      List<UmsatzCsv.Gespeichert> gespeichert = gespeicherte(konto);
      List<Path> gemerkt = Kartendateien.mitKarte(GEMERKT.fuer(karte, Instant.now()), karte);
      CsvAuswahlDialog.Auswahl auswahl;
      if (gemerkt.isEmpty() || gespeichert.isEmpty()) { // beim ersten Import fragt das Fenster nach dem offenen Betrag
         auswahl = frage(konto, monitor, von, karte, andereKarten, gemerkt);
      } else {
         auswahl = new CsvAuswahlDialog.Auswahl(gemerkt, null);
         monitor.log("Umsätze dieser Karte stehen schon in den eben ausgewählten Dateien, es öffnet sich kein weiteres Fenster");
      }

      monitor.setPercentComplete(40);
      List<Umsatztabelle.Buchung> buchungen = Kartendateien.umsaetze(auswahl.dateien(), karte, andereKarten);
      monitor.log(beschreibe(buchungen));
      if (auswahl.betrag() == null && gespeichert.isEmpty()) {
         monitor.log("Warnung: Ohne offenen Betrag beginnt der Kontostand beim ersten Import bei null. Bitte prüfen und bei Bedarf im Konto berichtigen");
      }
      DataWorker.syncDataAndAccount(
         UmsatzCsv.auszug(konto.getUnterkonto(), auswahl.betrag(), betrag(konto.getSaldo()), buchungen, gespeichert), konto, monitor, saldo, true,
         InstitutOptions.SHORT_NAME, ""
      );
      GEMERKT.erledigt(karte);
      monitor.log("Die CSV-Dateien liegen noch dort, wo Sie sie gespeichert haben. Das Plugin löscht sie nicht");
   }

   private static CsvAuswahlDialog.Auswahl frage(
      Konto konto, ProgressMonitor monitor, String von, String karte, Set<String> andereKarten, List<Path> gemerkt
   ) throws Exception {
      monitor.log("Bitte im Fenster „American Express“ die CSV-Datei auswählen ...");
      Instant beginn = Instant.now();
      CsvAuswahlDialog.Auswahl auswahl = new CsvAuswahlDialog(
         "American Express: " + konto.getBezeichnung(), anleitung(von), InstitutOptions.LOGIN_URL, dateien -> beschreibe(dateien, karte, andereKarten),
         () -> Stream.concat(gemerkt.stream(), Kartendateien.neue(CsvAuswahlDialog.DOWNLOADS, beginn).stream()).distinct().toList(), UmsatzCsv::betrag
      ).open();
      if (auswahl == null) {
         throw new OperationCanceledException("Keine CSV-Datei übernommen");
      }
      GEMERKT.merke(auswahl.dateien(), Instant.now());
      return auswahl;
   }

   private static String anleitung(String von) {
      return "1. Öffnen Sie American Express und melden Sie sich wie gewohnt an.\n"
         + "2. Öffnen Sie die Umsätze dieser Karte und wählen Sie den Zeitraum ab " + von + " oder, wenn Amex so weit nicht zurückgeht, den längsten.\n"
         + "3. Laden Sie die Umsätze als CSV herunter, am besten mit allen Details.\n"
         + "4. Wählen Sie die Datei hier aus. Schon gespeicherte Umsätze kommen nicht doppelt.\n\n"
         + "Neue Dateien mit allen Details im Ordner „Downloads“ findet das Fenster selbst. "
         + "Haben Sie mehrere Karten, laden Sie am besten gleich alle Dateien herunter. Das Plugin ordnet sie den Karten zu.";
   }

   private static String beschreibe(List<Path> dateien, String karte, Set<String> andereKarten) throws IOException {
      String text = beschreibe(Kartendateien.umsaetze(dateien, karte, andereKarten));
      long weitere = andereKarten.stream().filter(andere -> !Kartendateien.mitKarte(dateien, andere).isEmpty()).count();
      return weitere == 0 ? text : text + "\nWeitere Karten mit Konto in Hibiscus in der Auswahl: " + weitere;
   }

   private static String beschreibe(List<Umsatztabelle.Buchung> buchungen) {
      List<LocalDate> tage = buchungen.stream().map(Umsatztabelle.Buchung::datum).sorted().toList();
      return tage.isEmpty() ? "Keine Umsätze dieser Karte"
         : "Umsätze dieser Karte: " + tage.size() + ", vom " + tage.get(0).format(Umsatztabelle.DATUM) + " bis " + tage.get(tage.size() - 1).format(Umsatztabelle.DATUM);
   }

   private static Set<String> andereKarten(Konto konto, String karte) throws RemoteException {
      Set<String> karten = new HashSet<>();
      DBIterator<?> konten = Settings.getDBService().createList(Konto.class);
      while (konten.hasNext()) {
         Konto anderes = (Konto)konten.next();
         if (InstitutOptions.BLZ.equals(anderes.getBLZ()) && !anderes.hasFlag(Konto.FLAG_DISABLED) && !Objects.equals(anderes.getID(), konto.getID())) {
            karten.add(UmsatzCsv.endziffern(anderes.getUnterkonto()));
         }
      }
      karten.removeAll(Set.of("", karte));
      return karten;
   }

   private static List<UmsatzCsv.Gespeichert> gespeicherte(Konto konto) throws RemoteException {
      List<UmsatzCsv.Gespeichert> gespeichert = new ArrayList<>();
      DBIterator<?> umsaetze = konto.getUmsaetze();
      while (umsaetze.hasNext()) {
         Umsatz umsatz = (Umsatz)umsaetze.next();
         LocalDate datum = tag(umsatz.getDatum().getTime());
         LocalDate valuta = umsatz.getValuta() == null ? datum : tag(umsatz.getValuta().getTime());
         gespeichert.add(new UmsatzCsv.Gespeichert(datum, valuta, betrag(umsatz.getBetrag()), Objects.requireNonNullElse(umsatz.getTransactionId(), "")));
      }
      return gespeichert;
   }

   private static BigDecimal betrag(double wert) {
      return Double.isNaN(wert) ? BigDecimal.ZERO : BigDecimal.valueOf(wert).setScale(2, RoundingMode.HALF_UP);
   }

   private static LocalDate tag(long zeitpunkt) {
      return Instant.ofEpochMilli(zeitpunkt).atZone(ZoneId.systemDefault()).toLocalDate();
   }
}
