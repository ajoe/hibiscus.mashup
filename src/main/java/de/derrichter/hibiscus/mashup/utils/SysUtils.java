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

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.ZipFileUtils;
import de.derrichter.finance.websync.utils.webdrivertools.HTMLUnitUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.gui.dialogs.YesNoDialog;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.plugin.Plugin;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.filefilter.DirectoryFileFilter;
import org.apache.commons.io.filefilter.RegexFileFilter;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlElement;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.WebDriver;

public class SysUtils extends Auth {
   public static final String SUPPORT_TEMP_PATH = de.derrichter.finance.websync.utils.SysUtils.SUPPORT_TEMP_PATH;
   private static final Set<KontoType> SUPPORTED = new HashSet<>(
      Arrays.asList(KontoType.GIRO, KontoType.SPAR, KontoType.FESTGELD, KontoType.KREDITKARTE, KontoType.SONSTIGE)
   );

   public static void createSupportPack(
      Object webDriver,
      ProgressMonitor monitor,
      boolean includeLogs,
      Exception errorResult,
      String logoPath,
      String bankName
   ) throws Exception {
      if (!Application.getConfig().getLogLevel().toUpperCase().equals("TRACE") && includeLogs) {
         WebDialogs.notifyError(
            "Abbruch:\nEs ist zwar eingestellt, dass ein Support-Paket auf dem Desktop abgelegt werden soll,\naber das Log-Level ist nicht auf TRACE eingstellt!\n\nStellen Sie zuerst in den Jameica-Einstellungen das Log-Level auf den Modus TRACE ein und wiederholen Sie dann den Abruf.\nDas Erstellen des Support-Pakets wurde daher abgebrochen!\n\nVergessen Sie danach nicht das Log-Level wieder auf INFO zu stellen!\n\n\n(Dieses Verhalten kann in den Synchronisierungsoptionen des Kontos deaktiviert werden)", // Fork 1.0.24: „danach“ statt „nach dem Versand des Support-Pakets“
            logoPath
         );
         monitor.log("WARNUNG: Erstellen von Support-Paket abgebrochen, da das Log-Level nicht auf TRACE eingstellt ist!");
         Logger.warn("WARNUNG: Erstellen von Support-Paket abgebrochen, da das Log-Level nicht auf TRACE eingstellt ist!");
      } else {
         String jameicaUserPath = Application.getConfig().getUserPluginDir().getAbsolutePath() + File.separator + ".." + File.separator;
         String fileName = "Mashup-SupportPack_" + bankName + "-SyncError_" + new Date().getTime();
         String screenshotFilePath = System.getProperty("java.io.tmpdir") + File.separator + fileName + ".png";
         String logFilePath = Application.getConfig().getLogFile();
         String supportPackPath = FileSysUtils.getUsersDesktop() + File.separator + fileName + ".zip";
         if (webDriver != null) {
            Logger.debug("WebDriver Class Instance is: " + webDriver.getClass());
            if (webDriver instanceof WebDriver) {
               try {
                  if (!((WebDriver)webDriver).getWindowHandles().isEmpty()) {
                     SeleniumUtils.takeSeleniumSnapshot(
                        (WebDriver)webDriver,
                        fileName.replace("Mashup-SupportPack_", "Capture_EndSession_")
                     );
                  }

                  SeleniumUtils.quitBrowserDriver((WebDriver)webDriver);
               } catch (NoSuchSessionException ignored) {
               }
            } else if (webDriver instanceof WebClient) {
               try {
                  if (((WebClient)webDriver).getCurrentWindow() != null && !((WebClient)webDriver).getCurrentWindow().isClosed()) {
                     String fName = fileName.replace("Mashup-SupportPack_", "CodeCapture_EndSession_") + ".html";
                     String folderName = fName.substring(0, fName.lastIndexOf("."));
                     String folderPath = SUPPORT_TEMP_PATH + folderName;
                     File savePath = new File(folderPath + File.separator + fName);
                     HTMLUnitUtils.saveCurrentPageAsScreenshot(
                        (WebClient)webDriver, savePath, logoPath, bankName
                     );
                  }

                  ((WebClient)webDriver).close();
               } catch (NoSuchSessionException ignored2) {
               }
            } else {
               FileUtils.writeStringToFile(
                  new File(SUPPORT_TEMP_PATH + File.separator + fileName.replace("Mashup-SupportPack_", "NoCapture_EndSession_noImplementWebDriver") + ".info"),
                  "NoCapture_EndSession_noImplementWebDriver",
                  "UTF-8",
                  false
               );
            }
         } else {
            FileUtils.writeStringToFile(
               new File(SUPPORT_TEMP_PATH + File.separator + fileName.replace("Mashup-SupportPack_", "NoCapture_EndSession_WebDriverIsNULL") + ".info"),
               "NoCapture_EndSession_WebDriverIsNULL",
               "UTF-8",
               false
            );
         }

         if (includeLogs) {
            FileUtils.copyFileToDirectory(new File(logFilePath), new File(SUPPORT_TEMP_PATH));
            long jameicaLogTime = new File(logFilePath).lastModified();
            Logger.debug("LogFileDate: " + jameicaLogTime);
            FileUtils.writeStringToFile(
               new File(SUPPORT_TEMP_PATH + File.separator + "jameica.log"),
               "\n\n\nStacktrace of the error that led to the termination:\n====================================================\n\n"
                  + ExceptionUtils.getStackTrace(errorResult),
               "UTF-8",
               true
            );
            File[] nextLastLogArchives = FileSysUtils.getTheNewestFiles(jameicaUserPath, "gz", 7);
            if (nextLastLogArchives != null) {
               long lastLogArchiveTime = jameicaLogTime;

               for (File logArchiv : nextLastLogArchives) {
                  long nextLogArchiveTime = logArchiv.lastModified();
                  Logger.debug("nextLogArchiveTime: " + nextLogArchiveTime);
                  if (nextLogArchiveTime >= lastLogArchiveTime || lastLogArchiveTime - nextLogArchiveTime >= 240000L) {
                     break;
                  }

                  FileUtils.copyFileToDirectory(logArchiv, new File(SUPPORT_TEMP_PATH));
                  lastLogArchiveTime = nextLogArchiveTime;
               }
            }
         }

         for (File supportFile : FileUtils.listFiles(new File(SUPPORT_TEMP_PATH), new RegexFileFilter("^.*\\.(log|html)$"), DirectoryFileFilter.DIRECTORY)) {
            Logger.debug("check file data: " + supportFile.getAbsolutePath());
            Path filePath = Paths.get(supportFile.getAbsolutePath());
            String content = new String(Files.readAllBytes(filePath), StandardCharsets.UTF_8);
            content = content.replace(Auth.currentUsername, "*******");
            content = content.replace(Auth.currentPassword, "*******");
            Files.write(filePath, content.getBytes(StandardCharsets.UTF_8));
         }

         clearSupportPassCache();
         ZipFileUtils.compressDirectory(new File(SUPPORT_TEMP_PATH), false, new File(supportPackPath));
         Logger.info(
            "INFO: Von dem aufgetretenen Fehler wurde ein Support-Paket auf dem Desktop abgelegt! Datei: "
               + fileName
               + ".zip (Pfad: "
               + FileSysUtils.getUsersDesktop()
               + ")"
         );
         monitor.log(
            "INFO: Von dem aufgetretenen Fehler wurde ein Support-Paket auf dem Desktop abgelegt! Datei: "
               + fileName
               + ".zip (Pfad: "
               + FileSysUtils.getUsersDesktop()
               + ")"
         );
         WebDialogs.notifyError(
            "Von dem aufgetretenen Fehler des "
               + bankName.replace("&", "&&")
               + "-Sync wurde ein Support-Paket auf dem Desktop abgelegt!\n\nDatei:\n"
               + fileName
               + ".zip\n(Pfad: "
               + FileSysUtils.getUsersDesktop()
               // Fork 1.0.24: Paket nicht verschicken (bisher „immer nur persönlich an den Entwickler“), dafür Verweis auf den Diagnose-Bericht
               + ")\n\nACHTUNG: Bitte verschicken oder veröffentlichen Sie dieses Paket nicht.\nEs enthält Namen, IBAN und Umsätze und ist nur für Sie selbst gedacht.\n\nZum Melden des Fehlers nutzen Sie bitte den Diagnose-Bericht\n(Menü Mashup -> Diagnose-Bericht).\n\n\n(Dieses Verhalten kann in den Synchronisierungsoptionen des Kontos deaktiviert werden)",
            logoPath
         );
         FileSysUtils.forceDeleteTarget(new File(SUPPORT_TEMP_PATH));
         FileSysUtils.forceDeleteTarget(new File(screenshotFilePath));
      }
   }

   public static void clearSupportPassCache() {
      Auth.currentUsername = null;
      Auth.currentPassword = null;
   }

   public static void debug(String path, String dateiname, String options, List<String> seiten) {
      try {
         if (options.toLowerCase().contains("save")) {
            YesNoDialog d = new YesNoDialog(1);
            d.setTitle("Speichern");
            d.setText("Sollen die Debug-Informationen gespeichert werden?\nZiel: " + new File(path, dateiname + ".zip"));

            try {
               Boolean choice = (Boolean)d.open();
               if (!choice) {
                  return;
               }
            } catch (Exception e) {
               return;
            }

            try {
               ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(new File(path, dateiname + ".zip")));
               int i = 0;

               for (String x : seiten) {
                  ZipEntry ze = new ZipEntry(dateiname + "." + i + ".html");
                  zip.putNextEntry(ze);
                  zip.write(x.getBytes(Charset.forName("UTF-8")));
                  zip.closeEntry();
                  i++;
               }

               zip.close();
            } catch (IOException e) {
               throw new ApplicationException(e);
            }
         }
      } catch (Exception e) {
         Logger.error("Zusammenstellung der Debug-Informationen fehlgeschlagen", e);
      }
   }

   public static String getWorkingDir(Class<? extends Plugin> class1) {
      return Application.getPluginLoader().getPlugin(class1).getResources().getWorkPath();
   }

   public static Double getDoubleFromZahl(String s) {
      return Double.parseDouble(s.replace(".", "").replace(",", "."));
   }

   public static void report(List<? extends HtmlElement> byXPath) {
      Logger.warn("Mögliche alternative Elemente:");

      for (HtmlElement x : byXPath) {
         Logger.warn("- " + x.getTagName() + " Attribute: " + x.getAttributesMap().entrySet().toString());
      }
   }

   public static boolean hasRightKontoType(Konto k) {
      if (k == null) {
         return false;
      }

      KontoType kt = null;

      try {
         if (k.hasFlag(2)) {
            return false;
         }

         kt = KontoType.find(k.getAccountType());
         return kt == null ? false : SUPPORTED.contains(kt);
      } catch (RemoteException re) {
         Logger.error("unable to determine support for account-type " + kt, re);
         return false;
      }
   }

   public static Konto getKontoByID(String id) throws RemoteException {
      DBIterator liste = Settings.getDBService().createList(Konto.class);
      liste.addFilter("id=" + id);
      return liste.hasNext() ? (Konto)liste.next() : null;
   }

   public static java.sql.Date getSQLDate(Date d) {
      return new java.sql.Date(d.getTime());
   }
}
