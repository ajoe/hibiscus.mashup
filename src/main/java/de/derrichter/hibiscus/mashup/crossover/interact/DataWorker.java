/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle; // Fork 1.0.24
import de.derrichter.hibiscus.mashup.tools.MigrationTools;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.HBCIProperties;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.messaging.ImportMessage;
import de.willuhn.jameica.hbci.messaging.ObjectChangedMessage;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.hbci.server.VerwendungszweckUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class DataWorker {
   private static ArrayList<String> institutWithNoCollectTransactions = null;
   private static boolean collectTransData = true;

   public static String getSimpleFromDate(Konto konto, ProgressMonitor monitor, boolean ctx_umsatz, long maxDataSyncTimeDif) throws Exception {
      try {
         if (ctx_umsatz) {
            Logger.debug("Default-Zeitzone = " + TimeZone.getDefault().getID());
            Logger.debug("user.timezone = " + System.getProperty("user.timezone"));
            Logger.debug(
               "maxDataSyncTimeDif = "
                  + maxDataSyncTimeDif
                  + " miliSec | ="
                  + maxDataSyncTimeDif / 1000L / 60L / 60L
                  + " Hour(s) | ="
                  + maxDataSyncTimeDif / 1000L / 60L / 60L / 24L
                  + " Day(s) | "
                  + maxDataSyncTimeDif / 1000L / 60L / 60L / 24L / 365L
                  + " Year(s)"
            );
            DateTimeFormatter gerDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            Logger.debug("gerDateFormat = " + String.valueOf(gerDateFormat));
            LocalDateTime fromDate = null;
            LocalDateTime dateNow = LocalDateTime.now();
            Logger.debug("dateNow = " + String.valueOf(dateNow));
            collectTransData = true;
            if (MigrationTools.isKnownKontoDetail(konto.getBLZ(), getInstitutWithNoCollectTransactions())) {
               fromDate = dateNow;
               monitor.log("INFO: Dieses Konto ist ein reines Saldo-Konto als Grundlage für den Geschäftsvorfall 'SEPA-Einzelüberweisung'");
               monitor.log("INFO: Es werden daher hier keine Umsätze abgerufen. Verwenden Sie hierzu ein HBCI-Konto.");
               Logger.info("Dieses Konto ist ein reines Saldo-Konto als Grundlage für den Geschäftsvorfall 'SEPA-Einzelüberweisung'");
               Logger.info("Es werden daher hier keine Umsätze abgerufen. Verwenden Sie hierzu ein HBCI-Konto.");
               collectTransData = false;
            } else if (isToDoFullSync(konto)) {
               fromDate = dateNow.minus(maxDataSyncTimeDif, ChronoUnit.MILLIS);
               Logger.debug("fromDate = " + String.valueOf(fromDate));
               monitor.log("Sie benutzen dieses Konto das erste Mal in Hibiscus oder der Saldo und das Datum wurden zurückgesetzt ...");
               monitor.log("... es werden daher nun alle möglichen Umsätze abgerufen ...");
               Logger.info("Sie benutzen dieses Konto das erste Mal in Hibiscus oder der Saldo und das Datum wurden zurückgesetzt ...");
               Logger.info("... es werden daher nun alle möglichen Umsätze abgerufen ...");
            } else {
               LocalDateTime maxSyncDate = dateNow.minus(maxDataSyncTimeDif, ChronoUnit.MILLIS);
               LocalDateTime lastCallHibiscus = LocalDateTime.ofInstant(Instant.ofEpochMilli(konto.getSaldoDatum().getTime()), ZoneId.systemDefault());
               LocalDateTime lastCall = null;
               if (lastCallHibiscus.isBefore(maxSyncDate)) {
                  lastCall = maxSyncDate;
                  Logger.info(
                     "Letztes Updatedatum (Kontosaldo-Aktualisierung): "
                        + lastCall.format(gerDateFormat)
                        + " liegt vor dem maximalem Abrufdatum! Setze daher: "
                        + maxSyncDate.format(gerDateFormat)
                  );
                  fromDate = lastCall;
               } else if (lastCallHibiscus != null) {
                  lastCall = lastCallHibiscus;
                  Logger.debug("Letztes Updatedatum (Kontosaldo-Aktualisierung): " + lastCall.format(gerDateFormat));
                  fromDate = lastCall;
                  if (lastCall.minus(14L, ChronoUnit.DAYS).isAfter(maxSyncDate)) {
                     fromDate = lastCall.minus(14L, ChronoUnit.DAYS);
                  }
               }
            }

            String fromDateSimple = fromDate.format(gerDateFormat);
            if (collectTransData) {
               Logger.debug("fromDateSimple = " + fromDateSimple);
               String dateNowSimple = dateNow.format(gerDateFormat);
               Logger.debug("dateNowSimple = " + dateNowSimple);
               Logger.info("Suche Umsätze im Zeitraum vom " + fromDateSimple + " bis " + dateNowSimple + " und lese diese aus ...");
               monitor.log("Suche Umsätze im Zeitraum vom " + fromDateSimple + " bis " + dateNowSimple + " und lese diese aus ...");
            }

            return fromDateSimple;
         } else {
            return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
         }
      } catch (Exception error) {
         throw new ApplicationException("Ermitteln des Abrufdatum fehlerhaft! Stacktrace: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static boolean isNotToCollectTrans(Konto konto) throws Exception {
      boolean doNotCollect = false;
      MigrationTools.isKnownKontoDetail(konto.getBLZ(), getInstitutWithNoCollectTransactions());

      return doNotCollect;
   }

   private static List<String> getInstitutWithNoCollectTransactions() {
      if (institutWithNoCollectTransactions == null) {
         institutWithNoCollectTransactions = new ArrayList<>();
         institutWithNoCollectTransactions.add("50010517");
      }

      return institutWithNoCollectTransactions;
   }

   public static boolean isToDoFullSync(Konto konto) throws Exception {
      boolean needFullSync = false;
      Date lastCallHibiscus = konto.getSaldoDatum();
      LocalDateTime lastCall = null;
      if (lastCallHibiscus != null) {
         lastCall = LocalDateTime.ofInstant(Instant.ofEpochMilli(lastCallHibiscus.getTime()), ZoneId.systemDefault());
      }

      DBIterator umsaetze = konto.getUmsaetze();
      int datasetCount = umsaetze.size();
      if (lastCall != null && datasetCount != 0) {
         needFullSync = false;
      } else {
         needFullSync = true;
      }

      return needFullSync;
   }

   public static void syncDataAndAccount(
      ArrayList transactionDataList,
      Konto konto,
      ProgressMonitor monitor,
      boolean ctx_saldo,
      boolean ctx_umsatz,
      String institutAlias,
      String institutCharacteristics
   ) throws Exception {
      boolean isSelfException = false;

      try {
         Logger.debug("Funktion DataWorker.syncDataAndAccount wurde aufgerufen ...");
         Logger.trace("Original-Wert für Saldo aus dem übergebenen Array: " + String.valueOf(((ArrayList)transactionDataList.get(4)).get(1)));
         Logger.trace("Original-Wert für verfügbarer Saldo aus dem übergebenen Array: " + String.valueOf(((ArrayList)transactionDataList.get(5)).get(1)));
         double saldo = StringCharUtils.mathRound((Double)((ArrayList)transactionDataList.get(4)).get(1), 2);
         double availableAmount = Double.NaN;
         if (!String.valueOf(((ArrayList)transactionDataList.get(5)).get(1)).equals("NaN")) {
            availableAmount = StringCharUtils.mathRound((Double)((ArrayList)transactionDataList.get(5)).get(1), 2);
         }

         double unbookedAmount = StringCharUtils.mathRound((Double)((ArrayList)transactionDataList.get(6)).get(1), 2);
         Logger.trace("Saldo aus dem generiertem Kontoauszug: " + saldo);
         int transCount = 0;
         int newTransCount = 0;
         int oldTransCount = 0;
         int fusionTransCount = 0;
         boolean saldoInfo = false;
         boolean newSaldo = false;
         boolean givenSaldoGet = false;
         double givenKontoSaldo = StringCharUtils.mathRound(konto.getSaldo(), 2);
         Date lastCall = konto.getSaldoDatum();
         boolean isFullSync = isToDoFullSync(konto);
         Logger.debug("letzte Kontoasaldo-Aktualisierung: " + lastCall);
         Date lastUmsatzDatum = SysUtils.getDate(1931, 0, 1);
         String metaIdentifier = StringCharUtils.createMD5Hash(
            konto.getKontonummer() + "-" + konto.getKundennummer() + "-" + konto.getUnterkonto()
         );
         Double givenSaldo = StringCharUtils.mathRound(saldo, 2);
         Logger.trace("Saldo der nun zur Verarbeitung weiter verwendet wird: " + givenSaldo);
         // Fork 1.0.10: Hinweis, Code unverändert: givenSaldoGet ist ab hier immer true, weil der Saldo aus dem
         // Kontoauszug stets übernommen wird. Alle Abfragen auf !givenSaldoGet greifen deshalb nie (u. a. der Zweig
         // "Der Saldo des Kontoauszuges ist nicht angegeben" bei leerem Konto und "Letzter Zwischensaldo neu gesetzt
         // mit Kontosaldo"); "givenSaldoGet && ..." entspricht der Bedingung allein.
         givenSaldoGet = true;
         DBIterator storedTransactions = konto.getUmsaetze();
         int storedTransCount = konto.getNumUmsaetze();
         Umsatz storedTransObject = null;
         Double storedTransSaldo = null;
         Double storedTransAmount = null;
         Logger.debug("Ausgelesene Anzahl der vorhandenen Umsätze im Konto: " + storedTransCount);
         if (storedTransCount != 0) {
            storedTransObject = (Umsatz)storedTransactions.next();
            String[] lastUmsatzDateArray = storedTransObject.getDatum().toString().split("-");
            Logger.trace("Ausgelesenes Datum des letzten Umsatzes: " + storedTransObject.getDatum().toString());
            lastUmsatzDatum = SysUtils.getDate(
               Integer.parseInt(lastUmsatzDateArray[0], 10), Integer.parseInt(lastUmsatzDateArray[1], 10) - 1, Integer.parseInt(lastUmsatzDateArray[2], 10)
            );
            Logger.trace("Datum des letzten Umsatzes: " + lastUmsatzDatum);
            storedTransAmount = storedTransObject.getBetrag();
            Logger.trace("Betrag des letzten Umsatzes: " + storedTransAmount);
            storedTransSaldo = storedTransObject.getSaldo();
            Logger.trace("Saldo des letzten Umsatzes: " + storedTransSaldo);
         } else {
            storedTransSaldo = 0.0;
         }

         for (int x = 0; x < 12; x++) {
            transactionDataList.remove(0);
         }

         String transactionIsComming = "FALSE";
         String kontoHasRightSaldo = "TRUE";
         if (ctx_umsatz) {
            try {
               monitor.setPercentComplete(60);
               if (!institutCharacteristics.contains("inclInterBalace")) {
                  double sumSaldo = 0.0;
                  double teilSaldo = 0.0;

                  for (int i = 0; i < transactionDataList.size(); i++) {
                     Umsatz newTransToCheckAndSave = (Umsatz)Settings.getDBService().createObject(Umsatz.class, null);
                     newTransToCheckAndSave.setKonto(konto);
                     newTransToCheckAndSave.setDatum((Date)((ArrayList)transactionDataList.get(i)).get(0));
                     newTransToCheckAndSave.setValuta((Date)((ArrayList)transactionDataList.get(i)).get(1));
                     newTransToCheckAndSave.setBetrag((Double)((ArrayList)transactionDataList.get(i)).get(2));
                     newTransToCheckAndSave.setSaldo((Double)((ArrayList)transactionDataList.get(i)).get(3));
                     newTransToCheckAndSave.setArt((String)((ArrayList)transactionDataList.get(i)).get(5));
                     int purpLenght = ((String)((ArrayList)transactionDataList.get(i)).get(6)).length();
                     int endCutIndex = 0;
                     if (purpLenght <= 255) {
                        endCutIndex = purpLenght;
                     } else {
                        endCutIndex = 255;
                     }

                     newTransToCheckAndSave.setZweck(((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(0, endCutIndex));
                     if (purpLenght > 255) {
                        if (purpLenght <= 290) {
                           endCutIndex = purpLenght;
                        } else {
                           endCutIndex = 290;
                        }

                        newTransToCheckAndSave.setZweck2(((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(255, endCutIndex));
                     }

                     if (purpLenght > 290) {
                        newTransToCheckAndSave.setWeitereVerwendungszwecke(
                           VerwendungszweckUtil.rewrap(
                              HBCIProperties.HBCI_TRANSFER_USAGE_DB_MAXLENGTH,
                              new String[]{((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(290, endCutIndex)}
                           )
                        );
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(9))) {
                        newTransToCheckAndSave.setGegenkontoName((String)((ArrayList)transactionDataList.get(i)).get(9));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(7))) {
                        String transDataNr7 = (String)((ArrayList)transactionDataList.get(i)).get(7);
                        if (transDataNr7.length() > 40) {
                           transDataNr7 = transDataNr7.substring(0, 40);
                        }

                        newTransToCheckAndSave.setGegenkontoNummer(transDataNr7);
                     } else if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(10))) {
                        String transDataNr10 = (String)((ArrayList)transactionDataList.get(i)).get(10);
                        if (transDataNr10.length() > 40) {
                           transDataNr10 = transDataNr10.substring(0, 40);
                        }

                        newTransToCheckAndSave.setGegenkontoNummer(transDataNr10);
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(8))) {
                        newTransToCheckAndSave.setGegenkontoBLZ((String)((ArrayList)transactionDataList.get(i)).get(8));
                     } else if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(11))
                        && StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(7))) {
                        newTransToCheckAndSave.setGegenkontoBLZ((String)((ArrayList)transactionDataList.get(i)).get(11));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(12))) {
                        String transDataNr12 = ((String)((ArrayList)transactionDataList.get(i)).get(12))
                           .substring(0, Math.min(((String)((ArrayList)transactionDataList.get(i)).get(12)).length(), 999));
                        if (((String)((ArrayList)transactionDataList.get(i)).get(10)).length() > 40) {
                           transDataNr12 = transDataNr12 + "\n\nVollständige Gegenkontonummer:\n" + (String)((ArrayList)transactionDataList.get(i)).get(10);
                        }

                        newTransToCheckAndSave.setKommentar(transDataNr12);
                     } else if (((String)((ArrayList)transactionDataList.get(i)).get(10)).length() > 40) {
                        newTransToCheckAndSave.setKommentar("Vollständige Gegenkontonummer:\n" + (String)((ArrayList)transactionDataList.get(i)).get(10));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(13))) {
                        newTransToCheckAndSave.setPrimanota((String)((ArrayList)transactionDataList.get(i)).get(13));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(14))) {
                        newTransToCheckAndSave.setCustomerRef((String)((ArrayList)transactionDataList.get(i)).get(14));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(15))) {
                        newTransToCheckAndSave.setEndToEndId((String)((ArrayList)transactionDataList.get(i)).get(15));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(16))) {
                        newTransToCheckAndSave.setMandateId((String)((ArrayList)transactionDataList.get(i)).get(16));
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(17))) {
                        newTransToCheckAndSave.setTransactionId((String)((ArrayList)transactionDataList.get(i)).get(17));
                     }

                     if (Boolean.TRUE.equals(((ArrayList)transactionDataList.get(i)).get(19)) // Fork 1.0.24: vom Abruf als gespeichert markiert (Issue #21)
                        || storedTransactions.contains(newTransToCheckAndSave) != null) {
                        Logger.debug(
                           "newTransToCheck-Umsatz aus Original-Zeile "
                              + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                              + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da bereits vorhanden ..."
                        );
                        ((ArrayList)transactionDataList.get(i)).set(19, Boolean.TRUE);
                     } else {
                        boolean fusionUmsatzExist = false;
                        if (!isFullSync
                           && (institutCharacteristics.contains("needTransPurpFusion") || institutCharacteristics.contains("needTransDateAndOrValutaFusion"))) {
                           storedTransactions.begin();

                           for (int f = 0; f < storedTransCount; f++) {
                              Umsatz ifExistTransOrToCheckIfFusion = (Umsatz)storedTransactions.next();
                              if (StringCharUtils.isNullOrEmptyOrNothing(ifExistTransOrToCheckIfFusion.getZweck())) {
                                 ifExistTransOrToCheckIfFusion.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                                 newTransToCheckAndSave.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(ifExistTransOrToCheckIfFusion.getZweck2())) {
                                 ifExistTransOrToCheckIfFusion.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                                 newTransToCheckAndSave.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(ifExistTransOrToCheckIfFusion.getGegenkontoName())) {
                                 ifExistTransOrToCheckIfFusion.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoName())) {
                                 newTransToCheckAndSave.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(ifExistTransOrToCheckIfFusion.getGegenkontoNummer())) {
                                 ifExistTransOrToCheckIfFusion.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                                 newTransToCheckAndSave.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(ifExistTransOrToCheckIfFusion.getGegenkontoBLZ())) {
                                 ifExistTransOrToCheckIfFusion.setGegenkontoBLZ("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 newTransToCheckAndSave.setGegenkontoBLZ("");
                              }

                              if (institutCharacteristics.contains("needTransPurpFusion")) {
                                 if (ifExistTransOrToCheckIfFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                    && ifExistTransOrToCheckIfFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                    && Arrays.toString(ifExistTransOrToCheckIfFusion.getWeitereVerwendungszwecke())
                                       .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                    && ifExistTransOrToCheckIfFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                    && ifExistTransOrToCheckIfFusion.getDatum().getTime() == newTransToCheckAndSave.getDatum().getTime()
                                    && ifExistTransOrToCheckIfFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                    Logger.debug(
                                       "newTransToCheck aus Original-Zeile "
                                          + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                          + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da dieser wohl bereits fusioniert wurde ..."
                                    );
                                    fusionUmsatzExist = true;
                                 }
                              } else if (institutCharacteristics.contains("needTransDateAndOrValutaFusion")
                                 && ifExistTransOrToCheckIfFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                 && ifExistTransOrToCheckIfFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                 && Arrays.toString(ifExistTransOrToCheckIfFusion.getWeitereVerwendungszwecke())
                                    .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                 && ifExistTransOrToCheckIfFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                 && ifExistTransOrToCheckIfFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                                 && ifExistTransOrToCheckIfFusion.getDatum().getTime() <= newTransToCheckAndSave.getDatum().getTime()
                                 && newTransToCheckAndSave.getValuta().getTime() - ifExistTransOrToCheckIfFusion.getDatum().getTime() <= 345600000L
                                 && SysUtils.getWeekDay(ifExistTransOrToCheckIfFusion.getValuta()) != 7
                                 && SysUtils.getWeekDay(ifExistTransOrToCheckIfFusion.getValuta()) != 1
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 Logger.debug(
                                    "newTransToCheck aus Original-Zeile "
                                       + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                       + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da dieser wohl bereits fusioniert wurde ..."
                                 );
                                 fusionUmsatzExist = true;
                              }

                              if (institutCharacteristics.contains("needTransPurpFusion")) {
                                 if (ifExistTransOrToCheckIfFusion.getDatum().getTime() == newTransToCheckAndSave.getDatum().getTime()
                                    && ifExistTransOrToCheckIfFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                                    && ifExistTransOrToCheckIfFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                    && newTransToCheckAndSave.getZweck().contains(ifExistTransOrToCheckIfFusion.getZweck())
                                    && (
                                       !ifExistTransOrToCheckIfFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                          || !ifExistTransOrToCheckIfFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                          || !Arrays.toString(ifExistTransOrToCheckIfFusion.getWeitereVerwendungszwecke())
                                             .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                    )
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                    && ifExistTransOrToCheckIfFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                    Logger.debug(
                                       "newTransToCheck aus Original-Zeile "
                                          + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                          + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da wohl bereits forhanden und gleich fusioniert wird ..."
                                    );
                                    fusionUmsatzExist = true;
                                 }
                              } else if (institutCharacteristics.contains("needTransDateAndOrValutaFusion")
                                 && (
                                    ifExistTransOrToCheckIfFusion.getDatum().getTime() != newTransToCheckAndSave.getDatum().getTime()
                                       || ifExistTransOrToCheckIfFusion.getValuta().getTime() != newTransToCheckAndSave.getValuta().getTime()
                                 )
                                 && ifExistTransOrToCheckIfFusion.getDatum().getTime() == ifExistTransOrToCheckIfFusion.getValuta().getTime()
                                 && ifExistTransOrToCheckIfFusion.getValuta().getTime() < newTransToCheckAndSave.getValuta().getTime()
                                 && ifExistTransOrToCheckIfFusion.getDatum().getTime() <= newTransToCheckAndSave.getDatum().getTime()
                                 && ifExistTransOrToCheckIfFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                 && ifExistTransOrToCheckIfFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                 && ifExistTransOrToCheckIfFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                 && Arrays.toString(ifExistTransOrToCheckIfFusion.getWeitereVerwendungszwecke())
                                    .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                 && newTransToCheckAndSave.getValuta().getTime() - ifExistTransOrToCheckIfFusion.getDatum().getTime() <= 345600000L
                                 && SysUtils.getWeekDay(newTransToCheckAndSave.getValuta()) != 7
                                 && SysUtils.getWeekDay(newTransToCheckAndSave.getValuta()) != 1
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                 && ifExistTransOrToCheckIfFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 Logger.debug(
                                    "newTransToCheck-Umsatz aus Original-Zeile "
                                       + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                       + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da wohl bereits forhanden und gleich fusioniert wird ..."
                                 );
                                 fusionUmsatzExist = true;
                              }
                           }
                        }

                        if (!fusionUmsatzExist) {
                           if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() < lastUmsatzDatum.getTime()) {
                              Logger.debug(
                                 "newTransToCheck-Umsatz aus Original-Zeile "
                                    + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                    + ". fliest 'NICHT' in die checkumsatz-Summenberechnung mit ein da älter als letzter Umsatz ..."
                              );
                              oldTransCount++;
                           } else {
                              Logger.trace(
                                 "newTransToCheck-Umsatz aus Original-Zeile "
                                    + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                    + ". fliest nun in die checkumsatz-Summenberechnung mit ein da nicht vorhanden, kein bereits fusionierter vorhanden und jünger als letzter Umsatz ..."
                              );
                              teilSaldo = (Double)((ArrayList)transactionDataList.get(i)).get(2);
                              sumSaldo += teilSaldo;
                              sumSaldo = StringCharUtils.mathRound(sumSaldo, 2);
                              newSaldo = true;
                              newTransCount++;
                           }
                        }
                     }
                  }

                  Logger.debug("Es sind neue Umsätze seit dem letzen Umsatz vorhanden: " + newSaldo);
                  Logger.debug("Die Summe aller neuen Umsätze seit letztem Umsatz beträgt: " + sumSaldo);
                  Double checkSaldo_LU_SS = null;
                  Double checkSaldo_KS_SS = null;
                  if (storedTransCount != 0) {
                     Double amount = storedTransSaldo + sumSaldo;
                     checkSaldo_LU_SS = StringCharUtils.mathRound(amount, 2);
                     Logger.debug("Summe des Saldo vom letzen Umsatz und der Summe aller neuen Umsätze seit letztem Umsatz: " + checkSaldo_LU_SS);
                     Double amount2 = konto.getSaldo() + sumSaldo;
                     checkSaldo_KS_SS = StringCharUtils.mathRound(amount2, 2);
                     Logger.debug("Summe des Saldo vom Konto und der Summe aller neuen Umsätze seit letztem Umsatz: " + checkSaldo_KS_SS);
                  }

                  if (storedTransCount != 0 && lastCall != null) {
                     Logger.debug("Entwickler-Info: Vorbereitung darauf falls Buchungen fehlen oder Kontosaldo nicht aktuell ist ...");
                     transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                     Logger.debug("Entwickler-Info: aktueller Stand der Meta-Notiz von transactionIsComming zu Anfang: " + transactionIsComming);
                     kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                     Logger.debug("Entwickler-Info: aktueller Stand der Meta-Notiz von kontoHasRightSaldo zu Anfang: " + kontoHasRightSaldo);
                     if (givenSaldoGet && givenKontoSaldo == storedTransSaldo) {
                        Logger.debug("Entwickler-Info: Kontoauszug hat Saldo UND Kontosaldo ist gleich letzter Zwischensaldo ...");
                        konto.setMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        Logger.debug("Entwickler-Info: setze somit erstmal auf transactionIsComming: " + transactionIsComming);
                        konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                        kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                        Logger.debug("Entwickler-Info: setze somit erstmal auf kontoHasRightSaldo: " + kontoHasRightSaldo);
                     } else if (!transactionIsComming.equals("FALSE") && newTransCount > 0) {
                        Logger.debug("Entwickler-Info: Es wurden neue Buchungen erwartet, und nun sind neue eingetroffen ...");
                        konto.setMeta("transactionIsComming." + metaIdentifier, "TRUE");
                        transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        Logger.debug("Entwickler-Info: setze somit erstmal auf transactionIsComming: " + transactionIsComming);
                     }

                     if (newTransCount == 0 && givenKontoSaldo != givenSaldo && kontoHasRightSaldo.equals("TRUE")) {
                        double sumKontoNewCount = givenKontoSaldo + sumSaldo;
                        Logger.debug(
                           "Entwickler-Info: keine Umsätze; Kontosaldo["
                              + givenKontoSaldo
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]; Summe(Kontosaldo + gesamt neue Umsätze)["
                              + sumKontoNewCount
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]"
                        );
                        konto.setMeta("transactionIsComming." + metaIdentifier, new Date().toString());
                        transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        Logger.debug("Entwickler-Info: somit fehlen anscheinend Buchungen; setze transactionIsComming: " + transactionIsComming);
                     }

                     if (newTransCount > 0 && givenKontoSaldo == givenSaldo && StringCharUtils.mathRound(givenKontoSaldo + sumSaldo, 2) != givenSaldo) {
                        double sumKontoNewCount = givenKontoSaldo + sumSaldo;
                        Logger.debug(
                           "Entwickler-Info: min. ein Umsatz; Kontosaldo["
                              + givenKontoSaldo
                              + "] == Auszugssaldo["
                              + givenSaldo
                              + "]; Summe(Kontosaldo + gesamt neue Umsätze)["
                              + sumKontoNewCount
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]"
                        );
                        konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "FALSE");
                        kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                        Logger.debug("Entwickler-Info: somit ist anscheined der Auszugssaldo nicht aktuell; setze kontoHasRightSaldo: " + kontoHasRightSaldo);
                     }

                     if (newTransCount == 1
                        && givenKontoSaldo != givenSaldo
                        && StringCharUtils.mathRound(givenKontoSaldo + sumSaldo, 2) != givenSaldo
                        && !transactionIsComming.equals("TRUE")) {
                        double sumKontoNewCount = givenKontoSaldo + sumSaldo;
                        Logger.debug(
                           "Entwickler-Info: ein Umsatz; Kontosaldo["
                              + givenKontoSaldo
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]; Summe(Kontosaldo + gesamt neue Umsätze)["
                              + sumKontoNewCount
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]"
                        );
                        konto.setMeta("transactionIsComming." + metaIdentifier, new Date().toString());
                        transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        Logger.debug("Entwickler-Info: somit fehlen anscheinend Buchungen; setze transactionIsComming: " + transactionIsComming);
                     }

                     if (newTransCount > 1 && givenKontoSaldo != givenSaldo && StringCharUtils.mathRound(givenKontoSaldo + sumSaldo, 2) != givenSaldo) {
                        double sumKontoNewCount = givenKontoSaldo + sumSaldo;
                        Logger.debug(
                           "Entwickler-Info: zwei oder mehr Umsätze; Kontosaldo["
                              + givenKontoSaldo
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]; Summe(Kontosaldo + gesamt neue Umsätze)["
                              + sumKontoNewCount
                              + "] != Auszugssaldo["
                              + givenSaldo
                              + "]"
                        );
                        konto.setMeta("transactionIsComming." + metaIdentifier, new Date().toString());
                        konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "FALSE");
                        transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                        Logger.debug("Entwickler-Info: somit fehlen anscheinend Buchungen; setze transactionIsComming: " + transactionIsComming);
                        kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                        Logger.debug(
                           "Entwickler-Info: und/oder somit ist anscheined der Auszugssaldo nicht aktuell; setze kontoHasRightSaldo: " + kontoHasRightSaldo
                        );
                     }
                  } else {
                     Logger.debug(
                        "Entwickler-Info: Keine Umsätze im Konto vorhanden, setze daher den Fehlende-Buchungen-Check auf FALSE und Saldo-Richtig-Check auf TRUE"
                     );
                     konto.setMeta("transactionIsComming." + metaIdentifier, "FALSE");
                     transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
                     Logger.debug("Entwickler-Info: setze somit erstmal auf transactionIsComming: " + transactionIsComming);
                     konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                     kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                     Logger.debug("Entwickler-Info: setze somit erstmal auf kontoHasRightSaldo: " + kontoHasRightSaldo);
                  }

                  if (unbookedAmount != 0.0) {
                     saldo += unbookedAmount;
                     Logger.debug("ungebuchte Transaktionen vorhanden. Werden zur Zwischensaldoberechnung addiert ... Amount ist somit: " + saldo);
                  }

                  boolean makeAlternativeSaldos = false;

                  for (int i = 0; i < transactionDataList.size(); i++) {
                     if (givenKontoSaldo != 0.0
                        && storedTransCount > 0
                        // Fork 1.0.10: Wert- statt Objektvergleich (checkSaldo_KS_SS und givenSaldo sind Double); vorher immer
                        // true, sodass der Auszugssaldo auch dann als veraltet galt, wenn Kontosaldo + neue Umsätze ihn ergaben
                        && (givenSaldo == konto.getSaldo() || checkSaldo_KS_SS.doubleValue() != givenSaldo.doubleValue() || !givenSaldoGet)
                        && !saldoInfo
                        && newSaldo
                        && checkSaldo_LU_SS != givenKontoSaldo
                        && storedTransCount != 0
                        && kontoHasRightSaldo.equals("FALSE")
                        && transactionIsComming.equals("FALSE")) {
                        Logger.info(
                           "Der Saldo des Kontoauszuges ist nicht auf dem aktuellen Stand. Berechne Zwischensalden daher mit Summe(Kontosaldo, neuer Umsatz) ..."
                        );
                        monitor.log(
                           "Der Saldo des Kontoauszuges ist nicht auf dem aktuellen Stand. Berechne Zwischensalden daher mit Summe(Kontosaldo, neuer Umsatz) ..."
                        );
                        saldoInfo = true;
                        if (konto.getSaldo() != storedTransSaldo) {
                           String saldoInfoString = "\n   - gesetztes Kontosaldo ist:  "
                              + konto.getSaldo()
                              + "\n   - letzter Zwischensaldo ist: "
                              + storedTransSaldo
                              + "\n\nWerden noch Umsätze erwartet oder wurden von Ihnen manuell Umsätze gelöscht?\n\nWenn JA dann bestätigen Sie dies hier bitte ...\n[Berechnung anhand des letztem Zwischensaldo (Annahme Kontosaldo ist falsch, beinhaltet fehlenden Umsatz)]\n\nFalls NEIN dann bitte 'Nein' drücken ...\n[in diesem Fall wird der Zwischensaldo des letzten Umsatzes gleich Kontosaldo gesetzt (Annahme Kontosaldo ist richtig)]\n\nABER ACHTUNG!\nIn jedem Fall gilt und hat Vorang:\n   - Wissen Sie garantiert, dass der Kontosaldo richtig ist und z. B. 'nicht' vorgemerkt ist, drücken Sie auf 'Nein'\n   - Wissen Sie garantiert, dass der letzte Zwischensaldo richtig war bzw. ist, drücken Sie bitte auf 'Ja'\n\n";
                           String[] infoArray = new String[1];
                           String kontobezeichnung = null;
                           infoArray[0] = saldoInfoString;
                           if (!konto.getUnterkonto().contains("Anlage")
                              && !konto.getUnterkonto().contains("Spar")
                              && !konto.getUnterkonto().contains("Kredit")
                              && !konto.getUnterkonto().contains("Tages")
                              && !konto.getUnterkonto().contains("Giro")) {
                              kontobezeichnung = konto.getBezeichnung();
                           } else {
                              kontobezeichnung = konto.getBezeichnung() + " - (" + konto.getUnterkonto() + ")";
                           }

                           boolean userDelUmsatz = Application.getCallback()
                              .askUser(kontobezeichnung + "\nKontosaldo oder letzter Zwischensaldo nicht korrekt?! {0}", infoArray, false);
                           if (!userDelUmsatz) {
                              Logger.info(
                                 "Info-Warnung: Der Zwischensaldo des letzten Umsatzes entspricht nicht dem Kontosaldo. Wird daher angeglichen. Bitte auf Richtigkeit prüfen"
                              );
                              monitor.log(
                                 "Info-Warnung: Der Zwischensaldo des letzten Umsatzes entspricht nicht dem Kontosaldo. Wird daher angeglichen. Bitte auf Richtigkeit prüfen"
                              );
                              if (givenSaldoGet) {
                                 Logger.info("Letzter Zwischensaldo neu gesetzt mit Auszugssaldo-SumSaldo");
                                 storedTransObject.setSaldo(givenSaldo - sumSaldo);
                              } else {
                                 Logger.info("Letzter Zwischensaldo neu gesetzt mit Kontosaldo (da Auszugssaldo fehlt)");
                                 storedTransObject.setSaldo(konto.getSaldo());
                              }

                              storedTransObject.store();
                           } else if (userDelUmsatz) {
                              konto.setSaldo(StringCharUtils.mathRound(storedTransSaldo, 2));
                              konto.store();
                              Application.getMessagingFactory().sendMessage(new SaldoMessage(konto));
                              monitor.log("Saldo aktualisiert von Konto: " + konto.getBezeichnung());
                              givenKontoSaldo = StringCharUtils.mathRound(konto.getSaldo(), 2);
                           }
                        }

                        saldo = givenKontoSaldo + sumSaldo;
                        saldo = StringCharUtils.mathRound(saldo, 2);
                     } else if (storedTransCount == 0 && newSaldo && !givenSaldoGet && !saldoInfo) {
                        Logger.info("Der Saldo des Kontoauszuges ist nicht angegeben. Berechne Zwischensalden daher mit Summe(neue Umsätze) ...");
                        monitor.log("Der Saldo des Kontoauszuges ist nicht angegeben. Berechne Zwischensalden daher mit Summe(neue Umsätze) ...");
                        saldoInfo = true;
                        konto.setSaldo(StringCharUtils.mathRound(sumSaldo, 2));
                        double rawSaldo = konto.getSaldo();
                        saldo = StringCharUtils.mathRound(rawSaldo, 2);
                        givenSaldo = saldo;
                     }

                     if (!transactionIsComming.equals("FALSE") && !transactionIsComming.equals("TRUE") && storedTransCount != 0 && newTransCount > 0) {
                        Logger.debug("Da nun also anscheinend das Kontoauszugsaldo nicht aktuell ist ...");
                        Logger.debug(" ... und/oder eine Buchung oder mehrere Buchungen fehlen ...");
                        Logger.debug(" ... und/oder das Konto-Abrufdatum zurück gesetzt wurde, kommt gleich die alternative Zwischensummenberechnung");
                        makeAlternativeSaldos = true;
                        break;
                     }

                     makeAlternativeSaldos = false;
                     ((ArrayList)transactionDataList.get(i)).set(3, saldo);
                     saldo -= (Double)((ArrayList)transactionDataList.get(i)).get(2);
                     saldo = StringCharUtils.mathRound(saldo, 2);
                  }

                  if (makeAlternativeSaldos) {
                     Logger.info(
                        "Es existieren 'ungebuchte Transaktionen' ODER der 'Saldo des Kontoauszuges ist nicht aktuell' ODER das 'Konto-Abrufdatum wurde zurück gesetzt' ..."
                     );
                     Logger.info(" ... berechne Zwischensalden daher nun mit Summen(letzter Zwischensaldo, neuer Umsatz) ...");
                     monitor.log(
                        "Es existieren 'ungebuchte Transaktionen' ODER der 'Saldo des Kontoauszuges ist nicht aktuell' ODER das 'Konto-Abrufdatum wurde zurück gesetzt' ..."
                     );
                     monitor.log(" ... berechne Zwischensalden daher nun mit Summen(letzter Zwischensaldo, neuer Umsatz) ...");
                     saldo = storedTransSaldo;

                     for (int i = transactionDataList.size() - 1; i > -1; i--) {
                        Logger.trace(
                           "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: aktuelles lastUmsatzDatum inTime: "
                              + lastUmsatzDatum.getTime()
                        );
                        Logger.trace(
                           "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: aktuelles Belegdatum inTime:      "
                              + ((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime()
                        );
                        Logger.trace(
                           "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: aktueller lastUmsatzBetrag: "
                              + storedTransAmount
                        );
                        Logger.trace(
                           "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: aktueller Betrag          : "
                              + ((ArrayList)transactionDataList.get(i)).get(2)
                        );
                        if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() >= lastUmsatzDatum.getTime()
                           && !(Boolean)((ArrayList)transactionDataList.get(i)).get(19)) {
                           Logger.debug(
                              "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: Umsatz ist dran: "
                                 + ((ArrayList)transactionDataList.get(i)).get(0)
                                 + "\t"
                                 + ((ArrayList)transactionDataList.get(i)).get(2)
                                 + "\t"
                                 + ((ArrayList)transactionDataList.get(i)).get(6)
                           );
                           saldo = StringCharUtils.mathRound(saldo + (Double)((ArrayList)transactionDataList.get(i)).get(2), 2);
                           Logger.debug(
                              "Zwischensaldo-Berechnung fehlende Buchungen oder Kontoauszugsaldo nicht aktuell - Schleife: Saldo beim Setzen (gerundet): "
                                 + saldo
                           );
                           ((ArrayList)transactionDataList.get(i)).set(3, saldo);
                        }
                     }
                  }
               }

               for (int i = transactionDataList.size() - 1; i > -1; i--) {
                  double MonitorPercent = 70.0 + 29.0 / transactionDataList.size() * (transactionDataList.size() - i);
                  monitor.setPercentComplete((int)MonitorPercent);
                  Umsatz newTransToCheckAndSave = (Umsatz)Settings.getDBService().createObject(Umsatz.class, null);
                  newTransToCheckAndSave.setKonto(konto);
                  newTransToCheckAndSave.setDatum((Date)((ArrayList)transactionDataList.get(i)).get(0));
                  Logger.debug("Entwickler-Bugfinder 1): " + ((ArrayList)transactionDataList.get(i)).get(1));
                  newTransToCheckAndSave.setValuta((Date)((ArrayList)transactionDataList.get(i)).get(1));
                  Logger.debug("Entwickler-Bugfinder 2): " + ((ArrayList)transactionDataList.get(i)).get(2));
                  newTransToCheckAndSave.setBetrag((Double)((ArrayList)transactionDataList.get(i)).get(2));
                  Logger.debug("Entwickler-Bugfinder 3): " + ((ArrayList)transactionDataList.get(i)).get(3));
                  newTransToCheckAndSave.setSaldo((Double)((ArrayList)transactionDataList.get(i)).get(3));
                  Logger.debug("Entwickler-Bugfinder 4): " + ((ArrayList)transactionDataList.get(i)).get(4));
                  newTransToCheckAndSave.setArt((String)((ArrayList)transactionDataList.get(i)).get(5));
                  int purpLenght = ((String)((ArrayList)transactionDataList.get(i)).get(6)).length();
                  int endCutIndex = 0;
                  if (purpLenght <= 255) {
                     endCutIndex = purpLenght;
                  } else {
                     endCutIndex = 255;
                  }

                  newTransToCheckAndSave.setZweck(((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(0, endCutIndex));
                  if (purpLenght > 255) {
                     if (purpLenght <= 290) {
                        endCutIndex = purpLenght;
                     } else {
                        endCutIndex = 290;
                     }

                     newTransToCheckAndSave.setZweck2(((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(255, endCutIndex));
                  }

                  if (purpLenght > 290) {
                     newTransToCheckAndSave.setWeitereVerwendungszwecke(
                        VerwendungszweckUtil.rewrap(
                           HBCIProperties.HBCI_TRANSFER_USAGE_DB_MAXLENGTH,
                           new String[]{((String)((ArrayList)transactionDataList.get(i)).get(6)).substring(290, endCutIndex)}
                        )
                     );
                  }

                  Logger.debug("Entwickler-Bugfinder 9): " + ((ArrayList)transactionDataList.get(i)).get(9));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(9))) {
                     newTransToCheckAndSave.setGegenkontoName((String)((ArrayList)transactionDataList.get(i)).get(9));
                  }

                  Logger.debug("Entwickler-Bugfinder 7): " + ((ArrayList)transactionDataList.get(i)).get(7));
                  Logger.debug("Entwickler-Bugfinder 10): " + ((ArrayList)transactionDataList.get(i)).get(10));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(7))) {
                     String transDataNr7 = (String)((ArrayList)transactionDataList.get(i)).get(7);
                     if (transDataNr7.length() > 40) {
                        transDataNr7 = transDataNr7.substring(0, 40);
                     }

                     newTransToCheckAndSave.setGegenkontoNummer(transDataNr7);
                  } else if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(10))) {
                     String transDataNr10 = (String)((ArrayList)transactionDataList.get(i)).get(10);
                     if (transDataNr10.length() > 40) {
                        transDataNr10 = transDataNr10.substring(0, 40);
                     }

                     newTransToCheckAndSave.setGegenkontoNummer(transDataNr10);
                  }

                  Logger.debug("Entwickler-Bugfinder 8): " + ((ArrayList)transactionDataList.get(i)).get(8));
                  Logger.debug("Entwickler-Bugfinder 11): " + ((ArrayList)transactionDataList.get(i)).get(11));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(8))) {
                     newTransToCheckAndSave.setGegenkontoBLZ((String)((ArrayList)transactionDataList.get(i)).get(8));
                  } else if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(11))
                     && StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(7))) {
                     newTransToCheckAndSave.setGegenkontoBLZ((String)((ArrayList)transactionDataList.get(i)).get(11));
                  }

                  Logger.debug("Entwickler-Bugfinder 12): " + ((ArrayList)transactionDataList.get(i)).get(12));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(12))) {
                     String transDataNr12 = ((String)((ArrayList)transactionDataList.get(i)).get(12))
                        .substring(0, Math.min(((String)((ArrayList)transactionDataList.get(i)).get(12)).length(), 999));
                     if (((String)((ArrayList)transactionDataList.get(i)).get(10)).length() > 40) {
                        transDataNr12 = transDataNr12 + "\n\nVollständige Gegenkontonummer:\n" + (String)((ArrayList)transactionDataList.get(i)).get(10);
                     }

                     newTransToCheckAndSave.setKommentar(transDataNr12);
                  } else if (((String)((ArrayList)transactionDataList.get(i)).get(10)).length() > 40) {
                     newTransToCheckAndSave.setKommentar("Vollständige Gegenkontonummer:\n" + (String)((ArrayList)transactionDataList.get(i)).get(10));
                  }

                  Logger.debug("Entwickler-Bugfinder 13): " + ((ArrayList)transactionDataList.get(i)).get(13));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(13))) {
                     newTransToCheckAndSave.setPrimanota((String)((ArrayList)transactionDataList.get(i)).get(13));
                  }

                  Logger.debug("Entwickler-Bugfinder 14): " + ((ArrayList)transactionDataList.get(i)).get(14));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(14))) {
                     newTransToCheckAndSave.setCustomerRef((String)((ArrayList)transactionDataList.get(i)).get(14));
                  }

                  Logger.debug("Entwickler-Bugfinder 15): " + ((ArrayList)transactionDataList.get(i)).get(15));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(15))) {
                     newTransToCheckAndSave.setEndToEndId((String)((ArrayList)transactionDataList.get(i)).get(15));
                  }

                  Logger.debug("Entwickler-Bugfinder 16): " + ((ArrayList)transactionDataList.get(i)).get(16));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(16))) {
                     newTransToCheckAndSave.setMandateId((String)((ArrayList)transactionDataList.get(i)).get(16));
                  }

                  Logger.debug("Entwickler-Bugfinder 17): " + ((ArrayList)transactionDataList.get(i)).get(17));
                  if (!StringCharUtils.isNullOrEmptyOrNothing((String)((ArrayList)transactionDataList.get(i)).get(17))) {
                     newTransToCheckAndSave.setTransactionId((String)((ArrayList)transactionDataList.get(i)).get(17));
                  }

                  Logger.debug("Entwickler-Bugfinder 18): " + ((ArrayList)transactionDataList.get(i)).get(18));
                  Logger.debug("Entwickler-Bugfinder 19): " + ((ArrayList)transactionDataList.get(i)).get(19));
                  if (Boolean.TRUE.equals(((ArrayList)transactionDataList.get(i)).get(19)) // Fork 1.0.24: siehe oben
                     || storedTransactions.contains(newTransToCheckAndSave) != null) {
                     Logger.debug(
                        "Umsatz aus Original-Zeile "
                           + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                           + ". des Kontoauszuges ist bereits gepeichert"
                     );
                  } else if (institutAlias.equals("PayPal")) {
                     boolean isExist = false;
                     boolean isAlreadyFusion = false;
                     boolean isFusion = false;
                     String syncMeth = "";
                     if (konto.getMeta("PayPal_Last_SyncMeth", "NA").equals("csv") && syncMeth.equals("api") && storedTransCount != 0
                        || konto.getMeta("PayPal_Last_SyncMeth", "NA").equals("NA") && syncMeth.equals("api") && storedTransCount != 0
                        || konto.getMeta("PayPal_CSV_have_used", "false").equals("true") && syncMeth.equals("api") && isFullSync) {
                        storedTransactions.begin();

                        for (int f = 0; f < storedTransCount; f++) {
                           Umsatz fusionumsatz = (Umsatz)storedTransactions.next();
                           Logger.trace(
                              "aktueller Umsatz der gerade für die Fusion gecheckt wird: "
                                 + fusionumsatz.getDatum()
                                 + " // "
                                 + fusionumsatz.getBetrag()
                                 + " \t "
                                 + fusionumsatz.getPrimanota()
                                 + " \t "
                                 + fusionumsatz.getZweck()
                           );
                           if (fusionumsatz.getPrimanota().equals(newTransToCheckAndSave.getPrimanota())
                              && !fusionumsatz.getArt().equals("PayPal-Gebühren")
                              && !fusionumsatz.getArt().equals("Widerrufene Gebühr")) {
                              Logger.trace(
                                 "Umsatz der gerade für die Fusion gecheckt wird: "
                                    + fusionumsatz.getDatum()
                                    + " \t "
                                    + fusionumsatz.getBetrag()
                                    + " \t "
                                    + fusionumsatz.getPrimanota()
                                    + " \t "
                                    + fusionumsatz.getZweck()
                              );
                              Logger.debug("Dieser Umsatz oder diese Transaktionsnummer existiert schon in den vorhandenen CSV-Buchungen ...");
                              isExist = true;
                              if (StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getZweck())) {
                                 fusionumsatz.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                                 newTransToCheckAndSave.setZweck("");
                              }

                              if ((StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getZweck()) || fusionumsatz.getZweck().equals("Shopping Cart"))
                                 && !StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())
                                 && !newTransToCheckAndSave.getZweck().equals("Shopping Cart")) {
                                 Logger.debug("... und hat fehlerhaften Verwendungszweck; Wird daher nun fusioniert mit dem abgerufenen API-Umsatz ...");
                                 fusionumsatz.setZweck(newTransToCheckAndSave.getZweck());
                                 if (!StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                                    fusionumsatz.setZweck2(newTransToCheckAndSave.getZweck2());
                                 }

                                 if (newTransToCheckAndSave.getWeitereVerwendungszwecke() != null) {
                                    fusionumsatz.setWeitereVerwendungszwecke(newTransToCheckAndSave.getWeitereVerwendungszwecke());
                                 }

                                 isFusion = true;
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getKommentar())) {
                                 fusionumsatz.setKommentar("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getKommentar())) {
                                 newTransToCheckAndSave.setKommentar("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getKommentar())
                                 && !StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getKommentar())) {
                                 Logger.debug("... und hat keine Notiz; Wird daher nun fusioniert mit dem abgerufenen API-Umsatz ...");
                                 fusionumsatz.setKommentar(newTransToCheckAndSave.getKommentar());
                                 isFusion = true;
                              }

                              if (isFusion) {
                                 fusionumsatz.store();
                                 Logger.info(
                                    "Fusion: Umsatz aus Original-Zeile "
                                       + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                       + ". des API-Kontoauszuges wurde mit schon bestehendem CSV-Umsatz fusioniert ..."
                                 );
                                 if (ctx_umsatz) {
                                    Application.getMessagingFactory().sendMessage(new ObjectChangedMessage(fusionumsatz));
                                 }

                                 fusionTransCount++;
                              }
                              break;
                           }
                        }
                     }

                     if (konto.getMeta("PayPal_Last_SyncMeth", "NA").equals("api") && syncMeth.equals("csv") && storedTransCount != 0
                        || konto.getMeta("PayPal_Last_SyncMeth", "NA").equals("NA") && syncMeth.equals("csv") && storedTransCount != 0
                        || konto.getMeta("PayPal_API_have_used", "false").equals("true") && syncMeth.equals("csv") && isFullSync) {
                        storedTransactions.begin();

                        for (int f = 0; f < storedTransCount; f++) {
                           Umsatz fusionumsatz = (Umsatz)storedTransactions.next();
                           Logger.trace(
                              "aktueller vorhandener Umsatz der gerade für die Fusion gecheckt wird: "
                                 + fusionumsatz.getDatum()
                                 + " \t "
                                 + fusionumsatz.getBetrag()
                                 + " \t "
                                 + fusionumsatz.getPrimanota()
                                 + " \t "
                                 + fusionumsatz.getArt()
                           );
                           if (fusionumsatz.getPrimanota().equals(newTransToCheckAndSave.getPrimanota())
                              && !fusionumsatz.getArt().equals("PayPal-Gebühren")
                              && !fusionumsatz.getArt().equals("Widerrufene Gebühr")) {
                              Logger.trace(
                                 "dies ist ein vorhandener Umsatz der nach den Kriterien mit dem neu abgerufenen Umsatz für die Fusion gleich ist: "
                                    + fusionumsatz.getDatum()
                                    + " // "
                                    + fusionumsatz.getBetrag()
                                    + " // "
                                    + fusionumsatz.getPrimanota()
                                    + " // "
                                    + fusionumsatz.getArt()
                              );
                              Logger.debug("Dieser Umsatz oder diese Transaktionsnummer existiert schon in den vorhandenen API-Buchungen ...");
                              isExist = true;
                              if (StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getArt())) {
                                 fusionumsatz.setArt("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getArt())) {
                                 newTransToCheckAndSave.setArt("");
                              }

                              if (!fusionumsatz.getArt().equals(newTransToCheckAndSave.getArt())) {
                                 Logger.debug("... und hat fehlerhafte Umsatzart; Wird daher nun fusioniert mit dem abgerufenen CSV-Umsatz ...");
                                 fusionumsatz.setArt(newTransToCheckAndSave.getArt());
                                 isFusion = true;
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(fusionumsatz.getGegenkontoNummer())) {
                                 fusionumsatz.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                                 newTransToCheckAndSave.setGegenkontoNummer("");
                              }

                              if (!fusionumsatz.getGegenkontoNummer().toLowerCase().equals(newTransToCheckAndSave.getGegenkontoNummer().toLowerCase())) {
                                 Logger.debug("... und hat fehlerhafte Gegenkontonummer (E-Mail); Wird daher nun fusioniert mit dem abgerufenen CSV-Umsatz ...");
                                 fusionumsatz.setGegenkontoNummer(newTransToCheckAndSave.getGegenkontoNummer());
                                 isFusion = true;
                              }

                              if (isFusion) {
                                 fusionumsatz.store();
                                 Logger.info(
                                    "Fusion: Umsatz aus Original-Zeile "
                                       + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                       + ". des CSV-Kontoauszuges wurde mit schon bestehendem API-Umsatz fusioniert ..."
                                 );
                                 if (ctx_umsatz) {
                                    Application.getMessagingFactory().sendMessage(new ObjectChangedMessage(fusionumsatz));
                                 }

                                 fusionTransCount++;
                              }
                              break;
                           }
                        }
                     }

                     if (!isExist) {
                        if (storedTransCount != 0) {
                           storedTransactions.begin();

                           for (int f = 0; f < storedTransCount; f++) {
                              Umsatz fusioncheckumsatz = (Umsatz)storedTransactions.next();
                              Logger.trace(
                                 "aktueller Umsatz der gerade nochmals als Doppler gecheckt wird: "
                                    + fusioncheckumsatz.getDatum()
                                    + " // "
                                    + fusioncheckumsatz.getBetrag()
                                    + " // "
                                    + fusioncheckumsatz.getPrimanota()
                                    + " // "
                                    + fusioncheckumsatz.getArt()
                              );
                              if (fusioncheckumsatz.getPrimanota().equals(newTransToCheckAndSave.getPrimanota())
                                 && fusioncheckumsatz.getBetrag() == newTransToCheckAndSave.getBetrag()
                                 && fusioncheckumsatz.getDatum().getTime() == newTransToCheckAndSave.getDatum().getTime()) {
                                 isAlreadyFusion = true;
                                 break;
                              }
                           }
                        }

                        if (isAlreadyFusion) {
                           Logger.debug(
                              "Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ist bereits gepeichert und/oder wurde schonmal fusioniert"
                           );
                        } else {
                           Logger.info(
                              "[s1] Speichere Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ..."
                           );
                           newTransToCheckAndSave.store();
                           if (ctx_umsatz) {
                              Application.getMessagingFactory().sendMessage(new ImportMessage(newTransToCheckAndSave));
                           }

                           transCount++;
                           if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() < lastUmsatzDatum.getTime()) {
                              oldTransCount++;
                           } else {
                              newTransCount++;
                           }
                        }
                     }
                  } else if (institutCharacteristics.contains("needTransPurpFusion") && !isFullSync) {
                     boolean isExist = false;
                     boolean isAlreadyFusion = false;
                     boolean isFusion = false;
                     storedTransactions.begin();

                     for (int f = 0; f < storedTransCount; f++) {
                        Umsatz oldTransForFusion = (Umsatz)storedTransactions.next();
                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck())) {
                           oldTransForFusion.setZweck("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                           newTransToCheckAndSave.setZweck("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck2())) {
                           oldTransForFusion.setZweck2("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                           newTransToCheckAndSave.setZweck2("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoName())) {
                           oldTransForFusion.setGegenkontoName("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoName())) {
                           newTransToCheckAndSave.setGegenkontoName("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoNummer())) {
                           oldTransForFusion.setGegenkontoNummer("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                           newTransToCheckAndSave.setGegenkontoNummer("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoBLZ())) {
                           oldTransForFusion.setGegenkontoBLZ("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoBLZ())) {
                           newTransToCheckAndSave.setGegenkontoBLZ("");
                        }

                        if (oldTransForFusion.getDatum().getTime() == newTransToCheckAndSave.getDatum().getTime()
                           && oldTransForFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                           && oldTransForFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                           && newTransToCheckAndSave.getZweck().contains(oldTransForFusion.getZweck())
                           && (
                              !oldTransForFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                 || !oldTransForFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                 || !Arrays.toString(oldTransForFusion.getWeitereVerwendungszwecke())
                                    .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                           )
                           && oldTransForFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                           && oldTransForFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                           && oldTransForFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                           Logger.debug("Dieser Umsatz oder diese Transaktionsnummer existiert scheinbar schon in den vorhandenen Buchungen ...");
                           Logger.trace(
                              "abgerufener Umsatz der nach Vergleich für die Fusion in Frage kommt: "
                                 + newTransToCheckAndSave.getDatum()
                                 + "\t"
                                 + newTransToCheckAndSave.getValuta()
                                 + "\t"
                                 + newTransToCheckAndSave.getBetrag()
                                 + "\t"
                                 + newTransToCheckAndSave.getZweck()
                                 + newTransToCheckAndSave.getZweck2()
                                 + Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke())
                           );
                           isExist = true;
                           if (!StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                              Logger.trace("... und dessen Verwendungszweck nun in den bestehenden Umsatz eingefu00fcgt wird ...");
                              oldTransForFusion.setZweck(newTransToCheckAndSave.getZweck());
                              if (!StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                                 oldTransForFusion.setZweck2(newTransToCheckAndSave.getZweck2());
                              }

                              if (newTransToCheckAndSave.getWeitereVerwendungszwecke().length > 0) {
                                 oldTransForFusion.setWeitereVerwendungszwecke(newTransToCheckAndSave.getWeitereVerwendungszwecke());
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getCustomerRef())
                                 && !StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getCustomerRef())) {
                                 oldTransForFusion.setCustomerRef(newTransToCheckAndSave.getCustomerRef());
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getPrimanota())
                                 && !StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getPrimanota())) {
                                 oldTransForFusion.setPrimanota(newTransToCheckAndSave.getPrimanota());
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getKommentar())
                                 && !StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getKommentar())) {
                                 oldTransForFusion.setKommentar(newTransToCheckAndSave.getKommentar());
                              }

                              isFusion = true;
                           }

                           if (isFusion) {
                              oldTransForFusion.store();
                              Logger.info(
                                 "Fusion: Umsatz aus Original-Zeile "
                                    + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                    + ". des Kontoauszuges wurde mit schon bestehendem Umsatz fusioniert ..."
                              );
                              if (ctx_umsatz) {
                                 Application.getMessagingFactory().sendMessage(new ObjectChangedMessage(oldTransForFusion));
                              }

                              fusionTransCount++;
                           }
                           break;
                        }
                     }

                     if (!isExist) {
                        if (storedTransCount != 0) {
                           storedTransactions.begin();

                           for (int f = 0; f < storedTransCount; f++) {
                              Umsatz oldTransForFusion = (Umsatz)storedTransactions.next();
                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck())) {
                                 oldTransForFusion.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                                 newTransToCheckAndSave.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck2())) {
                                 oldTransForFusion.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                                 newTransToCheckAndSave.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoName())) {
                                 oldTransForFusion.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoName())) {
                                 newTransToCheckAndSave.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoNummer())) {
                                 oldTransForFusion.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                                 newTransToCheckAndSave.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoBLZ())) {
                                 oldTransForFusion.setGegenkontoBLZ("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 newTransToCheckAndSave.setGegenkontoBLZ("");
                              }

                              if (oldTransForFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                 && oldTransForFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                 && Arrays.toString(oldTransForFusion.getWeitereVerwendungszwecke())
                                    .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                 && oldTransForFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                 && oldTransForFusion.getDatum().getTime() == newTransToCheckAndSave.getDatum().getTime()
                                 && oldTransForFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                                 && oldTransForFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                 && oldTransForFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                 && oldTransForFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 isAlreadyFusion = true;
                                 break;
                              }
                           }
                        }

                        if (isAlreadyFusion) {
                           Logger.debug(
                              "Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ist bereits gepeichert und/oder wurde schonmal fusioniert"
                           );
                        } else {
                           Logger.info(
                              "[s2] Speichere Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ..."
                           );
                           newTransToCheckAndSave.store();
                           if (ctx_umsatz) {
                              Application.getMessagingFactory().sendMessage(new ImportMessage(newTransToCheckAndSave));
                           }

                           transCount++;
                           if (institutCharacteristics.contains("inclInterBalace")) {
                              if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() < lastUmsatzDatum.getTime()) {
                                 oldTransCount++;
                              } else {
                                 newTransCount++;
                              }
                           }
                        }
                     }
                  } else if (institutCharacteristics.contains("needTransDateAndOrValutaFusion") && !isFullSync) {
                     boolean isExist = false;
                     boolean isAlreadyFusion = false;
                     storedTransactions.begin();

                     for (int f = 0; f < storedTransCount; f++) {
                        Umsatz oldTransForFusion = (Umsatz)storedTransactions.next();
                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck())) {
                           oldTransForFusion.setZweck("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                           newTransToCheckAndSave.setZweck("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getZweck2())) {
                           oldTransForFusion.setZweck2("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                           newTransToCheckAndSave.setZweck2("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoName())) {
                           oldTransForFusion.setGegenkontoName("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoName())) {
                           newTransToCheckAndSave.setGegenkontoName("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoNummer())) {
                           oldTransForFusion.setGegenkontoNummer("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                           newTransToCheckAndSave.setGegenkontoNummer("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(oldTransForFusion.getGegenkontoBLZ())) {
                           oldTransForFusion.setGegenkontoBLZ("");
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoBLZ())) {
                           newTransToCheckAndSave.setGegenkontoBLZ("");
                        }

                        if ((
                              oldTransForFusion.getDatum().getTime() != newTransToCheckAndSave.getDatum().getTime()
                                 || oldTransForFusion.getValuta().getTime() != newTransToCheckAndSave.getValuta().getTime()
                           )
                           && oldTransForFusion.getDatum().getTime() == oldTransForFusion.getValuta().getTime()
                           && oldTransForFusion.getValuta().getTime() < newTransToCheckAndSave.getValuta().getTime()
                           && oldTransForFusion.getDatum().getTime() <= newTransToCheckAndSave.getDatum().getTime()
                           && oldTransForFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                           && oldTransForFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                           && oldTransForFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                           && Arrays.toString(oldTransForFusion.getWeitereVerwendungszwecke())
                              .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                           && newTransToCheckAndSave.getValuta().getTime() - oldTransForFusion.getDatum().getTime() <= 345600000L
                           && SysUtils.getWeekDay(newTransToCheckAndSave.getValuta()) != 7
                           && SysUtils.getWeekDay(newTransToCheckAndSave.getValuta()) != 1
                           && oldTransForFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                           && oldTransForFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                           && oldTransForFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                           Logger.debug(
                              "Dieser Kartenumsatz oder diese Transaktion existiert scheinbar schon in den vorhandenen Buchungen; wird fusioniert ..."
                           );
                           Logger.trace(
                              "abgerufener Umsatz der nach Vergleich für die Fusion in Frage kommt: "
                                 + newTransToCheckAndSave.getDatum()
                                 + "\t"
                                 + newTransToCheckAndSave.getValuta()
                                 + "\t"
                                 + newTransToCheckAndSave.getBetrag()
                                 + "\t"
                                 + newTransToCheckAndSave.getZweck()
                                 + newTransToCheckAndSave.getZweck2()
                                 + Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke())
                           );
                           isExist = true;
                           if (newTransToCheckAndSave.getDatum().getTime() > oldTransForFusion.getDatum().getTime()) {
                              Logger.trace("... und dessen Kaufdatum nun in den Valuta des bestehenden Umsatz übernommen wird ...");
                              oldTransForFusion.setValuta(newTransToCheckAndSave.getDatum());
                           } else {
                              Logger.trace("... und dessen Buchungsdatum (Valuta) nun in den bestehenden Umsatz übernommen wird ...");
                              oldTransForFusion.setValuta(newTransToCheckAndSave.getValuta());
                           }

                           oldTransForFusion.store();
                           Logger.info(
                              "Fusion: Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges wurde mit schon bestehendem Umsatz fusioniert ..."
                           );
                           if (ctx_umsatz) {
                              Application.getMessagingFactory().sendMessage(new ObjectChangedMessage(oldTransForFusion));
                           }

                           fusionTransCount++;
                           break;
                        }
                     }

                     if (!isExist) {
                        if (storedTransCount != 0) {
                           storedTransactions.begin();

                           for (int f = 0; f < storedTransCount; f++) {
                              Umsatz oldTransToCheckIfFusion = (Umsatz)storedTransactions.next();
                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransToCheckIfFusion.getZweck())) {
                                 oldTransToCheckIfFusion.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck())) {
                                 newTransToCheckAndSave.setZweck("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransToCheckIfFusion.getZweck2())) {
                                 oldTransToCheckIfFusion.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getZweck2())) {
                                 newTransToCheckAndSave.setZweck2("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransToCheckIfFusion.getGegenkontoName())) {
                                 oldTransToCheckIfFusion.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoName())) {
                                 newTransToCheckAndSave.setGegenkontoName("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransToCheckIfFusion.getGegenkontoNummer())) {
                                 oldTransToCheckIfFusion.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoNummer())) {
                                 newTransToCheckAndSave.setGegenkontoNummer("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(oldTransToCheckIfFusion.getGegenkontoBLZ())) {
                                 oldTransToCheckIfFusion.setGegenkontoBLZ("");
                              }

                              if (StringCharUtils.isNullOrEmptyOrNothing(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 newTransToCheckAndSave.setGegenkontoBLZ("");
                              }

                              if (oldTransToCheckIfFusion.getZweck().equals(newTransToCheckAndSave.getZweck())
                                 && oldTransToCheckIfFusion.getZweck2().equals(newTransToCheckAndSave.getZweck2())
                                 && Arrays.toString(oldTransToCheckIfFusion.getWeitereVerwendungszwecke())
                                    .equals(Arrays.toString(newTransToCheckAndSave.getWeitereVerwendungszwecke()))
                                 && oldTransToCheckIfFusion.getBetrag() == newTransToCheckAndSave.getBetrag()
                                 && oldTransToCheckIfFusion.getValuta().getTime() == newTransToCheckAndSave.getValuta().getTime()
                                 && oldTransToCheckIfFusion.getDatum().getTime() <= newTransToCheckAndSave.getDatum().getTime()
                                 && newTransToCheckAndSave.getValuta().getTime() - oldTransToCheckIfFusion.getDatum().getTime() <= 345600000L
                                 && SysUtils.getWeekDay(oldTransToCheckIfFusion.getValuta()) != 7
                                 && SysUtils.getWeekDay(oldTransToCheckIfFusion.getValuta()) != 1
                                 && oldTransToCheckIfFusion.getGegenkontoName().equals(newTransToCheckAndSave.getGegenkontoName())
                                 && oldTransToCheckIfFusion.getGegenkontoNummer().equals(newTransToCheckAndSave.getGegenkontoNummer())
                                 && oldTransToCheckIfFusion.getGegenkontoBLZ().equals(newTransToCheckAndSave.getGegenkontoBLZ())) {
                                 isAlreadyFusion = true;
                                 break;
                              }
                           }
                        }

                        if (isAlreadyFusion) {
                           Logger.debug(
                              "Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ist bereits gepeichert und/oder wurde schonmal fusioniert"
                           );
                        } else {
                           Logger.info(
                              "[s3] Speichere Umsatz aus Original-Zeile "
                                 + ((ArrayList)transactionDataList.get(i)).get(18).toString()
                                 + ". des Kontoauszuges ... vom Tag "
                                 + SysUtils.getWeekDay(newTransToCheckAndSave.getValuta())
                           );
                           newTransToCheckAndSave.store();
                           if (ctx_umsatz) {
                              Application.getMessagingFactory().sendMessage(new ImportMessage(newTransToCheckAndSave));
                           }

                           transCount++;
                           if (institutCharacteristics.contains("inclInterBalace")) {
                              if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() < lastUmsatzDatum.getTime()) {
                                 oldTransCount++;
                              } else {
                                 newTransCount++;
                              }
                           }
                        }
                     }
                  } else {
                     Logger.info(
                        "[s4] Speichere Umsatz aus Original-Zeile " + ((ArrayList)transactionDataList.get(i)).get(18).toString() + ". des Kontoauszuges ..."
                     );
                     newTransToCheckAndSave.store();
                     if (ctx_umsatz) {
                        Application.getMessagingFactory().sendMessage(new ImportMessage(newTransToCheckAndSave));
                     }

                     transCount++;
                     if (institutCharacteristics.contains("inclInterBalace")) {
                        if (((Date)((ArrayList)transactionDataList.get(i)).get(0)).getTime() < lastUmsatzDatum.getTime()) {
                           oldTransCount++;
                        } else {
                           newTransCount++;
                        }
                     }
                  }
               }

               if (collectTransData) {
                  String fusionInfo = "";
                  if (fusionTransCount == 1) {
                     fusionInfo = " und es wurde ein Umsatz fusioniert";
                  } else if (fusionTransCount > 1) {
                     fusionInfo = " und es wurden '" + fusionTransCount + "' Umsätze fusioniert";
                  }

                  String umsatzCountText = "";
                  if (transCount == 0) {
                     monitor.log("Ergebnis des Sync: Keine neuen Umsätze vorhanden" + fusionInfo);
                     Logger.info("Ergebnis des Sync: Keine neuen Umsätze vorhanden" + fusionInfo);
                  } else if (transCount == 1) {
                     if (newTransCount == 1) {
                        monitor.log("Ergebnis des Sync: Es wurde ein neuer Umsatz übernommen" + fusionInfo);
                        Logger.info("Ergebnis des Sync: Es wurde ein neuer Umsatz übernommen");
                     } else if (oldTransCount == 1) {
                        monitor.log("Ergebnis des Sync: Es wurde ein alter Umsatz übernommen" + fusionInfo);
                        Logger.info("Ergebnis des Sync: Es wurde ein alter Umsatz übernommen" + fusionInfo);
                     } else {
                        monitor.log("Ergebnis des Sync: Es wurde ein Umsatz übernommen" + fusionInfo);
                        Logger.info("Ergebnis des Sync: Es wurde ein Umsatz übernommen" + fusionInfo);
                     }
                  } else {
                     if (transCount == 2) {
                        umsatzCountText = "zwei";
                     } else if (transCount == 3) {
                        umsatzCountText = "drei";
                     } else if (transCount == 4) {
                        umsatzCountText = "vier";
                     } else if (transCount == 5) {
                        umsatzCountText = "fünf";
                     } else if (transCount == 6) {
                        umsatzCountText = "sechs";
                     } else if (transCount == 7) {
                        umsatzCountText = "sieben";
                     } else if (transCount == 8) {
                        umsatzCountText = "acht";
                     } else if (transCount == 9) {
                        umsatzCountText = "neun";
                     } else if (transCount == 10) {
                        umsatzCountText = "zehn";
                     } else if (transCount == 11) {
                        umsatzCountText = "elf";
                     } else if (transCount == 12) {
                        umsatzCountText = "zwölf";
                     } else if (transCount > 12) {
                        umsatzCountText = "'" + transCount + "'";
                     }

                     monitor.log(
                        "Ergebnis des Sync: Es wurden "
                           + umsatzCountText
                           + " Umsätze übernommen (davon neue: "
                           + newTransCount
                           + "  davon alte: "
                           + oldTransCount
                           + ")"
                           + fusionInfo
                     );
                     Logger.info(
                        "Ergebnis des Sync: Es wurden "
                           + umsatzCountText
                           + " Umsätze übernommen (davon neue: "
                           + newTransCount
                           + "  davon alte: "
                           + oldTransCount
                           + ")"
                           + fusionInfo
                     );
                  }
               }
            } catch (Exception dataError) {
               Logger.error("Exception beim Zusammenbau der Umsätze für die Übergabe nach Hibiscus", dataError);
               isSelfException = true;
               throw new ApplicationException(
                  "Exception beim Zusammenbau der Umsätze für die Übergabe nach Hibiscus: " + ExceptionUtils.getStackTrace(dataError)
               );
            }
         } else {
            Logger.info("Verarbeitung der Umsätze wird ausgelassen da dies deaktiviert wurde");
            monitor.log("Verarbeitung der Umsätze wird ausgelassen da dies deaktiviert wurde");
         }

         if (ctx_saldo) {
            Logger.info("Setze Saldo des Kontos gleich dem Saldo vom Kontoauszug ...");
            if (givenSaldo instanceof Double) {
               Logger.debug("Saldo der nun am Schluss im Konto gesetzt wird: " + givenSaldo);
               konto.setSaldo(StringCharUtils.mathRound(givenSaldo, 2));
               if (Double.isNaN(availableAmount)) {
                  Logger.debug("Verfügbarer Saldo nicht angegeben, daher unbegrenzt oder unbekannt (NaN)");
                  konto.setSaldoAvailable(Double.NaN);
               } else {
                  Logger.debug("Verügbarer Saldo der nun am Schluss im Konto gesetzt wird: " + availableAmount);
                  konto.setSaldoAvailable(StringCharUtils.mathRound(availableAmount, 2));
               }
            } else {
               Logger.error("Saldo hat nicht den Daten-Typ 'double'!, Dies sollte nicht der Fall sein!");
            }

            konto.store();
            Application.getMessagingFactory().sendMessage(new SaldoMessage(konto));
            monitor.log("Saldo aktualisiert von Konto: " + konto.getBezeichnung());
            Logger.debug("Entwickler-Info: Abschließender Stand der Kontodaten zum Ende ist nun:");
            givenKontoSaldo = konto.getSaldo();
            Logger.debug("Konto-Saldo wie soeben gesetzt (neu aus dem Konto ausgelesen): " + givenKontoSaldo);
            DBIterator finalStoredTransactions = konto.getUmsaetze();
            int finalStoredTransCount = konto.getNumUmsaetze();
            if (finalStoredTransCount != 0) {
               storedTransObject = (Umsatz)finalStoredTransactions.next();
               String[] lastUmsatzDateArray = storedTransObject.getDatum().toString().split("-");
               Logger.trace("Ausgelesenes Datum des letzten Umsatzes nach dem Import: " + storedTransObject.getDatum().toString());
               lastUmsatzDatum = SysUtils.getDate(
                  Integer.parseInt(lastUmsatzDateArray[0], 10), Integer.parseInt(lastUmsatzDateArray[1], 10) - 1, Integer.parseInt(lastUmsatzDateArray[2], 10)
               );
               Logger.trace("Datum des letzten Umsatzes nach dem Import: " + lastUmsatzDatum);
               storedTransAmount = storedTransObject.getBetrag();
               Logger.trace("Betrag des letzten Umsatzes nach dem Import: " + storedTransAmount);
               storedTransSaldo = storedTransObject.getSaldo();
               Logger.trace("Saldo des letzten Umsatzes nach dem Import: " + storedTransSaldo);
            }

            if (unbookedAmount != 0.0) {
               Logger.warn("Info-Warnung: der Kontosaldo entspricht nicht dem Zwischensaldo des letzen Umsatzes da 'ungebuchte Transaktionen' vorhanden sind");
               monitor.log("Info-Warnung: der Kontosaldo entspricht nicht dem Zwischensaldo des letzen Umsatzes da 'ungebuchte Transaktionen' vorhanden sind");
            }

            kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
            if ((!saldoInfo || !givenSaldoGet)
               && (givenKontoSaldo == storedTransSaldo || !kontoHasRightSaldo.equals("FALSE") || !transactionIsComming.equals("FALSE"))) {
               if (transactionIsComming.equals("FALSE")) {
                  konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                  kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
                  Logger.debug("Entwickler-Info: der Auszugssaldo ist also im Moment oder wieder aktuell; daher kontoHasRightSaldo: " + kontoHasRightSaldo);
               }
            } else {
               Logger.info(
                  "Info-Warnung: Kontoauszugssaldo entspricht nicht dem aktuellen Stand, wird von der Bank später aktualisiert! Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
               monitor.log(
                  "Info-Warnung: Kontoauszugssaldo entspricht nicht dem aktuellen Stand, wird von der Bank später aktualisiert! Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
               konto.setMeta("kontoHasRightSaldo." + metaIdentifier, "FALSE");
               kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
               Logger.debug("Entwickler-Info: der Auszugssaldo ist also im Moment NICHT aktuell; daher kontoHasRightSaldo: " + kontoHasRightSaldo);
            }

            // Fork 1.0.10: Wert- statt Objektvergleich (givenSaldo und storedTransSaldo sind Double); vorher immer false,
            // sodass "Buchungen erwartet" erst beim nächsten Abruf zurückgesetzt wurde
            if (givenSaldoGet && givenSaldo == givenKontoSaldo && givenSaldo.doubleValue() == storedTransSaldo.doubleValue() && givenKontoSaldo == storedTransSaldo) {
               konto.setMeta("transactionIsComming." + metaIdentifier, "FALSE");
               transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
               Logger.debug("Entwickler-Info: es werden im Moment anscheinend keine Buchungen erwartet; daher transactionIsComming: " + transactionIsComming);
            }

            if (!transactionIsComming.equals("FALSE") && !transactionIsComming.equals("TRUE") && kontoHasRightSaldo.equals("TRUE")) {
               Logger.info(
                  "Info-Warnung: der Kontoauszugssaldo ist aktuell doch es werden noch Buchungen erwartet! Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
               monitor.log(
                  "Info-Warnung: der Kontoauszugssaldo ist aktuell doch es werden noch Buchungen erwartet! Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
            } else if (transactionIsComming.equals("TRUE")) {
               konto.setMeta("transactionIsComming." + metaIdentifier, "FALSE");
               transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
               Logger.debug("Entwickler-Info: es sind anscheined die fehlenden Buchungen eingetroffen; daher transactionIsComming: " + transactionIsComming);
            }

            if (!transactionIsComming.equals("FALSE") && !transactionIsComming.equals("TRUE") && kontoHasRightSaldo.equals("FALSE")) {
               Logger.info(
                  "Info-Warnung: 'Kontoauszugssaldo aktuell, Buchungen werden erwartet' ODER 'Kontoauszugssaldo nicht aktuell, wird später aktualisiert'. Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
               monitor.log(
                  "Info-Warnung: 'Kontoauszugssaldo aktuell, Buchungen werden erwartet' ODER 'Kontoauszugssaldo nicht aktuell, wird später aktualisiert'. Letzter Zwischensaldo ist daher nicht gleich Kontosaldo"
               );
            }

            if ((transactionIsComming.equals("FALSE") || transactionIsComming.equals("TRUE"))
               && givenSaldoGet
               && givenKontoSaldo == givenSaldo
               && givenKontoSaldo != storedTransSaldo
               && unbookedAmount == 0.0
               && storedTransCount != 0
               && transCount == 0
               && kontoHasRightSaldo.equals("TRUE")) {
               Logger.info(
                  "Info-Warnung: der Kontosaldo ist aktuell und keine Buchungen fehlen, aber letzter Zwischensaldo ist nicht richtig, setze die letzen 90 neu ..."
               );
               monitor.log(
                  "Info-Warnung: der Kontosaldo ist aktuell und keine Buchungen fehlen, aber letzter Zwischensaldo ist nicht richtig, setze die letzen 90 neu ..."
               );
               finalStoredTransactions.begin();
               saldo = StringCharUtils.mathRound(givenSaldo, 2);

               for (int i = 0; i < finalStoredTransCount; i++) {
                  storedTransObject = (Umsatz)finalStoredTransactions.next();
                  Logger.trace(
                     "aktueller Umsatz der gerade neu Berechnet wird: "
                        + storedTransObject.getDatum()
                        + " // "
                        + storedTransObject.getBetrag()
                        + " // "
                        + storedTransObject.getZweck()
                  );
                  Logger.trace("bekommt der Zwischensaldo: " + saldo);
                  storedTransObject.setSaldo(saldo);
                  saldo -= storedTransObject.getBetrag();
                  saldo = StringCharUtils.mathRound(saldo, 2);
                  storedTransObject.store();
                  if (i == 89) {
                     break;
                  }
               }

               if (ctx_umsatz) {
                  Application.getMessagingFactory().sendMessage(new ImportMessage(storedTransObject));
               }
            }
         } else {
            Logger.info("Setzen des Saldo wird ausgelassen da dies deaktiviert wurde");
            monitor.log("Setzen des Saldo wird ausgelassen da dies deaktiviert wurde");
         }

         transactionIsComming = konto.getMeta("transactionIsComming." + metaIdentifier, "FALSE");
         Logger.debug("Entwickler-Info: aktueller Stand der Meta-Notiz von transactionIsComming zum Ende: " + transactionIsComming);
         kontoHasRightSaldo = konto.getMeta("kontoHasRightSaldo." + metaIdentifier, "TRUE");
         Logger.debug("Entwickler-Info: aktueller Stand der Meta-Notiz von kontoHasRightSaldo zum Ende: " + kontoHasRightSaldo);
         Logger.debug("Entwickler-Info: aktueller Stand des Kontosaldo: " + givenKontoSaldo);
      } catch (Exception error) {
         Fehlerstelle.halteDateiFest(konto, institutAlias); // Fork 1.0.24: Aufbau der Datei für den Diagnose-Bericht, bevor sie gelöscht wird
         if (isSelfException) {
            throw new ApplicationException(error.getMessage());
         } else {
            throw new ApplicationException("syncDataAndAccount verursachte einen Fehler! Stacktrace: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
