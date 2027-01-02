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
package de.derrichter.hibiscus.mashup.passports.pintanweb;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.derrichter.hibiscus.mashup.passport.AbstractWebPassport;
import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.derrichter.hibiscus.mashup.passports.pintanweb.server.PinTanWebConfigImpl;
import de.willuhn.datasource.GenericIterator;
import de.willuhn.datasource.pseudo.PseudoIterator;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.io.File;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Date;

public class PinTanWebConfigFactory {
   private static final Settings settings = new Settings(PinTanWebConfigFactory.class);
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
   private static boolean inMigration = false;

   public static File createFilename() throws ApplicationException {
      String wp = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getWorkPath();
      File f = new File(wp + File.separator + "passports", System.currentTimeMillis() + ".pt");

      for (int retry = 0; f.exists(); f = new File(wp + File.separator + "passports", System.currentTimeMillis() + "-" + ++retry + ".pt")) {
         if (retry > 20) {
            throw new ApplicationException(i18n.tr("Konfigdatei {0} existiert bereits", f.getAbsolutePath()));
         }
      }

      return f;
   }

   public static synchronized PinTanWebConfig create() throws Exception {
      File f = createFilename();
      Logger.debug("generierter KonfigDateiname (createFilename) = " + f);
      WebPassport p = load(f);
      Logger.debug("OK: generiertes MashupPassport-Objekt beruhend auf der Konfig (WebPassport) = " + p);
      return new PinTanWebConfigImpl(p, f);
   }

   public static WebPassport load(File f) throws Exception {
      Logger.debug("MashupLog: create parameter for passport path " + f.getAbsolutePath());
      WebPassportUtils.setParam("client.passport.default", "PinTanWeb");
      WebPassportUtils.setParam("client.passport.PinTanWeb.filename", f.getAbsolutePath());
      WebPassportUtils.setParam("client.passport.PinTanWeb.init", "1");
      return AbstractWebPassport.getInstance("PinTanWeb");
   }

   public static synchronized void store(PinTanWebConfig config) throws Exception {
      if (config != null && config.getID() != null) {
         Logger.info("storing pin/tan web (non-hbci) config");
         String[] existing = settings.getList("config", new String[0]);
         boolean found = false;
         if (existing != null && existing.length > 0) {
            for (int i = 0; i < existing.length; i++) {
               if (existing[i].equals(config.getID())) {
                  Logger.info("updating existing config");
                  found = true;
                  break;
               }
            }
         }

         if (!found) {
            Logger.info("adding new pin/tan web (non-hbci) config");
            String[] newList = new String[existing.length + 1];
            System.arraycopy(existing, 0, newList, 0, existing.length);
            newList[existing.length] = config.getID();
            settings.setAttribute("config", newList);
         }

         WebPassport p = config.getPassport();
         Logger.debug("MashupPassport der nun gespeichert wird: " + p);
         Logger.info("saving passport config");
         p.saveChanges();
      } else {
         throw new ApplicationException(i18n.tr("Bitte wählen Sie die zu speichernde Konfiguration aus"));
      }
   }

   public static synchronized void delete(PinTanWebConfig config) throws ApplicationException {
      try {
         if (config != null && config.getID() != null) {
            String[] existing = settings.getList("config", new String[0]);
            if (existing.length == 0) {
               Logger.info("no configs found, nothing to delete");
            } else {
               Logger.debug("number of configs: " + existing.length);
               ArrayList<String> newList = new ArrayList<>();
               String id = config.getID();

               for (int i = 0; i < existing.length; i++) {
                  if (id.equals(existing[i])) {
                     Logger.info("deleting config for file " + id);
                  } else {
                     newList.add(existing[i]);
                  }
               }

               Logger.debug("new number of configs: " + newList.size());
               settings.setAttribute("config", newList.toArray(new String[newList.size()]));
            }
         } else {
            throw new ApplicationException(i18n.tr("Bitte wählen Sie die zu löschende Konfiguration aus"));
         }
      } catch (ApplicationException ae) {
         throw ae;
      } catch (OperationCanceledException oce) {
         throw oce;
      } catch (Exception e) {
         Logger.error("unable to delete pin/tan web (non-hbci) config", e);
         throw new ApplicationException(i18n.tr("Löschen fehlgeschlagen: {0}", e.getMessage()));
      }
   }

   public static synchronized PinTanWebConfig findByKonto(Konto konto) throws RemoteException, ApplicationException {
      GenericIterator i = getConfigs();
      if (!i.hasNext()) {
         throw new ApplicationException(i18n.tr("Bitte legen Sie zuerst eine PIN/TAN-Web-Konfiguration an"));
      }

      Logger.info("searching config for konto " + konto.getKontonummer() + ", blz: " + konto.getBLZ());
      PinTanWebConfig config = null;
      ArrayList<PinTanWebConfig> found = new ArrayList<>();

      while (i.hasNext()) {
         config = (PinTanWebConfig)i.next();
         Konto[] verdrahtet = config.getKonten();
         if (konto != null && verdrahtet != null && verdrahtet.length > 0) {
            for (int j = 0; j < verdrahtet.length; j++) {
               Konto k = verdrahtet[j];
               if (konto.equals(k)) {
                  Logger.info("found config via account. url: " + config.getURL());
                  return config;
               }
            }
         }

         String blz = config.getBLZ();
         if (blz != null && blz.equals(konto.getBLZ())) {
            Logger.info("found config. url: " + config.getURL());
            found.add(config);
         }
      }

      if (found.size() == 1) {
         config = found.get(0);
         Logger.info("using config. url: " + config.getURL());
         return config;
      }

      String text = i18n.tr("Mehrere zutreffende Konfigurationen gefunden. Bitte wählen Sie eine manuell aus.");
      if (found.size() == 0) {
         Logger.warn("no config found for this konto. Asking user");
         text = i18n.tr("Keine zutreffende Konfigurationen gefunden. Bitte wählen Sie eine manuell aus.");
      }

      SelectConfigDialog d = new SelectConfigDialog(1);
      d.setText(text);

      try {
         return (PinTanWebConfig)d.open();
      } catch (OperationCanceledException oce) {
         throw oce;
      } catch (Exception e) {
         Logger.error("error while choosing config", e);
         throw new ApplicationException(i18n.tr("Fehler bei der Auswahl der PIN/TAN-Konfiguration"));
      }
   }

   public static synchronized GenericIterator getConfigs() throws RemoteException {
      migrateToRelative();
      String[] found = settings.getList("config", new String[0]);
      ArrayList<PinTanWebConfigImpl> configs = new ArrayList<>();

      for (int i = 0; i < found.length; i++) {
         if (found[i] != null && found[i].length() > 0) {
            File f = toAbsolutePath(found[i]);
            if (f.exists()) {
               try {
                  WebPassport p = load(f);
                  configs.add(new PinTanWebConfigImpl(p, f));
               } catch (Exception e) {
                  Logger.error("unable to load config " + f.getAbsolutePath() + " - skipping", e);
               }
            }
         }
      }

      return PseudoIterator.fromArray(configs.toArray(new PinTanWebConfig[configs.size()]));
   }

   public static File toAbsolutePath(String filename) {
      File f = new File(filename);
      if (f.canRead() && f.isFile()) {
         return f;
      }

      String wp = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getWorkPath();
      return new File(wp + File.separator + "passports", filename);
   }

   public static String toRelativePath(String file) {
      return new File(file).getName();
   }

   private static void migrateToRelative() throws RemoteException {
      if (!inMigration) {
         inMigration = true;

         try {
            if (settings.getString("migration.276", null) == null) {
               Logger.info("migrating passport filenames to relative pathnames");
               String[] absolute = settings.getList("config", new String[0]);
               String[] relative = new String[absolute.length];

               for (int i = 0; i < absolute.length; i++) {
                  relative[i] = toRelativePath(absolute[i]);
                  Logger.info("  " + absolute[i] + " -> " + relative[i]);
               }

               settings.setAttribute("config", relative);
               Settings ppSettings = new Settings(PinTanWebConfig.class);
               absolute = ppSettings.getAttributes();

               for (int i = 0; i < absolute.length; i++) {
                  String rel = toRelativePath(absolute[i]);
                  ppSettings.setAttribute(rel, ppSettings.getString(absolute[i], null));
                  ppSettings.setAttribute(absolute[i], (String)null);
               }

               settings.setAttribute("migration.276", HBCI.DATEFORMAT.format(new Date()));
               return;
            }
         } finally {
            inMigration = false;
         }
      }
   }
}
