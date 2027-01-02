/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): mehrere Konten eines Zugangs mit einer Anmeldung abrufen. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Was Institute mit mehreren Konten je Zugang rund um eine {@link AbrufRunde} gemeinsam brauchen. */
public final class GemeinsameAnmeldung {
   /** Ein Schritt für ein einzelnes Konto. */
   @FunctionalInterface
   public interface Schritt {
      void ausfuehren() throws Exception;
   }

   private GemeinsameAnmeldung() {
   }

   /** Wurde das Konto in dieser Runde schon mit einem anderen zusammen abgerufen? Ist es dabei gescheitert, kommt dessen Meldung als Ausnahme. */
   public static boolean istErledigt(Konto konto, AbrufRunde runde, ProgressMonitor monitor) throws ApplicationException, RemoteException {
      if (runde.istOffen(konto)) {
         return false;
      }
      pruefe(konto, runde);
      Logger.info("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
      monitor.log("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
      return true;
   }

   public static void pruefe(Konto konto, AbrufRunde runde) throws ApplicationException, RemoteException {
      String fehler = runde.fehlerVon(konto);
      if (fehler != null) {
         throw new ApplicationException(fehler);
      }
   }

   /** Das Konto dieses Abrufs zuerst, dahinter alle anderen offenen Konten des Instituts mit derselben Kundenkennung. */
   public static List<Konto> offeneKonten(Konto konto, AbrufRunde runde, KontoSyncHandler institut) throws ApplicationException, RemoteException {
      List<Konto> konten = new ArrayList<>(List.of(konto));
      DBIterator<Konto> liste = Settings.getDBService().createList(Konto.class);
      while (liste.hasNext()) {
         Konto anderes = liste.next();
         boolean gleicherZugang = Objects.equals(konto.getKundennummer(), anderes.getKundennummer()) && !anderes.getID().equals(konto.getID());
         if (gleicherZugang && institut.isSupported(anderes) && runde.istOffen(anderes)) {
            konten.add(anderes);
         }
      }
      return konten;
   }

   /** Ein Fehler betrifft nur dieses Konto; die übrigen laufen weiter. */
   public static void fuerKonto(Konto konto, AbrufRunde runde, String meldung, Schritt schritt) throws RemoteException {
      try {
         schritt.ausfuehren();
      } catch (Exception fehler) { // NOPMD - ein Konto darf die übrigen nicht verhindern
         Logger.error(meldung, fehler);
         runde.fehlgeschlagen(konto, String.valueOf(fehler.getMessage()));
      }
   }
}
