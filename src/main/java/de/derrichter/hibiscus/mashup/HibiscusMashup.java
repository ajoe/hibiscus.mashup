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
package de.derrichter.hibiscus.mashup;

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.derrichter.hibiscus.mashup.tools.LegacyAddonsMelder;
import de.derrichter.hibiscus.mashup.tools.LegacyWebsyncRemover;
import de.derrichter.hibiscus.mashup.tools.Migration;
import de.derrichter.hibiscus.mashup.tools.UpdateNotice;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.gui.CustomDateFormat;
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.plugin.Version;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.util.CustomDecimalFormat;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.io.File;
import java.io.IOException;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Properties;

public class HibiscusMashup extends AbstractPlugin {
   public static DateFormat LONGDATEFORMAT = new SimpleDateFormat("dd.MM.yyyy HH:mm");
   public static DateFormat DATEFORMAT = new CustomDateFormat("dd.MM.yyyy");
   public static DecimalFormat DECIMALFORMAT = new CustomDecimalFormat();

   @Override
   public void init() throws ApplicationException {
      Logger.info("starting init process for hibiscus mashup");
      // Fork 1.0.26: Die eigene Mashup-Datenbank mit der Versions-Tabelle entfällt; sie wird nicht mehr angelegt.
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

      // Fork 1.0.25: Mitgelieferte Fonts (Open Sans / Linux Biolinum) entfernt; die Dialoge
      // verwenden jetzt die Systemschrift. Jameica liefert keine eigenen Font-Dateien mit.
      Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute("jameicaVersionHasChecked", false);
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

      // Fork 1.0.19: kein Zurücksetzen von hasAlreadySynced mehr, der Merker entfällt (siehe AbrufRunde)
      deleteQuietly(new File(Application.getConfig().getWorkDir(), "chromedriver.log"), "ChromeDriver-Log");
      deleteQuietly(new File(System.getProperty("java.io.tmpdir"), "syncWebClient_ScreenCaptureTmp"), "Sichtkontrolle-Temp");
      deleteQuietly(new File(SysUtils.SUPPORT_TEMP_PATH), "SupportPack-Temp");


      super.shutDown();
   }
}
