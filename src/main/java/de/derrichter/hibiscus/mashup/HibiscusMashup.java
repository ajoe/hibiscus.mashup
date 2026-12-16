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
package de.derrichter.hibiscus.mashup;

import de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.derrichter.hibiscus.mashup.server.DBSupportH2Impl;
import de.derrichter.hibiscus.mashup.server.MashupDBServiceImpl;
import de.derrichter.hibiscus.mashup.tools.LegacyAddonsMelder;
import de.derrichter.hibiscus.mashup.tools.LegacyWebsyncRemover;
import de.derrichter.hibiscus.mashup.tools.Migration;
import de.derrichter.hibiscus.mashup.tools.MigrationTools;
import de.derrichter.hibiscus.mashup.tools.UpdateNotice;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBObject;
import de.willuhn.jameica.hbci.gui.CustomDateFormat;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.server.HBCIDBServiceImpl;
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.plugin.Version;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.util.CustomDecimalFormat;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.rmi.RemoteException;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Properties;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.widgets.Display;

public class HibiscusMashup extends AbstractPlugin {
   public static DateFormat LONGDATEFORMAT = new SimpleDateFormat("dd.MM.yyyy HH:mm");
   public static DateFormat DATEFORMAT = new CustomDateFormat("dd.MM.yyyy");
   public static DateFormat FASTDATEFORMAT = new SimpleDateFormat("ddMMyyyy");
   public static DecimalFormat DECIMALFORMAT = new CustomDecimalFormat();

   @Override
   public void init() throws ApplicationException {
      Logger.info("starting init process for hibiscus mashup");
      this.call(MashupDBService::checkConsistency);
      String path = MashupSettings.getWorkPath() + "/passports/";
      Logger.info("MashupPassport-Verzeichnis: " + path);
      File f = new File(path);
      if (!f.exists()) {
         f.mkdirs();
      }

      Application.getCallback().getStartupMonitor().setStatusText("hibiscus.mashup: run db-migration prozess");
      Logger.info("starting db-migration process to hibiscus mashup");

      try {
         Migration.runOnDBobjects();
      } catch (Exception error) {
         Logger.error("Migration der Datenbank fehlerhaft:\n", error);
      }

      Application.getCallback().getStartupMonitor().setStatusText("hibiscus.mashup: loading fonts");
      Logger.info("loading fonts to hibiscus mashup");

      try {
         ArrayList<String> loadingFonts = new ArrayList<>();
         loadingFonts.add("resources/fonts/linux-biolinum-bold.otf");
         loadingFonts.add("resources/fonts/linux-biolinum-italic.otf");
         loadingFonts.add("resources/fonts/linux-biolinum-regular.otf");
         loadingFonts.add("resources/fonts/open-sans-bold.ttf");
         loadingFonts.add("resources/fonts/open-sans-bolditalic.ttf");
         loadingFonts.add("resources/fonts/open-sans-italic.ttf");
         loadingFonts.add("resources/fonts/open-sans-regular.ttf");
         ArrayList<InputStream> inputStreamFontsAWT = new ArrayList<>();

         for (int resource = 0; resource < loadingFonts.size(); resource++) {
            inputStreamFontsAWT.add(this.getClass().getClassLoader().getResourceAsStream(loadingFonts.get(resource)));
         }

         for (int stream = 0; stream < inputStreamFontsAWT.size(); stream++) {
            try {
               GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(Font.createFont(0, inputStreamFontsAWT.get(stream)));
               inputStreamFontsAWT.get(stream).close();
            } catch (Exception error) {
               Logger.error("error createFont: " + loadingFonts.get(stream) + ":", error);
            }
         }

         ArrayList<InputStream> inputStreamFontsSWT = new ArrayList<>();

         for (int resource = 0; resource < loadingFonts.size(); resource++) {
            inputStreamFontsSWT.add(this.getClass().getClassLoader().getResourceAsStream(loadingFonts.get(resource)));
         }

         for (int resource = 0; resource < loadingFonts.size(); resource++) {
            File tempfile_Font = File.createTempFile(loadingFonts.get(resource), loadingFonts.get(resource).substring(loadingFonts.get(resource).length() - 4));

            try {
               FileUtils.copyInputStreamToFile(inputStreamFontsSWT.get(resource), tempfile_Font);
            } catch (Exception error) {
               Logger.error("error write font to file: " + loadingFonts.get(resource) + " to " + tempfile_Font.getAbsolutePath() + ":", error);
            }

            Display.getCurrent().loadFont(tempfile_Font.getAbsolutePath());
         }
      } catch (Exception error) {
         Logger.error("Schriftarten einlesen fehlerhaft: ", error);
      }

      Logger.trace("*** Check if known Fonts are loaded in List all AWT-Font (is it not loaded, then list and show nothing here):");
      String[] fontsAWT = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();

      for (int i = 0; i < fontsAWT.length; i++) {
         if (fontsAWT[i].contains("Linux") || fontsAWT[i].contains("Open Sans")) {
            Logger.trace("found loaded awt-font: " + fontsAWT[i]);
         }
      }

      Logger.trace("*** Check if known Fonts are loaded in List all SWT-Fonts (is it not loaded, then list and show nothing here):");
      FontData[] fontsSWT = Display.getCurrent().getFontList(null, true);

      for (int i = 0; i < fontsSWT.length; i++) {
         if (fontsSWT[i].getName().contains("Linux") || fontsSWT[i].getName().contains("Open Sans")) {
            Logger.trace("found loaded swt-font: " + fontsSWT[i].getName() + " " + fontsSWT[i].getStyle());
         }
      }

      Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute("jameicaVersionHasChecked", false);
   }

   @Override
   public void install() throws ApplicationException {
      this.call(MashupDBService::install);
   }

   /**
    * Fork: Jameica ruft diese Methode beim ersten Start nach einem Update mit der bisher installierten
    * Version auf (gespeichert in cfg/de.willuhn.jameica.plugin.PluginLoader.properties).
    */
   @Override
   public void update(Version oldVersion) throws ApplicationException {
      super.update(oldVersion);
      UpdateNotice.log(oldVersion, this.getManifest().getVersion());
   }

   @Override
   public void uninstall(boolean deleteUserData) throws ApplicationException {
      if (deleteUserData) {
         try {
            Logger.info("deleting hibiscus mashup wallet");
            MashupSettings.getWallet().deleteAll(null);
         } catch (Exception e) {
            Logger.error("unable to delete mashup wallet", e);
         }
      }
   }

   private void call(HibiscusMashup.ServiceCall call) throws ApplicationException {
      if (!Application.inClientMode()) {
         MashupDBServiceImpl service = null;

         try {
            service = new MashupDBServiceImpl();
            service.start();
            call.call(service);
         } catch (ApplicationException ae) {
            throw ae;
         } catch (Exception e) {
            Logger.error("unable to init mashup-db service", e);
            I18N i18n = this.getResources().getI18N();
            String msg = i18n.tr("HibiscusMashup-Datenbank konnte nicht initialisiert werden.\n\n{0} ", e.getMessage());
            String driver = MashupDBService.SETTINGS.getString("database.driver", null);
            if (driver != null && driver.equals(DBSupportH2Impl.class.getName())) {
               msg = msg
                  + "\n\nMöglicherweise ist die Hibiscus-Datenbank defekt. Klicken Sie bitte auf \"Datei>Backups verwalten\", wählen Sie das Backup vom letzten Tag aus, an dem der Fehler noch nicht auftrat und klicken Sie anschließend auf \"Ausgewähltes Backup wiederherstellen...\". Beim nächsten Start von Hibiscus wird das Backup automatisch wiederhergestellt. Sollte sich das Problem hierdurch nicht beheben lassen, besuchen Sie bitte http://www.willuhn.de/wiki/doku.php?id=support:fehlermelden";
            }

            throw new ApplicationException(msg, e);
         } finally {
            if (service != null) {
               try {
                  service.stop(true);
               } catch (Exception e) {
                  Logger.error("error while closing mashup-db service", e);
               }
            }
         }
      }
   }

   public HibiscusMashup() throws Exception {
      // Fork: Finance.Websync ist jetzt Bestandteil dieses Plugins (hibiscus.mashup.jar).
      // Ein noch installiertes, separates Plugin 'finance.websync' wird automatisch zum Löschen beim
      // nächsten Start vorgemerkt; bis dahin startet Mashup nicht (sonst doppelte Klassen).
      LegacyWebsyncRemover.removeIfInstalled();

      // Fork 1.0.13: Die Add-ons hibiscus.scripting.* (Selenium, HtmlUnit, POI …) sind seit dem Fork
      // überflüssig und können mit ihren älteren Bibliotheken im gemeinsamen Classloader die dieses
      // Plugins verdecken (Issue #19). Sie gehören einem anderen Anbieter, werden deshalb nur gemeldet
      // (Log und Diagnose-Bericht), nicht automatisch gelöscht.
      LegacyAddonsMelder.meldeIfInstalled();

      // Fork: Der frühere Selbst-Installer (Nachladen von Komponenten, Löschen von Dateien anderer
      // Plugins) und die Dateisystem-Migration aus der Hibiscus-Scripting-Zeit wurden entfernt.
      deleteQuietly(new File(System.getProperty("java.io.tmpdir"), "syncWebClient_ScreenCaptureTmp"), "Sichtkontrolle-Temp");
      deleteQuietly(new File(SysUtils.SUPPORT_TEMP_PATH), "SupportPack-Temp");
      WebPassportUtils.init(new Properties());
   }

   private static void deleteQuietly(File file, String description) {
      try {
         if (file.exists()) {
            FileSysUtils.forceDeleteTarget(file);
         }
      } catch (Exception error) {
         Logger.error("Löschen von " + description + " fehlgeschlagen: " + error.getMessage());
      }
   }

   @Override
   public void shutDown() {
      Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute("jameicaVersionHasChecked", false);

      try {
         Logger.info("INFO: Es wird nun noch der Status 'In Sitzung bereits synchronisiert' für jedes zutreffende Konto zurücksetzt ...");

         HBCIDBServiceImpl db;

         try {
            db = (HBCIDBServiceImpl)Application.getServiceFactory().lookup(Class.forName("de.willuhn.jameica.hbci.HBCI"), "database");
         } catch (Exception error) {
            throw new Exception("Kein Datenbankzugriff für  möglich. Abfrage von zutreffenden Konten nicht möglich");
         }

         DBIterator<DBObject> kontolist = db.createList((Class<? extends DBObject>) Class.forName("de.willuhn.jameica.hbci.rmi.Konto"));

         while (kontolist.hasNext()) {
            Konto konto = (Konto)kontolist.next();
            if (!konto.hasFlag(1)) {
               Logger.trace("check account has already synced: " + konto.getBezeichnung() + " (flags: " + konto.getFlags() + ")");
               MigrationTools.setEmptyStringOnAccFields(konto);
               if ((konto.getBLZ().equals("12030000") || konto.getBic().toUpperCase().equals("BYLADEM1001"))
                     && konto.getKontonummer().toUpperCase().equals("0001999333")
                  || (konto.getBLZ().equals("12030000") || konto.getBic().toUpperCase().equals("BYLADEM1001"))
                     && konto.getKontonummer().toUpperCase().equals("0029995552")
                  // Fork 1.0.10: BLZ-Liste mit contains statt equals (String mit Liste verglichen war immer false), wie bei Postbank (Santander)
                  || InstitutOptions.BLZ.contains(konto.getBLZ())
                  || konto.getBic().toUpperCase().equals("SCFBDE33XXX")) {
                  Logger.info("Konto '" + konto.getLongName() + " wird zurückgesetzt (Flag 'In Sitzung bereits synchronisiert' auf 'false')");
                  konto.setMeta("hasAlreadySynced", "FALSE");
               }
            }
         }
      } catch (Exception error) {
         Logger.error("Zurücksetzen der Konten mit dem Flag 'In Sitzung bereits synchronisiert' fehlerhaft verlaufen:\n", error);
      }

      deleteQuietly(new File(Application.getConfig().getWorkDir(), "chromedriver.log"), "ChromeDriver-Log");
      deleteQuietly(new File(System.getProperty("java.io.tmpdir"), "syncWebClient_ScreenCaptureTmp"), "Sichtkontrolle-Temp");
      deleteQuietly(new File(SysUtils.SUPPORT_TEMP_PATH), "SupportPack-Temp");

      File folder = new File(System.getProperty("java.io.tmpdir"));
      File[] fonts = folder.listFiles((dir, name) -> name.matches("^(linux-biolinum[^.]+|open-sans[^.]+)\\.[^.]+(\\.ttf|\\.otf)$"));
      Logger.debug("deleting temp-fonts: " + ArrayUtils.toString(fonts));

      for (File file : fonts) {
         if (!file.delete()) {
            Logger.info("can't remove (maybe is in use), set it to delete on exit: " + file.getAbsolutePath());

            try {
               FileUtils.forceDeleteOnExit(file);
            } catch (IOException error) {
               Logger.info("forceDeleteOnExit failed");
            }
         }
      }

      super.shutDown();
   }

   private interface ServiceCall {
      void call(MashupDBService service) throws ApplicationException, RemoteException;
   }
}
