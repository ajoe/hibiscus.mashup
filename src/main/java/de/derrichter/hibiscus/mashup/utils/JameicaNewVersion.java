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
package de.derrichter.hibiscus.mashup.utils;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.gui.dialogs.NotifyDialog;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class JameicaNewVersion {
   static final String LogIdent = "[WebSync:currentJameicaVersionCheck] ";

   public static void check(String newJameicaVer, String newJameicaReleaseDate, ProgressMonitor updateMonitor) throws Exception {
      boolean isSelfException = false;
      updateMonitor.log("Überprüfe Jameica-Version ...");
      Logger.info("[WebSync:currentJameicaVersionCheck] Überprüfe Jameica-Version ...");

      try {
         String currentJameicaVer = null;
         String currentJameicaReleaseDate = null;

         try {
            currentJameicaVer = Application.getManifest().getVersion().toString();
            currentJameicaReleaseDate = Application.getBuildDate();
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Jameica-Version konnte nicht ermittelt werden. Stellen Sie sicher, dass Jameica in der neuen Version " + newJameicaVer + " installiert ist"
            );
         }

         Logger.debug("[WebSync:currentJameicaVersionCheck] newcurrentJameicaVer: " + newJameicaVer);
         Logger.debug("[WebSync:currentJameicaVersionCheck] newJameicaReleaseDate: " + newJameicaReleaseDate);
         Logger.debug("[WebSync:currentJameicaVersionCheck] currentJameicaVer: " + currentJameicaVer);
         Logger.debug("[WebSync:currentJameicaVersionCheck] currentJameicaReleaseDate: " + currentJameicaReleaseDate);
         if (StringCharUtils.isNullOrEmptyOrNothing(currentJameicaReleaseDate)) {
            currentJameicaReleaseDate = new SimpleDateFormat("yyyyMMdd").format(new Date());
         }

         Date newJameicaReleaseDateObject = new SimpleDateFormat("yyyyMMdd").parse(newJameicaReleaseDate);
         Date currentJameicaReleaseDateObject = new SimpleDateFormat("yyyyMMdd").parse(currentJameicaReleaseDate);
         currentJameicaVer = currentJameicaVer.split("-")[0];
         String[] newJameicaArray = newJameicaVer.split("\\.");
         Logger.debug(
            "[WebSync:currentJameicaVersionCheck] minJameicaArray[0]: "
               + newJameicaArray[0]
               + " / in parseFloat: "
               + Float.parseFloat(newJameicaArray[0])
               + "    und    minJameicaArray[1]: "
               + newJameicaArray[1]
               + " / in parseFloat: "
               + Float.parseFloat(newJameicaArray[1])
               + "    und    minJameicaArray[2]: "
               + newJameicaArray[2]
               + " / in parseFloat: "
               + Float.parseFloat(newJameicaArray[2])
         );
         String[] jameicaVerArray = currentJameicaVer.split("\\.");
         Logger.debug(
            "[WebSync:currentJameicaVersionCheck] currentJameicaVerArray[0]: "
               + jameicaVerArray[0]
               + " / in parseFloat: "
               + Float.parseFloat(jameicaVerArray[0])
               + "    und    currentJameicaVerArray[1]: "
               + jameicaVerArray[1]
               + " / in parseFloat: "
               + Float.parseFloat(jameicaVerArray[1])
               + "    und    currentJameicaVerArray[2]: "
               + jameicaVerArray[2]
               + " / in parseFloat: "
               + Float.parseFloat(jameicaVerArray[2])
         );
         if (Float.parseFloat(jameicaVerArray[0]) < Float.parseFloat(newJameicaArray[0])
            || Float.parseFloat(jameicaVerArray[0]) == Float.parseFloat(newJameicaArray[0])
               && Float.parseFloat(jameicaVerArray[1]) < Float.parseFloat(newJameicaArray[1])
            || Float.parseFloat(jameicaVerArray[0]) == Float.parseFloat(newJameicaArray[0])
               && Float.parseFloat(jameicaVerArray[1]) == Float.parseFloat(newJameicaArray[1])
               && Float.parseFloat(jameicaVerArray[2]) < Float.parseFloat(newJameicaArray[2])) {
            if (!Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().getBoolean("jameicaVersionHasChecked", false)) {
               NotifyDialog d = new NotifyDialog(1);
               d.setSideImage(de.willuhn.jameica.gui.util.SWTUtil.getImage("webdialog-warn.png"));
               d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Warnung)"));
               d.setText(
                  "Ihre Jameica-Version ist veraltet!\n\nDie neue Version "
                     + newJameicaVer
                     + " ist verfügbar.\n(Ihre derzeitige Version ist "
                     + currentJameicaVer
                     + ")\n\n\nEs wird empfohlen ein Upgrade mit dem Rundum-Sorglos-Paket durchzuführen.\nDieses können Sie unter https://hibiscus-mashup.derrichter.de/index.php/download für die meisten Plattformen herunterladen."
               );
               d.open();
            }

            updateMonitor.log(
               "WARNUNG: Jameica-Version ist veraltet! Neue Version "
                  + newJameicaVer
                  + " ist verfügbar. (Ihre derzeitige Version ist "
                  + currentJameicaVer
                  + ")"
            );
            Logger.warn(
               "[WebSync:currentJameicaVersionCheck] Jameica-Version ist veraltet! Neue Version "
                  + newJameicaVer
                  + " ist verfügbar. (Ihre derzeitige Version ist "
                  + currentJameicaVer
                  + ")"
            );
         } else if (currentJameicaReleaseDateObject.getTime() < newJameicaReleaseDateObject.getTime()) {
            if (!Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().getBoolean("jameicaVersionHasChecked", false)) {
               NotifyDialog d = new NotifyDialog(1);
               d.setSideImage(de.willuhn.jameica.gui.util.SWTUtil.getImage("webdialog-warn.png"));
               d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Warnung)"));
               d.setText(
                  "Ihre Jameica-Version ist veraltet!\n\nDie neue Version "
                     + newJameicaVer
                     + " vom "
                     + new SimpleDateFormat("dd.MM.yyyy").format(newJameicaReleaseDateObject)
                     + " ist verfügbar.\n(Ihre derzeitige Version ist zwar "
                     + currentJameicaVer
                     + ", aber vom "
                     + new SimpleDateFormat("dd.MM.yyyy").format(currentJameicaReleaseDateObject)
                     + " und damit älter!)\n\n\nEs wird empfohlen ein Upgrade mit dem Rundum-Sorglos-Paket durchzuführen.\nDieses können Sie unter https://hibiscus-mashup.derrichter.de/index.php/download für die meisten Plattformen herunterladen."
               );
               d.open();
            }

            updateMonitor.log(
               "WARNUNG: Jameica-Version ist veraltet! Die neue Version "
                  + newJameicaVer
                  + " vom "
                  + new SimpleDateFormat("dd.MM.yyyy").format(newJameicaReleaseDateObject)
                  + " ist verfügbar. (Ihre derzeitige Version ist zwar "
                  + currentJameicaVer
                  + ", aber vom "
                  + new SimpleDateFormat("dd.MM.yyyy").format(currentJameicaReleaseDateObject)
                  + " und damit älter!)"
            );
            Logger.warn(
               "[WebSync:currentJameicaVersionCheck] Jameica-Version ist veraltet! Die neue Version "
                  + newJameicaVer
                  + " vom "
                  + new SimpleDateFormat("dd.MM.yyyy").format(newJameicaReleaseDateObject)
                  + " ist verfügbar. (Ihre derzeitige Version ist zwar "
                  + currentJameicaVer
                  + ", aber vom "
                  + new SimpleDateFormat("dd.MM.yyyy").format(currentJameicaReleaseDateObject)
                  + " und damit älter!)"
            );
         } else {
            updateMonitor.log("OK: Jameica-Version " + currentJameicaVer + " installiert und aktiv");
            Logger.info("[WebSync:currentJameicaVersionCheck] OK: Jameica-Version " + currentJameicaVer + " installiert und aktiv");
         }

         Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute("jameicaVersionHasChecked", true);
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("(currentJameicaVersion): " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
