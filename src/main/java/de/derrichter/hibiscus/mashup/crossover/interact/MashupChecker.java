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
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.institute.advanziabank.InstitutOptions;
import de.derrichter.finance.websync.institute.advanziabank.InstitutOptions_free;
import de.derrichter.finance.websync.institute.advanziabank.InstitutOptions_gebuehrenfrei;
import de.derrichter.finance.websync.institute.barclays.InstitutOptions_Tg;
import de.derrichter.finance.websync.institute.bwbank.InstitutOptions_MercedesCard;
import de.derrichter.finance.websync.institute.bwbank.InstitutOptions_PAYBACKVisa;
import de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_AudiBank;
import de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_SeatBank;
import de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_SkodaBank;
import de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_VolkswagenBank;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.advanziabank.Collector;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.barclays.Collector_Kk;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.barclays.Collector_Tg;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.ingdiba.Transfer;
import de.derrichter.hibiscus.mashup.crossover.websync.institute.paypal.ApiCollector;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.util.ApplicationException;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public class MashupChecker {
   private static List<Class<?>> WebSyncInstitutParameters;
   private static List<KontoSyncHandler> PinTanWebCollectors;
   private static List<KontoSyncHandler> ApiWebCollectors;
   private static List<KontoSyncHandler> PinTanWebTransfers;

   public static List<Class<?>> getWebSyncInstituteParameter() {
      if (WebSyncInstitutParameters == null) {
         WebSyncInstitutParameters = new ArrayList<>();
         // Fork 1.0.24: ADAC Visa, LBB Visa, Miles & More und die spanische Openbank nicht mehr wählbar, ihre Anmeldeseiten gibt es nicht mehr (Issue #54); Fork 1.0.25: Code entfernt
         WebSyncInstitutParameters.add(InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.akbank.InstitutOptions.class);
         // Fork 1.0.24: Amazon VISA (Zinia)
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.amazonzinia.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.americanexpress.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_AudiBank.class);
         // Fork 1.0.24: Bank Norwegian (Issue #51)
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.banknorwegian.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.bankofscotland.InstitutOptions.class);
         // Fork 1.0.24: BBVA
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.bbva.InstitutOptions.class);
         // Fork 1.0.22: C24 Bank
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.c24.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_Tg.class);
         // Fork 1.0.20: Consors Finanz wählbar
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.consorsfinanzbnpparibas.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.crediteuropebank.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.dabbnpparibas.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.dkbvisa.InstitutOptions.class);
         // Fork 1.0.27: DWS-Altersvorsorge (Issue #77)
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.dwsaltersvorsorge.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.hanseaticbank.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_free.class);
         WebSyncInstitutParameters.add(InstitutOptions_gebuehrenfrei.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.ikanobank.InstitutOptions.class);
         // Fork 1.0.26: Ikea Family Visa (Issue #75)
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.ikeafamilyvisa.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.ingdiba.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.leaseplanbank.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_MercedesCard.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.n26.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_PAYBACKVisa.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.paypal.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.postbanktask.InstitutOptions.class);
         // Fork 1.0.24: Revolut Business über die API
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.revolut.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.suresse.InstitutOptions.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.tfbank.InstitutOptions.class);
         // Fork 1.0.24: Trade Republic
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.traderepublic.InstitutOptions.class);
         // Fork 1.0.24: Bausparkasse Schwäbisch Hall
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.schwaebischhall.InstitutOptions.class);
         WebSyncInstitutParameters.add(InstitutOptions_SeatBank.class);
         WebSyncInstitutParameters.add(InstitutOptions_SkodaBank.class);
         WebSyncInstitutParameters.add(InstitutOptions_VolkswagenBank.class);
         WebSyncInstitutParameters.add(de.derrichter.finance.websync.institute.weltsparen.InstitutOptions.class);
      }

      return WebSyncInstitutParameters;
   }

   public static List<KontoSyncHandler> getPinTanWebSyncCollectors() {
      if (PinTanWebCollectors == null) {
         PinTanWebCollectors = new ArrayList<>();
         PinTanWebCollectors.add(new Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.akbank.Collector());
         // Fork 1.0.24: Amazon VISA (Zinia)
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.amazonzinia.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.americanexpress.Collector());
         // Fork 1.0.24: Bank Norwegian (Issue #51)
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.banknorwegian.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.bankofscotland.Collector());
         // Fork 1.0.24: BBVA
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.bbva.Collector());
         // Fork 1.0.22: C24 Bank
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.c24.Collector());
         PinTanWebCollectors.add(new Collector_Kk());
         PinTanWebCollectors.add(new Collector_Tg());
         // Fork 1.0.20: Consors Finanz wählbar
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.consorsfinanzbnpparibas.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.crediteuropebank.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.dabbnpparibas.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.dkbvisa.Collector());
         // Fork 1.0.27: DWS-Altersvorsorge (Issue #77)
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.dwsaltersvorsorge.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.hanseaticbank.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.ikanobank.Collector());
         // Fork 1.0.26: Ikea Family Visa (Issue #75)
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.ikeafamilyvisa.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.ingdiba.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.leaseplanbank.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.n26.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.bwbank.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.postbanktask.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.santanderconsumerbank.Collector());
         // Fork 1.0.24: Bausparkasse Schwäbisch Hall
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.schwaebischhall.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.tfbank.Collector());
         // Fork 1.0.24: Trade Republic
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.traderepublic.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.volkswagenfinancialservices.Collector());
         PinTanWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.weltsparen.Collector());
      }

      return PinTanWebCollectors;
   }

   public static List<KontoSyncHandler> getApiWebSyncCollectors() {
      if (ApiWebCollectors == null) {
         ApiWebCollectors = new ArrayList<>();
         ApiWebCollectors.add(new ApiCollector());
         ApiWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.suresse.Collector());
         // Fork 1.0.24: Revolut Business über die API
         ApiWebCollectors.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.revolut.Collector());
      }

      return ApiWebCollectors;
   }

   public static List<KontoSyncHandler> getPinTanWebTransfers() {
      if (PinTanWebTransfers == null) {
         PinTanWebTransfers = new ArrayList<>();
         PinTanWebTransfers.add(new Transfer());
         PinTanWebTransfers.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.n26.Transfer());
         PinTanWebTransfers.add(new de.derrichter.hibiscus.mashup.crossover.websync.institute.santanderconsumerbank.Transfer());
      }

      return PinTanWebTransfers;
   }

   public static KontoSyncHandler getWebSyncAbruf(Konto konto) throws RemoteException, ApplicationException {
      KontoSyncHandler checkPinTanWebCollectors = getMatchingWebSyncAbruf(konto, getPinTanWebSyncCollectors());
      if (checkPinTanWebCollectors != null) {
         return checkPinTanWebCollectors;
      }

      KontoSyncHandler checkApiCollectors = getMatchingWebSyncAbruf(konto, getApiWebSyncCollectors());
      return checkApiCollectors != null ? checkApiCollectors : null;
   }

   public static KontoSyncHandler getWebSyncTransfer(Konto konto) throws RemoteException, ApplicationException {
      KontoSyncHandler checkPinTanWebTransfer = getMatchingWebSyncAbruf(konto, getPinTanWebTransfers());
      return checkPinTanWebTransfer != null ? checkPinTanWebTransfer : null;
   }

   private static KontoSyncHandler getMatchingWebSyncAbruf(Konto konto, List<KontoSyncHandler> list) throws RemoteException, ApplicationException {
      if (konto == null) {
         return null;
      }

      for (KontoSyncHandler Backend : list) {
         if (Backend.isSupported(konto)) {
            return Backend;
         }
      }

      return null;
   }
}
