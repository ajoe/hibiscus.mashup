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

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.check.JavaVersion;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.MashupSettings;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import de.derrichter.hibiscus.mashup.crossover.utils.SyncPropertiesHelper;
import de.derrichter.hibiscus.mashup.utils.JameicaNewVersion;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.annotation.Lifecycle;
import de.willuhn.annotation.Lifecycle.Type;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.AbstractSynchronizeBackend;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJob;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobSepaUeberweisung;
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.plugin.Plugin;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.NoSuchFileException;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import org.apache.commons.lang3.exception.ExceptionUtils;

@Lifecycle(Type.CONTEXT)
public class WebSynchronizeBackend extends AbstractSynchronizeBackend<WebSynchronizeJobProvider> {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
   private boolean newFirstRun = true;

   protected AbstractSynchronizeBackend<WebSynchronizeJobProvider>.JobGroup createJobGroup(Konto k) {
      return new WebSynchronizeBackend.WebSyncJobGroup(k);
   }

   protected Class<WebSynchronizeJobProvider> getJobProviderInterface() {
      return WebSynchronizeJobProvider.class;
   }

   @Override
   public List<String> getPropertyNames(Konto konto) {
      try {
         List<String> properties = konto != null && !konto.hasFlag(1) ? MashupChecker.getWebSyncAbruf(konto).insertProperties(konto) : null;
         // Fork 1.0.25: Ablagepfad fuer alle Collector mit Support-Paket-Option ergaenzen
         return SyncPropertiesHelper.addSupportPackPath(properties);
      } catch (RemoteException re) {
         Logger.error("unable to determine property-names", re);
         return null;
      } catch (ApplicationException e) {
         Logger.error("unable to determine property-names", e);
         return null;
      }
   }

   @Override
   public boolean supports(Class<? extends SynchronizeJob> type, Konto konto) {
      if (type == SynchronizeJobSepaUeberweisung.class) {
         try {
            return MashupChecker.getWebSyncTransfer(konto) != null;
         } catch (RemoteException re) {
            Logger.error("unable to check for non-HBCI (Mashup) support", re);
         } catch (ApplicationException e) {
            Logger.error("unable to check for non-HBCI (Mashup) support", e);
         }
      }

      boolean b = super.supports(type, konto);
      if (!b) {
         return false;
      }

      try {
         return MashupChecker.getWebSyncAbruf(konto) != null;
      } catch (RemoteException re) {
         Logger.error("unable to check for non-HBCI (Mashup) support", re);
      } catch (ApplicationException e) {
         Logger.error("unable to check for non-HBCI (Mashup) support", e);
      }

      return false;
   }

   @Override
   public List<Konto> getSynchronizeKonten(Konto k) {
      List<Konto> list = super.getSynchronizeKonten(k);
      List<Konto> result = new ArrayList<>();

      for (Konto konto : list) {
         result.add(konto);
      }

      return result;
   }

   // Fork 1.0.19: merkt sich die Konten dieses Abrufs für Institute, die mit einer Anmeldung mehrere Konten abrufen (Issue #21)
   @Override
   public synchronized SynchronizeSession execute(List<SynchronizeJob> jobs) throws ApplicationException {
      if (this.getCurrentSession() == null) { // sonst läuft noch ein Abruf und Hibiscus lehnt den neuen ab
         try {
            AbrufRunde.setzeAktuelle(AbrufRunde.aus(jobs));
         } catch (RemoteException error) {
            throw new ApplicationException("Konten für den Abruf nicht lesbar: " + error.getMessage(), error);
         }
      }

      return super.execute(jobs);
   }

   @Override
   public String getName() {
      return i18n.tr("non-HBCI (Hibiscus.Mashup)");
   }

   protected class WebSyncJobGroup extends AbstractSynchronizeBackend<WebSynchronizeJobProvider>.JobGroup {
      protected WebSyncJobGroup(Konto k) {
         super(k);
         WebSynchronizeBackend.this.newFirstRun = true;
      }

      protected void sync() throws Exception {
         ProgressMonitor monitor = WebSynchronizeBackend.this.worker.getMonitor();
         Konto konto = this.getKonto();
         String kontoLongName = konto.getLongName();
         int step = 100 / WebSynchronizeBackend.this.worker.getSynchronization().size();

         try {
            File supportTemp = new File(SysUtils.SUPPORT_TEMP_PATH);
            if (supportTemp.exists()) {
               FileSysUtils.forceDeleteTarget(supportTemp);
            }
         } catch (Exception error) {
            Logger.error("Löschen des SupportPack-Temp fehlgeschlagen: " + error.getMessage());
         }

         try {
            if (WebSynchronizeBackend.this.newFirstRun) {
               String osname = System.getProperty("os.name");
               String osversion = System.getProperty("os.version");
               String osarch = System.getProperty("os.arch");
               // Fork 1.0.8: ohne Build-Nummern von Jameica und Hibiscus; Application.getBuildnumber() ist seit
               // Jameica 2.14 veraltet und liefert immer 1, die Hibiscus-Build-Nummer ist dort null
               Logger.info(
                  "System-Info: OS["
                     + osname
                     + " (ver. "
                     + osversion
                     + ") "
                     + osarch
                     + "]  Platform["
                     + Application.getManifest().getName()
                     + " "
                     + Application.getManifest().getVersion()
                     + " vom "
                     + Application.getBuildDate()
                     + "]  Plugin["
                     + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getName()
                     + " "
                     + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getVersion()
                     + " vom "
                     + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getBuildDate()
                     + "]"
               );
               monitor.log(" ");
               monitor.log( // Fork 1.0.8: ohne Build-Nummern (siehe oben)
                  WebSynchronizeBackend.i18n
                     .tr(
                        "System-Info: OS["
                           + osname
                           + " (ver. "
                           + osversion
                           + ") "
                           + osarch
                           + "]  Platform["
                           + Application.getManifest().getName()
                           + " "
                           + Application.getManifest().getVersion()
                           + " vom "
                           + Application.getBuildDate()
                           + "]  Plugin["
                           + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getName()
                           + " "
                           + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getVersion()
                           + " vom "
                           + Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getBuildDate()
                           + "]"
                     )
               );

               try {
                  // Fork: Finance.Websync steckt jetzt in hibiscus.mashup.jar
                  Manifest financeWebsyncManifest = new JarFile(
                        Application.getPluginLoader().getPlugin(HibiscusMashup.class).getManifest().getPluginDir() + File.separator + "hibiscus.mashup.jar"
                     )
                     .getManifest();
                  String financeWebsyncVersion = financeWebsyncManifest.getMainAttributes().getValue("Implementation-Version");
                  String financeWebsyncBuild = financeWebsyncManifest.getMainAttributes().getValue("Implementation-Buildnumber");
                  String financeWebsyncBuildDate = financeWebsyncManifest.getMainAttributes().getValue("Built-Date");
                  AbstractPlugin mashupPlugin = (AbstractPlugin)Application.getPluginLoader().getPlugin(HibiscusMashup.class);
                  Logger.info(
                     "Installierte und aktive Plugin-Versionen: [Finance.Websync ver. "
                        + financeWebsyncVersion
                        + " | Build: "
                        + financeWebsyncBuild
                        + " vom "
                        + financeWebsyncBuildDate
                        + "] [Hibiscus.Mashup ver. "
                        + mashupPlugin.getManifest().getVersion()
                        + " | Build: "
                        + mashupPlugin.getManifest().getBuildnumber()
                        + " vom "
                        + mashupPlugin.getManifest().getBuildDate()
                        + "]"
                  );
                  monitor.log(
                     WebSynchronizeBackend.i18n
                        .tr(
                           "Installierte und aktive Plugin-Versionen: [Finance.Websync ver. "
                              + financeWebsyncVersion
                              + " | Build: "
                              + financeWebsyncBuild
                              + " vom "
                              + financeWebsyncBuildDate
                              + "] [Hibiscus.Mashup ver. "
                              + mashupPlugin.getManifest().getVersion()
                              + " | Build: "
                              + mashupPlugin.getManifest().getBuildnumber()
                              + " vom "
                              + mashupPlugin.getManifest().getBuildDate()
                              + "]"
                        )
                  );
               } catch (FileNotFoundException | NoSuchFileException error) {
                  Logger.error(">>> hibiscus.mashup.jar nicht gefunden. Keine Versions- u. Buildnummer von Finance.Websync <<<");
                  monitor.log(
                     WebSynchronizeBackend.i18n
                        .tr(">>> hibiscus.mashup.jar nicht gefunden. Keine Versions- u. Buildnummer von Finance.Websync <<<")
                  );
               }

               JameicaNewVersion.check(MashupSettings.getNewJameicaVer(), MashupSettings.getNewJameicaReleaseDate(), monitor);
               JavaVersion.check(MashupSettings.getJavaMinVer());
               Logger.debug("Liste der installierten Plugins:");

               for (Plugin plugin : Application.getPluginLoader().getInstalledPlugins()) {
                  Logger.debug(
                     plugin.getManifest().getDescription()
                        + " ("
                        + plugin.getManifest().getName()
                        + ") Build: "
                        + plugin.getManifest().getBuildnumber()
                        + " "
                        + plugin.getManifest().getBuildDate()
                  );
               }

               for (Plugin plugin : Application.getPluginLoader().getInstalledPlugins()) {
                  if (String.valueOf(plugin.getManifest().getName()).equals("hibiscus.sync.fidorcsv")
                     || String.valueOf(plugin.getManifest().getName()).equals("hibiscus.scripting.phantomjsdriver")) {
                     throw new ApplicationException(
                        "Das installierte Plugin '"
                           + plugin.getManifest().getName()
                           + "' ("
                           + plugin.getManifest().getDescription()
                           + ") ist mit Hibiscus.Mashup nicht kompatibel! und muss vorher deinstalliert werden." // Fork 1.0.24: ohne Verweis auf das eingestellte Forum
                     );
                  }
               }
            }

            WebSynchronizeBackend.this.newFirstRun = false;
         } catch (Exception error) {
            Logger.debug("TargetException] ExceptionUtils.getStackTrace: " + ExceptionUtils.getStackTrace(error));
            Logger.error("Versionschecks fehlerhaft: ", error);
            throw new Exception("Versionschecks fehlerhaft: " + error.getMessage());
         }

         try {
            this.checkInterrupted();
            Logger.info("processing non-HBCI (Hibiscus.Mashup) jobs");
            if (this.jobs.get(0).getClass().getSimpleName().equals("WebSynchronizeJobSepaUeberweisung")) {
               monitor.log(" ");
               monitor.log("Führe Auftrag für Konto '" + kontoLongName + "' aus ...");

               for (SynchronizeJob job : this.jobs) {
                  this.checkInterrupted();
                  WebSynchronizeJob j = (WebSynchronizeJob)job;
                  j.execute(monitor);
                  monitor.addPercentComplete(step);
               }

               monitor.log(WebSynchronizeBackend.i18n.tr("Auftrag für Konto '" + this.getKonto().getLongName() + "' wurde erfolgreich ausgeführt"));
            } else {
               monitor.log(" ");
               monitor.log("Synchronisiere Konto '" + kontoLongName + "' ...");

               for (SynchronizeJob job : this.jobs) {
                  this.checkInterrupted();
                  WebSynchronizeJob j = (WebSynchronizeJob)job;
                  j.execute(monitor);
                  monitor.addPercentComplete(step);
               }

               monitor.log("Das Konto '" + this.getKonto().getLongName() + "' wurde erfolgreich synchronisiert");
            }
         } catch (Exception joberror) {
            throw joberror;
         }
      }
   }
}
