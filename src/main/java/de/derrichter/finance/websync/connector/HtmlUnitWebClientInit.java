/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.connector;

import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import java.lang.ref.WeakReference;
import java.net.ProxySelector;
import java.net.URI;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.BrowserVersion;
import org.htmlunit.NicelyResynchronizingAjaxController;
import org.htmlunit.ProxyConfig;
import org.htmlunit.WebClient;
import org.htmlunit.BrowserVersion.BrowserVersionBuilder;

public class HtmlUnitWebClientInit {
   private static Logger[] PINNED_LOGGERS;
   // Fork 1.0.19: damit der Diagnose-Bericht die Seite beschreiben kann, an der ein Abruf ohne Browser scheitert
   private static volatile WeakReference<WebClient> letzterClient = new WeakReference<>(null);
   private static volatile long letzterStart;

   /** Der zuletzt erstellte WebClient oder {@code null}; er kann schon geschlossen sein. */
   public static WebClient letzterClient() {
      return letzterClient.get();
   }

   /** Wann {@link #letzterClient()} erstellt wurde (Millisekunden). */
   public static long letzterStart() {
      return letzterStart;
   }

   public static WebClient connConfig(
      boolean lowssl,
      boolean redirect,
      boolean js,
      boolean jserr,
      boolean ajax,
      boolean code404,
      boolean css,
      boolean doc,
      boolean appSysProxyUse,
      String appProxyHost,
      int appProxyPort,
      String appHttpsProxyHost,
      int appHttpsProxyPort,
      boolean appProxyAuthUse,
      String ProxyUser,
      String ProxyPass
   ) throws Exception {
      WebClient syncWebClient = null;

      try {
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] HTMLUnit-Webclient wird vorbereitet ...");
         String applicationName = "Chrome";
         String applicationVersion = "5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/61.0.3163.100 Safari/537.36";
         String userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/61.0.3163.100 Safari/537.36";
         BrowserVersion syncWebClientVer = new BrowserVersionBuilder(BrowserVersion.CHROME)
            .setApplicationName(applicationName)
            .setApplicationVersion(applicationVersion)
            .setUserAgent(userAgent)
            .build();
         syncWebClient = new WebClient(BrowserVersion.CHROME);
         // Fork 1.0.20: warnen, wenn ein altes Add-on das mitgelieferte HtmlUnit verdrängt (Issue #40)
         if (!AddonKonflikt.htmlUnitHinweis().isEmpty()) {
            de.willuhn.logging.Logger.warn("[WebSync:HtmlUnitWebClientInit] " + AddonKonflikt.htmlUnitHinweis());
            WebProgressMonitor.log("Warnung: " + AddonKonflikt.htmlUnitHinweis());
         }
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] BrowserVersion: " + syncWebClient.getBrowserVersion());
         de.willuhn.logging.Logger.info(
            "[WebSync:HtmlUnitWebClientInit] BrowserVersion Code/Minor: "
               + syncWebClient.getBrowserVersion().getApplicationCodeName()
               + " "
               + syncWebClient.getBrowserVersion().getApplicationMinorVersion()
         );
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] BrowserVersion AppName: " + syncWebClient.getBrowserVersion().getApplicationName());
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] BrowserVersion AppVersion: " + syncWebClient.getBrowserVersion().getApplicationVersion());
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] BrowserVersion UserAgent: " + syncWebClient.getBrowserVersion().getUserAgent());
         de.willuhn.logging.Logger.info(
            "[WebSync:HtmlUnitWebClientInit] BrowserVersion VersionNumeric: " + syncWebClient.getBrowserVersion().getBrowserVersionNumeric()
         );
         syncWebClient.getOptions().setUseInsecureSSL(lowssl);
         syncWebClient.getOptions().setRedirectEnabled(redirect);
         syncWebClient.getOptions().setJavaScriptEnabled(js);
         syncWebClient.getOptions().setThrowExceptionOnScriptError(jserr);
         if (ajax) {
            syncWebClient.setAjaxController(new NicelyResynchronizingAjaxController());
         }

         syncWebClient.getOptions().setThrowExceptionOnFailingStatusCode(code404);
         syncWebClient.getOptions().setCssEnabled(css);
         syncWebClient.getOptions().setPrintContentOnFailingStatusCode(doc);
         Logger.getLogger("com.gargoylesoftware").setLevel(Level.OFF);
         System.setProperty("org.apache.commons.logging.simplelog.defaultlog", "fatal");
         PINNED_LOGGERS = new Logger[]{Logger.getLogger("com.gargoylesoftware"), Logger.getLogger("org.apache.http")};

         for (Logger l : PINNED_LOGGERS) {
            l.setLevel(Level.OFF);
         }

         de.willuhn.logging.Logger.debug(
            "[WebSync:HtmlUnitWebClientInit] Loggin-Einstellung von 'com.gargoylesoftware' ist " + Logger.getLogger("com.gargoylesoftware").getLevel()
         );
         de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] es wird auf eine Proxy-Konfiguration geprüft ...");
         ProxyConfig proxyConfigSet = new ProxyConfig(); // Fork 1.0.10: war null -> NullPointerException, sobald ein Proxy eingestellt ist
         if (appSysProxyUse
            || appProxyHost != null && appProxyPort != -1 && !appSysProxyUse
            || appHttpsProxyHost != null && appHttpsProxyPort != -1 && !appSysProxyUse) {
            de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] HTMLUnit Proxy-Einstellungen setzen ...");
            WebProgressMonitor.log("HTMLUnit Proxy-Einstellungen setzen ...");
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] Die Applikation nutzt den System-Proxy: " + appSysProxyUse);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTP-Proxy Host von der Applikation ist: " + appProxyHost);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTP-Proxy Port von der Applikation ist: " + appProxyPort);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTPS-Proxy Host von der Applikation ist: " + appHttpsProxyHost);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTPS-Proxy Port von der Applikation ist: " + appHttpsProxyPort);
            if (appSysProxyUse) {
               System.setProperty("java.net.useSystemProxies", "true");
               String sysProxyInfoHTTP = ProxySelector.getDefault().select(new URI("http://www.java.de")).get(0).toString();
               String sysProxyInfoHTTPS = ProxySelector.getDefault().select(new URI("https://www.mydrive.ch")).get(0).toString();
               int sysProxyFehler = 0;
               de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTP Proxy-Einstellung des Systems ist für Java: " + sysProxyInfoHTTP);
               de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTPS Proxy-Einstellung des Systems ist für Java: " + sysProxyInfoHTTPS);
               if ("DIRECT".equals(sysProxyInfoHTTP) && "DIRECT".equals(sysProxyInfoHTTPS)) {
                  WebProgressMonitor.log(
                     "Info-Warnung: Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy im System eingetragen!"
                  );
                  de.willuhn.logging.Logger.info(
                     "[WebSync:HtmlUnitWebClientInit] Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy im System eingetragen!"
                  );
                  proxyConfigSet = new ProxyConfig();
               } else {
                  String sysProxyHost = null;
                  int sysProxyPort = 0;
                  if (!"DIRECT".equals(sysProxyInfoHTTP)) {
                     String[] SysProxyValuesString = sysProxyInfoHTTP.split(" @ ");
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysProxyValuesString: " + java.util.Arrays.toString(SysProxyValuesString)); // Fork 1.0.10: Array statt seiner Adresse ins Log
                     String SysProxyProtokol = SysProxyValuesString[0];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysProxyProtokol: " + SysProxyProtokol);
                     String SysProxySetting = SysProxyValuesString[1];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysProxySetting: " + SysProxySetting);
                     String[] SysProxyString = SysProxySetting.split(":");
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysProxyString: " + java.util.Arrays.toString(SysProxyString)); // Fork 1.0.10: Array statt seiner Adresse ins Log
                     sysProxyHost = SysProxyString[0];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTP-Proxy Host des Systems ist für Java: " + sysProxyHost);
                     sysProxyPort = Integer.parseInt(SysProxyString[1]);
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTP-Proxy Port des Systems ist für Java: " + sysProxyPort);
                  } else {
                     WebProgressMonitor.log(
                        "Warnung: Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy für HTTP im System eingetragen!"
                     );
                     de.willuhn.logging.Logger.warn(
                        "[WebSync:HtmlUnitWebClientInit] Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy für HTTP im System eingetragen!"
                     );
                     sysProxyFehler++;
                  }

                  String sysHttpsProxyHost = null;
                  int sysHttpsProxyPort = 0;
                  if (!"DIRECT".equals(sysProxyInfoHTTPS)) {
                     String[] SysHttpsProxyValuesString = sysProxyInfoHTTPS.split(" @ ");
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysHttpsProxyValuesString: " + java.util.Arrays.toString(SysHttpsProxyValuesString)); // Fork 1.0.10: Array statt seiner Adresse ins Log
                     String SysHttpsProxyProtokol = SysHttpsProxyValuesString[0];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysHttpsProxyProtokol: " + SysHttpsProxyProtokol);
                     String SysHttpsProxySetting = SysHttpsProxyValuesString[1];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysHttpsProxySetting: " + SysHttpsProxySetting);
                     String[] SysHttpsProxyString = SysHttpsProxySetting.split(":");
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] SysHttpsProxyString: " + java.util.Arrays.toString(SysHttpsProxyString)); // Fork 1.0.10: Array statt seiner Adresse ins Log
                     sysHttpsProxyHost = SysHttpsProxyString[0];
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTPS-Proxy Host des Systems ist für Java: " + sysHttpsProxyHost);
                     sysHttpsProxyPort = Integer.parseInt(SysHttpsProxyString[1]);
                     de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] HTTPS-Proxy Port des Systems ist für Java: " + sysHttpsProxyPort);
                  } else {
                     WebProgressMonitor.log(
                        "Warnung: Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy für HTTPS im System eingetragen!"
                     );
                     de.willuhn.logging.Logger.warn(
                        "[WebSync:HtmlUnitWebClientInit] Systemproxy-Einstellungen verwenden ist in der Applikation eingestellt, es ist aber kein Proxy für HTTPS im System eingetragen!"
                     );
                     sysProxyFehler++;
                  }

                  if (sysHttpsProxyHost != null) {
                     proxyConfigSet.setProxyHost(sysHttpsProxyHost);
                     proxyConfigSet.setProxyPort(sysHttpsProxyPort);
                     proxyConfigSet.setSocksProxy(false);
                     WebProgressMonitor.log("OK: Es wird der HTTPS-Proxy vom System benutzt");
                     de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] Es wird der HTTPS-Proxy vom System benutzt");
                  } else {
                     if (sysProxyHost == null || sysProxyPort == -1) {
                        if (++sysProxyFehler == 3) {
                           WebProgressMonitor.log("Warnungs-INFO: Es sieht so aus als würden Sie eigentlich keinen Proxy verwenden ...");
                           WebProgressMonitor.log("Warnungs-INFO: ... entfernen Sie daher womöglich einfach den Hacken der Proxykonfiguration ...");
                           WebProgressMonitor.log(
                              "Warnungs-INFO: ... 'System-Einstellungen verwenden' in den Programm-Einstellungen, um diesen Fehler zu beheben"
                           );
                        }

                        throw new Exception("Systemproxy-Einstellungen verwenden ist gewählt: aber bei diesen fehlt offensichtlich ein Eintrag!");
                     }

                     proxyConfigSet.setProxyHost(sysProxyHost);
                     proxyConfigSet.setProxyPort(sysProxyPort);
                     proxyConfigSet.setSocksProxy(false);
                     WebProgressMonitor.log("Warnung: Es wird der HTTP-Proxy vom System benutzt. Sollte dieser kein HTTPS unterstüzen gibt es Fehler!");
                     de.willuhn.logging.Logger.warn(
                        "[WebSync:HtmlUnitWebClientInit] Es wird der HTTP-Proxy vom System benutzt. Sollte dieser kein HTTPS unterstüzen gibt es Fehler!"
                     );
                  }
               }
            } else if (appHttpsProxyHost != null && appHttpsProxyPort != -1 && !appSysProxyUse) {
               proxyConfigSet.setProxyHost(appHttpsProxyHost);
               proxyConfigSet.setProxyPort(appHttpsProxyPort);
               proxyConfigSet.setSocksProxy(false);
               WebProgressMonitor.log("OK: Es wird der HTTPS-Proxy von der Applikation benutzt");
               de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] Es wird der HTTPS-Proxy von der Applikation benutzt");
            } else if (appProxyHost != null && appProxyPort != -1 && !appSysProxyUse) {
               proxyConfigSet.setProxyHost(appProxyHost);
               proxyConfigSet.setProxyPort(appProxyPort);
               proxyConfigSet.setSocksProxy(false);
               WebProgressMonitor.log(
                  "Warnung: Es wird der HTTP-Proxy von der Applikation benutzt. Sollte dieser kein HTTPS unterstüzen gibt es Fehler!"
               );
               de.willuhn.logging.Logger.warn(
                  "[WebSync:HtmlUnitWebClientInit] Es wird der HTTP-Proxy von der Applikation benutzt. Sollte dieser kein HTTPS unterstüzen gibt es Fehler!"
               );
            }

            syncWebClient.getOptions().setProxyConfig(proxyConfigSet);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] ProxyConfigSet-Configstring ergibt: " + proxyConfigSet);
            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] WebClient-Proxy-Configstring ergibt: " + syncWebClient.getOptions().getProxyConfig());
         } else {
            if (appProxyHost != null && appProxyPort == -1 && !appSysProxyUse) {
               throw new Exception("Es ist ein HTTP-Proxy eingetragen aber die Port-Einstellung fehlt!");
            }

            if (appProxyHost == null && appProxyPort != -1 && !appSysProxyUse) {
               throw new Exception("Es ist ein HTTP-Proxy-Port eingetragen aber die Host-Einstellung fehlt!");
            }

            if (appHttpsProxyHost != null && appHttpsProxyPort == -1 && !appSysProxyUse) {
               throw new Exception("Es ist ein HTTPS-Proxy eingetragen aber die Port-Einstellung fehlt!");
            }

            if (appHttpsProxyHost == null && appHttpsProxyPort != -1 && !appSysProxyUse) {
               throw new Exception("Es ist ein HTTPS-Proxy-Port eingetragen aber die Host-Einstellung fehlt!");
            }

            de.willuhn.logging.Logger.debug("[WebSync:HtmlUnitWebClientInit] ... es ist auf keine aktive Weise ein Proxy eingestellt");
         }

         // Fork 1.0.19: für den Diagnose-Bericht merken
         letzterClient = new WeakReference<>(syncWebClient);
         letzterStart = System.currentTimeMillis();
         de.willuhn.logging.Logger.info("[WebSync:HtmlUnitWebClientInit] HTMLUnit-Webclient wurde erfolgreich vorbereitet");
         return syncWebClient;
      } catch (Exception error) {
         de.willuhn.logging.Logger.error(
            "[WebSync:HtmlUnitWebClientInit] Erstellen des mashupWebClient fehlgeschlagen! Stacktrace:\n" + ExceptionUtils.getStackTrace(error)
         );
         throw new Exception("Erstellen des mashupWebClient fehlgeschlagen! (siehe Meldungen im Log)");
      }
   }
}
