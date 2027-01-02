/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Merkt sich, welche Konten zum laufenden Abruf gehören und welche davon schon erledigt sind. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJob;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobKontoauszug;
import de.willuhn.util.ApplicationException;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ein Abruf, wie Hibiscus ihn an das Backend übergibt: ein einzelnes Konto oder alle auf der Startseite ausgewählten (Issue #21).
 *
 * <p>DKB-VISA und Santander rufen mit einer Anmeldung mehrere Konten ab. Sie dürfen dabei nur Konten mitnehmen, die zu diesem
 * Abruf gehören. Konten mit anderem Zugangsweg sind nie dabei, denn Hibiscus übergibt sie an ein anderes Backend.
 */
public final class AbrufRunde {
   private static volatile AbrufRunde aktuelle = new AbrufRunde(Map.of());

   private final Map<String, Auftrag> offen;
   private final Map<String, String> fehler = new ConcurrentHashMap<>();

   record Auftrag(boolean saldo, boolean umsatz) {
   }

   AbrufRunde(Map<String, Auftrag> offen) {
      this.offen = new ConcurrentHashMap<>(offen);
   }

   static AbrufRunde aus(List<SynchronizeJob> jobs) throws RemoteException {
      Map<String, Auftrag> auftraege = new HashMap<>();
      for (SynchronizeJob job : jobs) {
         if (job instanceof SynchronizeJobKontoauszug && job.getKonto() != null) {
            Konto konto = job.getKonto();
            // „Saldo/Umsätze abrufen…“ am Konto verlangt beides ausdrücklich, sonst gelten die Sync-Optionen
            Object saldo = job.getContext(SynchronizeJobKontoauszug.CTX_FORCE_SALDO);
            Object umsatz = job.getContext(SynchronizeJobKontoauszug.CTX_FORCE_UMSATZ);
            auftraege.put(konto.getID(), new Auftrag(
               saldo != null ? (Boolean)saldo : new SynchronizeOptions(konto).getSyncSaldo(),
               umsatz != null ? (Boolean)umsatz : new SynchronizeOptions(konto).getSyncKontoauszuege()
            ));
         }
      }
      return new AbrufRunde(auftraege);
   }

   public static AbrufRunde aktuelle() {
      return aktuelle;
   }

   static void setzeAktuelle(AbrufRunde runde) {
      aktuelle = runde;
   }

   /** Gehört das Konto zu diesem Abruf und ist es noch nicht abgerufen? */
   public boolean istOffen(Konto konto) throws RemoteException {
      return offen.containsKey(konto.getID());
   }

   /** Das Konto dieses Abrufs zuerst, dahinter alle anderen offenen Konten des Instituts mit derselben Kundenkennung: eine Anmeldung für alle. */
   public List<Konto> offeneKonten(Konto konto, KontoSyncHandler institut) throws RemoteException, ApplicationException {
      List<Konto> konten = new ArrayList<>(List.of(konto));
      DBIterator<Konto> liste = Settings.getDBService().createList(Konto.class);
      while (liste.hasNext()) {
         Konto andere = liste.next();
         if (!andere.getID().equals(konto.getID()) && istOffen(andere) && Objects.equals(konto.getKundennummer(), andere.getKundennummer())
            && institut.isSupported(andere)) {
            konten.add(andere);
         }
      }
      return konten;
   }

   public boolean mitSaldo(Konto konto) throws RemoteException {
      Auftrag auftrag = offen.get(konto.getID());
      return auftrag != null && auftrag.saldo();
   }

   public boolean mitUmsatz(Konto konto) throws RemoteException {
      Auftrag auftrag = offen.get(konto.getID());
      return auftrag != null && auftrag.umsatz();
   }

   public void erledigt(Konto konto) throws RemoteException {
      offen.remove(konto.getID());
   }

   /** Dieses Konto scheitert mit eigener Meldung; die übrigen Konten des Abrufs laufen weiter. */
   public void fehlgeschlagen(Konto konto, String meldung) throws RemoteException {
      fehler.put(konto.getID(), meldung);
      offen.remove(konto.getID());
   }

   public String fehlerVon(Konto konto) throws RemoteException {
      return fehler.get(konto.getID());
   }
}
