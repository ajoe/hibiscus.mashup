/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): Speichert vorgemerkte Umsätze in Hibiscus und ersetzt sie bei jedem Abruf. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBService;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.messaging.ImportMessage;
import de.willuhn.jameica.hbci.messaging.ObjectDeletedMessage;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.messaging.Message;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;

/**
 * Vorgemerkte Umsätze, die im Kontostand der Bank schon enthalten sind. Wie beim HBCI-Abruf von Hibiscus tragen sie das Kennzeichen
 * {@link Umsatz#FLAG_NOTBOOKED} und den Saldo 0. Ihr Text und ihr Datum können sich bis zur Buchung ändern, deshalb verschwinden sie vor jedem
 * Abruf und werden danach neu gespeichert. {@link DataWorker} sieht nur gebuchte Umsätze und einen Kontostand ohne die vorgemerkten.
 */
public final class VorgemerkteUmsaetze {
   private static final int MAX_ZWECK = 255;

   private VorgemerkteUmsaetze() {
   }

   /** @return ob vorgemerkte Umsätze in Hibiscus gespeichert werden sollen (Hibiscus-Einstellung, Standard: ja) */
   public static boolean isErwuenscht() {
      return Application.getPluginLoader().getPlugin(HBCI.class).getResources().getSettings().getBoolean("umsatz.fetchnotbooked", true);
   }

   /** Löscht die beim letzten Abruf gespeicherten vorgemerkten Umsätze und nimmt sie aus dem Kontostand heraus. */
   public static void entferne(Konto konto) throws RemoteException, ApplicationException {
      entferne(konto, VorgemerkteUmsaetze::sende);
   }

   /** Wie {@link #entferne(Konto)} für Banken, deren Kontostand die vorgemerkten Umsätze nicht enthält: Der Kontostand bleibt, wie er ist. */
   public static void entferneOhneSaldo(Konto konto) throws RemoteException, ApplicationException {
      loesche(konto, VorgemerkteUmsaetze::sende);
   }

   static void entferne(Konto konto, Consumer<Message> melder) throws RemoteException, ApplicationException {
      aendereSaldo(konto, loesche(konto, melder).negate());
   }

   /** @return Summe der gelöschten Umsätze */
   static BigDecimal loesche(Konto konto, Consumer<Message> melder) throws RemoteException, ApplicationException {
      List<Umsatz> alte = new ArrayList<>();
      DBIterator<?> umsaetze = konto.getUmsaetze();
      while (umsaetze.hasNext()) {
         Umsatz umsatz = (Umsatz)umsaetze.next();
         if (umsatz.hasFlag(Umsatz.FLAG_NOTBOOKED)) {
            alte.add(umsatz);
         }
      }

      BigDecimal summe = BigDecimal.ZERO;
      for (Umsatz umsatz : alte) {
         summe = summe.add(BigDecimal.valueOf(umsatz.getBetrag()));
         String id = umsatz.getID();
         umsatz.delete();
         melder.accept(new ObjectDeletedMessage(umsatz, id));
      }
      return summe;
   }

   /** Speichert die aktuellen vorgemerkten Umsätze (neueste zuerst) und nimmt sie in den Kontostand auf. */
   public static void speichere(Konto konto, List<Umsatztabelle.Buchung> vorgemerkte) throws RemoteException, ApplicationException {
      speichere(konto, vorgemerkte, Settings.getDBService(), VorgemerkteUmsaetze::sende);
   }

   /** Wie {@link #speichere(Konto, List)} für Banken, deren Kontostand die vorgemerkten Umsätze nicht enthält. */
   public static void speichereOhneSaldo(Konto konto, List<Umsatztabelle.Buchung> vorgemerkte) throws RemoteException, ApplicationException {
      lege(konto, vorgemerkte, Settings.getDBService(), VorgemerkteUmsaetze::sende);
   }

   static void speichere(
      Konto konto, List<Umsatztabelle.Buchung> vorgemerkte, DBService datenbank, Consumer<Message> melder
   ) throws RemoteException, ApplicationException {
      lege(konto, vorgemerkte, datenbank, melder);
      if (aendereSaldo(konto, Umsatztabelle.summe(vorgemerkte))) {
         melder.accept(new SaldoMessage(konto));
      }
   }

   static void lege(
      Konto konto, List<Umsatztabelle.Buchung> vorgemerkte, DBService datenbank, Consumer<Message> melder
   ) throws RemoteException, ApplicationException {
      for (int i = vorgemerkte.size() - 1; i >= 0; i--) {
         Umsatz umsatz = fuelle((Umsatz)datenbank.createObject(Umsatz.class, null), konto, vorgemerkte.get(i));
         umsatz.store();
         melder.accept(new ImportMessage(umsatz));
      }
      Logger.info("Vorgemerkte Umsätze gespeichert: " + vorgemerkte.size());
   }

   private static boolean aendereSaldo(Konto konto, BigDecimal betrag) throws RemoteException, ApplicationException {
      if (betrag.signum() == 0 || konto.getSaldoDatum() == null) {
         return false;
      }
      konto.setSaldo(BigDecimal.valueOf(konto.getSaldo()).add(betrag).setScale(2, RoundingMode.HALF_UP).doubleValue());
      konto.store();
      return true;
   }

   private static Umsatz fuelle(Umsatz umsatz, Konto konto, Umsatztabelle.Buchung buchung) throws RemoteException {
      umsatz.setKonto(konto);
      umsatz.setFlags(Umsatz.FLAG_NOTBOOKED);
      umsatz.setSaldo(0.0);
      umsatz.setDatum(datum(buchung.datum()));
      umsatz.setValuta(datum(buchung.valuta()));
      umsatz.setBetrag(buchung.betrag().doubleValue());
      umsatz.setArt(buchung.art());
      umsatz.setZweck(buchung.zweck().substring(0, Math.min(buchung.zweck().length(), MAX_ZWECK)));
      umsatz.setGegenkontoName(buchung.gegenkontoName());
      umsatz.setGegenkontoNummer(buchung.gegenkontoIban());
      return umsatz;
   }

   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // Hibiscus erwartet java.util.Date
   private static Date datum(LocalDate tag) {
      return Date.from(tag.atStartOfDay(ZoneId.systemDefault()).toInstant());
   }

   private static void sende(Message nachricht) {
      Application.getMessagingFactory().sendMessage(nachricht);
   }
}
