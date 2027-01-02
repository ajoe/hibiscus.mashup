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
package de.derrichter.hibiscus.mashup.tools;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.dialogs.NotifyDialog;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBObject;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.server.HBCIDBServiceImpl;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

public class Migration {
   private static ArrayList<String> knownDeutscheBank = null;
   private static ArrayList<String> knownPostbank = null;
   private static ArrayList<String> knownUnterkonto = null;
   private static ArrayList<String> knownKontonr = null;
   private static ArrayList<String> getKnownBLZonly = null;
   private static ArrayList<String> KnownBLZ = null;

   public static void runOnDBobjects() throws Exception {
      Logger.debug("Hibiscus-Scripting-Konten werden zu Hibiscus-Mashup-Konten migriert ...");
      migrateBankAccounts();
      migrateSchwaebischHallAccounts();
   }

   // Fork 1.0.24: Konten der Bausparkasse Schwäbisch Hall (früher Mahoe) behalten Konto, Vertragsnummer und Umsätze;
   // nur das Sync-Backend wechselt, und zwar erst nach Rückfrage. Bereits umgestellte Konten werden übersprungen.
   private static void migrateSchwaebischHallAccounts() throws Exception {
      List<Konto> mahoeKonten = new ArrayList<>();
      DBIterator kontolist = Settings.getDBService().createList(Konto.class);
      while (kontolist.hasNext()) {
         Konto konto = (Konto)kontolist.next();
         if ("62220000".equals(konto.getBLZ()) && "de.frankmuenster.mahoe.MahoeSynchronizeBackend".equals(konto.getBackendClass())) {
            mahoeKonten.add(konto);
         }
      }
      if (mahoeKonten.isEmpty()) {
         return;
      }
      if (!Application.getCallback().askUser("Konten der Bausparkasse Schwäbisch Hall werden bisher über Mahoe abgerufen. Jetzt auf Mashup umstellen? Konto, Vertragsnummer und Umsätze bleiben erhalten.")) {
         Logger.info("Umstellung der Bausparkonten von Mahoe auf Mashup wurde verschoben");
         return;
      }

      for (Konto konto : mahoeKonten) {
         Logger.info("Ein Bausparkonto wird von Mahoe auf Mashup umgestellt, Umsätze bleiben erhalten");
         konto.setBackendClass("de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend");
         konto.store();
      }
   }

   private static void migrateBankAccounts() {
      try {
         Logger.info("check account-propertys are correct for hibiscus.mashup ...");

         HBCIDBServiceImpl db;

         try {
            db = (HBCIDBServiceImpl)Application.getServiceFactory().lookup(Class.forName("de.willuhn.jameica.hbci.HBCI"), "database");
         } catch (Exception error) {
            throw new Exception("Kein Datenbankzugriff für  möglich. Abfrage und somit Migration von zutreffenden Konten nicht möglich");
         }

         DBIterator<DBObject> kontolist = db.createList((Class<? extends DBObject>) Class.forName("de.willuhn.jameica.hbci.rmi.Konto"));

         while (kontolist.hasNext()) {
            Konto konto = (Konto)kontolist.next();

            try {
               if (konto.getPassportClass() != null && konto.getPassportClass().contains("pintanweb")) {
                  Logger.trace("set the passport-class of account '" + konto.getBezeichnung() + "' to NULL");
                  konto.setPassportClass(null);
                  konto.store();
               }
            } catch (Exception errorclass) {
               Logger.trace("check passport-class of account '" + konto.getBezeichnung() + "' failed: " + errorclass.getMessage());
            }

            if (!konto.hasFlag(1)) {
               Logger.trace("check account '" + konto.getBezeichnung() + "' (flags: " + konto.getFlags() + ")");
               MigrationTools.setEmptyStringOnAccFields(konto);
               if (MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownPostbank()) && konto.getUnterkonto().equals("Kreditkarte")) {
                  konto.setAccountType(50);
                  konto.setUnterkonto(konto.getKundennummer());
                  konto.setKundennummer(konto.getKontonummer());
                  konto.setKontonummer("0444333500");
               }

               if (konto.getBLZ().equals("344") && konto.getKontonummer().equals("9900011110") && konto.getUnterkonto().equals("Kreditkarte")) {
                  konto.setBLZ("00000344");
               }

               if (konto.getBLZ().equals("00000344") && StringCharUtils.isNullOrEmptyOrNothing(konto.getUnterkonto())) {
                  konto.setUnterkonto("Tagesgeld");
               }

               if (!konto.getBLZ().equals("50310400")
                  || !konto.getKontonummer().contains("421645663")
                  || !konto.getUnterkonto().equals("Tagesgeld") && !konto.getUnterkonto().equals("Festgeld")) {
                  if (konto.getBLZ().equals("20130600")
                     && !konto.getKontonummer().contains("421645663")
                     && !konto.getUnterkonto().equals("Tagesgeld")
                     && !konto.getUnterkonto().equals("Festgeld")) {
                     konto.setUnterkonto("Kreditkarte");
                  }
               } else {
                  konto.setBLZ("20130600");
                  konto.setBic("BARCDEHAXXX");
                  konto.setKontonummer("0000000000");
                  String dialogText = "\nIhr Barclays Sparkonto (Tages- oder Festgeld)\nwurde aufgrund eines BLZ-Wechsel automatisch angepasst.\n\nTragen Sie nun gerne Ihre richtige Kontonummer und IBAN aus dem Onlinebanking in den Kontodetails des Hibiscus-Kontos ein.";
                  NotifyDialog d = new NotifyDialog(1);
                  d.setSideImage(SWTUtil.getImage("webdialog-warn.png"));
                  d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Warnung)"));
                  d.setText(dialogText);
                  d.open();
               }

               if ((konto.getBLZ().equals("50110636") || konto.getBLZ().equals("51230500")) && konto.getUnterkonto().length() == 15) {
                  konto.setBLZ("50070010");
                  konto.setBic("DEUTDEFFXXX");
               }

               if ((konto.getBic().equals("DEUTDEFFXXX") || konto.getBLZ().equals("50070010")) && konto.getUnterkonto().length() == 15) {
                  konto.setKontonummer("0095599700");
                  konto.setIban("DE05500700100095599700");
               }

               if ((konto.getBLZ().equals("51420600") || konto.getBLZ().equals("51430300"))
                  && (
                     konto.getKontonummer().equals("11218205")
                        || konto.getKontonummer().equals("11218055")
                        || konto.getKontonummer().equals("6228450001")
                        || konto.getKontonummer().equals("11218225")
                        || konto.getKontonummer().equals("11218275")
                        || konto.getKontonummer().equals("00000000")
                  )) {
                  konto.setKontonummer(new DecimalFormat("0000000000").format(Long.parseLong(konto.getKontonummer())));
               }

               if ((konto.getBLZ().equals("51420600") || konto.getBic().equals("HANDDEFFXXX"))
                  && (konto.getKontonummer().equals("0011218205") || konto.getKontonummer().equals("0011218055") || konto.getKontonummer().equals("0011218275"))
                  )
                {
                  konto.setBLZ("51210600");
                  konto.setBic("BNPADEFFXXX");
                  konto.setIban("DE71512106004110049113");
                  konto.setKontonummer("4110049113");
               }

               if (MigrationTools.isKnownKontoDetail(konto.getKontonummer(), getKnownKontonr())) {
                  konto.setKontonummer(new DecimalFormat("0000000000").format(Long.parseLong(konto.getKontonummer())));
               }

               if (MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownBLZonly())
                  || MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownBLZ())
                     && MigrationTools.isKnownKontoDetail(konto.getKontonummer(), getKnownKontonr())
                  || MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownBLZ())
                     && MigrationTools.isKnownKontoDetail(konto.getUnterkonto(), getKnownUnterkonto())
                  || MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownBLZ()) && konto.getUnterkonto().length() == 16) {
                  Logger.info("Konto '" + konto.getLongName() + "' wird analysiert und nach Bedarf umgestellt ...");
                  konto.setFlags(0);
                  konto.setBackendClass("de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend");
                  konto.setPassportClass(null);
                  if (!SysUtils.hasRightKontoType(konto)) {
                     if (konto.getBLZ().equals("00000344") && konto.getKontonummer().equals("9900011110") && konto.getUnterkonto().equals("Kreditkarte")) {
                        konto.setAccountType(50);
                     } else if (konto.getBLZ().equals("50070010")) {
                        konto.setAccountType(50);
                     } else if (konto.getBLZ().equals("20130600") && !konto.getKontonummer().equals("0421645663")) {
                        konto.setAccountType(50);
                     } else if (konto.getBLZ().equals("20130600") && konto.getKontonummer().equals("0421645663")) {
                        konto.setAccountType(10);
                     } else if (konto.getBLZ().equals("50220500")) {
                        konto.setAccountType(10);
                     } else if (konto.getBLZ().equals("50020700")) {
                        konto.setAccountType(10);
                     } else if (konto.getBLZ().equals("70120400")) {
                        konto.setAccountType(10);
                     } else if (!MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownDeutscheBank())
                        || konto.getUnterkonto().length() != 8 && konto.getUnterkonto().length() != 16) {
                        if (konto.getBLZ().equals("12030000") && konto.getUnterkonto().length() == 16) {
                           konto.setAccountType(50);
                        } else if (konto.getBLZ().equals("70022200")) {
                           konto.setAccountType(1);
                        } else if (konto.getBLZ().equals("55030533")) {
                           konto.setAccountType(10);
                        } else if (!konto.getBLZ().equals("51420600") && !konto.getBLZ().equals("51430300")
                           || !konto.getKontonummer().equals("0011218205")
                              && !konto.getKontonummer().equals("0011218055")
                              && !konto.getKontonummer().equals("6228450001")) {
                           if (!konto.getBLZ().equals("51420600") && !konto.getBLZ().equals("51430300")
                              || !konto.getKontonummer().equals("0011218225")
                                 && !konto.getKontonummer().equals("0011218275")
                                 && !konto.getKontonummer().equals("0000000000")) {
                              if (konto.getBLZ().equals("60030000")) {
                                 konto.setAccountType(10);
                              } else if (konto.getBLZ().equals("60050101")
                                 && konto.getKontonummer().equals("0002785550")
                                 && konto.getKundennummer().length() == 16) {
                                 konto.setAccountType(50);
                              } else if (konto.getBLZ().equals("50110800")) {
                                 konto.setAccountType(90);
                              } else if (MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownPostbank()) && konto.getUnterkonto().length() == 16) {
                                 konto.setAccountType(50);
                              } else if (!MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownPostbank())
                                 || !konto.getUnterkonto().equals("Tagesgeld")
                                    && !konto.getUnterkonto().equals("Anlage")
                                    && !konto.getUnterkonto().equals("Spar")) {
                                 if (!konto.getBLZ().equals("27020000") && (!konto.getBLZ().equals("27020001") || !konto.getUnterkonto().equals("Tagesgeld"))) {
                                    if (konto.getBLZ().equals("27020000") || konto.getBLZ().equals("27020001") && konto.getUnterkonto().equals("Giro")) {
                                       konto.setAccountType(1);
                                    }
                                 } else {
                                    konto.setAccountType(10);
                                 }
                              } else {
                                 konto.setAccountType(10);
                              }
                           } else {
                              konto.setAccountType(10);
                           }
                        } else {
                           konto.setAccountType(50);
                        }
                     } else {
                        konto.setAccountType(50);
                     }
                  }
               }

               if (konto.getBLZ().equals("51230500") || konto.getIban().equals("DE30512305000018085104") || konto.getBic().equals("SCBLDEFXXXX")) {
                  konto.setIban("DE05500700100095599700");
                  konto.setBic("DEUTDEFFXXX");
                  konto.setKontonummer("0095599700");
                  konto.setBLZ("50070010");
               } else if (konto.getBLZ().equals("12030000") && konto.getUnterkonto().length() == 16 && !konto.getKontonummer().equals("0029995552")) {
                  konto.setIban("DE63120300000001999333");
                  konto.setBic("BYLADEM1001");
                  konto.setKontonummer("0001999333");
                  konto.setBLZ("12030000");
               } else if (konto.getBLZ().equals("60050101") && konto.getKontonummer().equals("0002785550") && konto.getKundennummer().length() == 16) {
                  konto.setIban("DE30600501010002785550");
                  konto.setBic("SOLADEST600");
                  konto.setKontonummer("0002785550");
                  konto.setBLZ("60050101");
               } else if (MigrationTools.isKnownKontoDetail(konto.getBLZ(), getKnownPostbank()) && konto.getUnterkonto().length() == 16) {
                  konto.setIban("DE97500700100666050000");
                  konto.setBic("DEUTDEFFXXX");
                  konto.setKontonummer("0666050000");
                  konto.setBLZ("50070010");
               }

               konto.store();
            }
         }
      } catch (Exception error) {
         Logger.error("Migration fehlerhaft verlaufen:\n", error);
      }
   }

   private static List<String> getKnownPostbank() {
      if (knownPostbank == null) {
         knownPostbank = new ArrayList<>();
         knownPostbank.add("10010010");
         knownPostbank.add("44010046");
         knownPostbank.add("36010043");
         knownPostbank.add("50010060");
         knownPostbank.add("25010030");
         knownPostbank.add("20010020");
         knownPostbank.add("20110022");
         knownPostbank.add("66010075");
         knownPostbank.add("37010050");
         knownPostbank.add("37011000");
         knownPostbank.add("86010090");
         knownPostbank.add("54510067");
         knownPostbank.add("70010080");
         knownPostbank.add("70110088");
         knownPostbank.add("76010085");
         knownPostbank.add("59010066");
         knownPostbank.add("60010070");
         knownPostbank.add("50070010");
      }

      return knownPostbank;
   }

   private static List<String> getKnownDeutscheBank() {
      if (knownDeutscheBank == null) {
         knownDeutscheBank = new ArrayList<>();
         knownDeutscheBank.add("10070000");
         knownDeutscheBank.add("10070024");
         knownDeutscheBank.add("10070100");
         knownDeutscheBank.add("10070124");
         knownDeutscheBank.add("12070070");
         knownDeutscheBank.add("12070088");
         knownDeutscheBank.add("13070000");
         knownDeutscheBank.add("10070848");
         knownDeutscheBank.add("76026000");
         knownDeutscheBank.add("10077777");
      }

      return knownDeutscheBank;
   }

   private static List<String> getKnownUnterkonto() {
      if (knownUnterkonto == null) {
         knownUnterkonto = new ArrayList<>();
         knownUnterkonto.add("Tagesgeld");
         knownUnterkonto.add("Festgeld");
         knownUnterkonto.add("SparCard");
         knownUnterkonto.add("Spar");
         knownUnterkonto.add("Anlage");
         knownUnterkonto.add("Kreditkarte");
         knownUnterkonto.add("B2B");
      }

      return knownUnterkonto;
   }

   private static List<String> getKnownKontonr() {
      if (knownKontonr == null) {
         knownKontonr = new ArrayList<>();
         knownKontonr.add("18085104");
         knownKontonr.add("0421645663");
         knownKontonr.add("2793061");
         knownKontonr.add("2785550");
         knownKontonr.add("6161604670");
      }

      return knownKontonr;
   }

   public static List<String> getKnownBLZ() {
      if (KnownBLZ == null) {
         KnownBLZ = new ArrayList<>();
         KnownBLZ.add("70120400");
         KnownBLZ.add("10070000");
         KnownBLZ.add("10070024");
         KnownBLZ.add("10070100");
         KnownBLZ.add("10070124");
         KnownBLZ.add("12070070");
         KnownBLZ.add("12070088");
         KnownBLZ.add("13070000");
         KnownBLZ.add("10070848");
         KnownBLZ.add("76026000");
         KnownBLZ.add("10077777");
         KnownBLZ.add("12030000");
         KnownBLZ.add("60050101");
         KnownBLZ.add("10010010");
         KnownBLZ.add("44010046");
         KnownBLZ.add("36010043");
         KnownBLZ.add("50010060");
         KnownBLZ.add("25010030");
         KnownBLZ.add("20010020");
         KnownBLZ.add("20110022");
         KnownBLZ.add("66010075");
         KnownBLZ.add("37010050");
         KnownBLZ.add("37011000");
         KnownBLZ.add("86010090");
         KnownBLZ.add("54510067");
         KnownBLZ.add("70010080");
         KnownBLZ.add("70110088");
         KnownBLZ.add("76010085");
         KnownBLZ.add("59010066");
         KnownBLZ.add("60010070");
      }

      return KnownBLZ;
   }

   public static List<String> getKnownBLZonly() {
      if (getKnownBLZonly == null) {
         getKnownBLZonly = new ArrayList<>();
         getKnownBLZonly.add("344");
         getKnownBLZonly.add("50110636");
         getKnownBLZonly.add("20130600");
         getKnownBLZonly.add("50220500");
         getKnownBLZonly.add("50020700");
         getKnownBLZonly.add("70022200");
         getKnownBLZonly.add("51420600");
         getKnownBLZonly.add("51430300");
         getKnownBLZonly.add("60030000");
         getKnownBLZonly.add("50110800");
         getKnownBLZonly.add("27020000");
         getKnownBLZonly.add("27020001");
      }

      return getKnownBLZonly;
   }}
