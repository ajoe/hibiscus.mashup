/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.willuhn.annotation.Lifecycle;
import de.willuhn.annotation.Lifecycle.Type;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.AuslandsUeberweisung;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJob;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobSepaUeberweisung;
import de.willuhn.logging.Logger;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import javax.annotation.Resource;

@Lifecycle(Type.CONTEXT)
public class WebSynchronizeJobProviderAuslandsUeberweisung implements WebSynchronizeJobProvider {
   @Resource
   private WebSynchronizeBackend backend = null;
   private static final List<Class<? extends SynchronizeJob>> JOBS = new ArrayList<>() {
      private static final long serialVersionUID = -9183412114725353713L;

      {
         this.add(WebSynchronizeJobSepaUeberweisung.class);
      }
   };

   @Override
   public List<SynchronizeJob> getSynchronizeJobs(Konto k) {
      List<SynchronizeJob> jobs = new LinkedList<>();

      for (Konto kt : this.backend.getSynchronizeKonten(k)) {
         try {
            SynchronizeOptions options = new SynchronizeOptions(kt);
            if (options.getSyncAuslandsUeberweisungen() && kt != null && !kt.hasFlag(2) && !kt.hasFlag(1) && this.backend != null) {
               try {
                  // Fork 1.0.19: umgekehrt verglichen, weil getBackendClass() bei Konten ohne gewähltes Verfahren null liefert
                  if (!WebSynchronizeBackend.class.getName().equals(k.getBackendClass())) {
                     continue;
                  }
               } catch (RemoteException error) {
                  continue;
               }

               DBIterator list = kt.getAuslandsUeberweisungen();
               list.addFilter("(ausgefuehrt is null or ausgefuehrt = 0)");

               while (list.hasNext()) {
                  AuslandsUeberweisung u = (AuslandsUeberweisung)list.next();
                  if (u.ueberfaellig() && !u.ausgefuehrt()) {
                     SynchronizeJobSepaUeberweisung job = (SynchronizeJobSepaUeberweisung)this.backend.create(WebSynchronizeJobSepaUeberweisung.class, kt);
                     job.setContext("ctx.entity", u);
                     jobs.add(job);
                  }
               }
            }
         } catch (Exception e) {
            Logger.error("unable to load synchronize jobs", e);
         }
      }

      return jobs;
   }

   // Fork 1.0.10: JOBS.contains(k.getBackendClass()) sucht einen String in einer Liste von Klassen und ist immer
   // false; das Ergebnis (nur die Auftragsarten aus JOBS) ist trotzdem richtig. Nicht geändert.
   @SuppressWarnings("CollectionIncompatibleType")
   @Override
   public boolean supports(Class<? extends SynchronizeJob> type, Konto k) {
      if (JOBS.contains(type)) {
         return true;
      }

      try {
         return JOBS.contains(k.getBackendClass());
      } catch (RemoteException error) {
         return false;
      }
   }

   @Override
   public List<Class<? extends SynchronizeJob>> getJobTypes() {
      return JOBS;
   }

   public int compareTo(Object o) {
      return -1;
   }
}
