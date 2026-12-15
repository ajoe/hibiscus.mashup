/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.ZipFileUtils;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;

public class HTMLUnitUtils {
   protected static String[] xpathSearchString = new String[0];
   protected static String[] xpathSearchStringExclusion = new String[0];
   private static String tempWebSitePath = System.getProperty("java.io.tmpdir")
      + "syncWebClient_ScreenCaptureTmp"
      + File.separator
      + "template_"
      + new Date().getTime()
      + "-transfer.htm";

   public static String checkHTMLUnitWebClientResponse(
      String currentPageResponse,
      Page currentPage,
      String logIdent,
      String longName,
      String logo,
      String[] xpathSearchArray,
      String[] xpathSearchArrayExclusion
   ) throws Exception {
      logIdent = logIdent + "[HTMLUnitUtils] ";
      String getLogMethod = "[checkHTMLUnitWebClientResponse] ";
      boolean isSelfException = false;

      try {
         Logger.trace(logIdent + "Funktion checkHTMLUnitWebClientResponse wurde aufgerufen...");
         xpathSearchString = xpathSearchArray;
         xpathSearchStringExclusion = xpathSearchArrayExclusion;
         String errorText = null;
         String xpathSearchRun = null;
         String xpathSearchResult = null;

         try {
            if (currentPage.isHtmlPage()) {
               for (String searchString : xpathSearchString) {
                  HtmlElement xpathSearch = (HtmlElement)((HtmlPage)currentPage).getFirstByXPath(searchString);
                  if (xpathSearch == null) {
                     Logger.trace(logIdent + getLogMethod + "xPathExpression \"" + searchString + "\" ergab kein Ergebnis");
                     xpathSearchRun = null;
                  } else {
                     Logger.debug(logIdent + getLogMethod + "Gefundene xPathExpression: " + searchString);
                     xpathSearchRun = searchString;
                     xpathSearchResult = xpathSearch.asNormalizedText();
                     boolean isReal = true;
                     if (StringCharUtils.isNullOrEmptyOrNothing(xpathSearchResult)) {
                        Logger.debug(
                           logIdent + getLogMethod + "diese xPathExpression ist aber beim Auslesen mit HtmlUnit-TextConent leer und liefert keinen Text ..."
                        );
                     } else {
                        for (String searchExclusionString : xpathSearchStringExclusion) {
                           if (xpathSearchResult.contains(searchExclusionString)) {
                              Logger.debug(
                                 logIdent + getLogMethod + "diese xPathExpression enthält aber folgende Ausnahme: " + searchExclusionString
                              );
                              isReal = false;
                           }
                        }
                     }

                     if (!isReal) {
                        xpathSearchRun = null;
                     }
                  }
               }
            }
         } catch (Exception notFounderr) {
            isSelfException = true;
            throw new Exception("xPath-Suche fehlerhaft: " + ExceptionUtils.getStackTrace(notFounderr));
         }

         if (xpathSearchRun != null) {
            errorText = xpathSearchResult;
            Logger.trace(logIdent + getLogMethod + "ErrorText (unformatiert): " + errorText);

            String formErrorText;

            try {
               formErrorText = StringCharUtils.formMessageText(logIdent, errorText);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error);
            }

            WebDialogs.error("Fehlermeldung von " + longName + ":\n\n\n" + formErrorText, logo);
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + formErrorText);
         } else {
            return null;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkHTMLUnitWebClientResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static HtmlPage closeCookieLaw(
      WebClient syncWebClient,
      HtmlPage currentPage,
      String logIdent,
      String longName,
      String logo,
      String cookieDetectPath,
      String cookieAcceptPath
   ) throws Exception {
      logIdent = logIdent + "[HTMLUnitUtils] ";
      String getLogMethod = "[closeCookieLaw] ";
      boolean isSelfException = false;
      boolean isClosed = false;
      int round = 1;
      Logger.debug(logIdent + getLogMethod + "Prüfen auf Cookie-Banner das geschlossen werden muss ...");

      while (!isClosed) {
         try {
            DomElement detectBanner = (DomElement)currentPage.getFirstByXPath(cookieDetectPath);
            Logger.debug(logIdent + getLogMethod + "detectBanner: " + detectBanner);
            if (detectBanner != null) {
               Logger.debug(logIdent + getLogMethod + "Cookie-Banner erkannt das nun geschlossen werden muss ...");
               DomElement closeCookieButton = (DomElement)currentPage.getFirstByXPath(cookieAcceptPath);
               Logger.debug(logIdent + getLogMethod + "closeCookieButton: " + closeCookieButton);

               try {
                  currentPage = (HtmlPage)closeCookieButton.click();
                  syncWebClient.waitForBackgroundJavaScript(5000L);
                  Thread.sleep(1000L);
                  Logger.debug(logIdent + getLogMethod + "DataPage (callTan): " + currentPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               if (currentPage == null) {
                  isSelfException = true;
                  throw new Exception("Die Seite konnte nach dem Schließen des Cookie-Banner nicht aufgerufen werden!");
               }
            } else {
               isClosed = true;
            }

            if (round >= 10) {
               isSelfException = true;
               throw new Exception("Cookie-Banner konnte auch nach mehreren Versuchen nicht geschlossen werden!");
            }
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage());
            }

            Logger.error(logIdent + getLogMethod + "Fehler beim Schließen des Cookie-Banner: " + ExceptionUtils.getStackTrace(error));
         }
      }

      return currentPage;
   }

   public static String saveCurrentPageAndBuildROScreenshot(WebClient webClientSession) throws Exception {
      String getLogMethod = "[screenCaputre] ";
      Boolean activeJS = webClientSession.getOptions().isJavaScriptEnabled();

      try {
         if (!activeJS) {
            webClientSession.getOptions().setJavaScriptEnabled(true);
         }

         HtmlPage currentPage = ((HtmlPage)webClientSession.getCurrentWindow().getEnclosedPage()).cloneNode(true);
         tempWebSitePath = System.getProperty("java.io.tmpdir")
            + "syncWebClient_ScreenCaptureTmp"
            + File.separator
            + currentPage.getUrl().getHost()
            + "_"
            + new Date().getTime()
            + "-transfer.htm";

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[@href][not(self::link)]")) {
            element.setAttribute("href", "javascript:");
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[@onClick]")) {
            element.setAttribute("onClick", "javascript:");
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[@target]")) {
            element.setAttribute("target", "");
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//form")) {
            element.setAttribute("action", "");
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[contains(text(),'€')]")) {
            element.setTextContent(element.getTextContent().replaceAll("€", "&euro;"));
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[contains(text(),'₣')]")) {
            element.setTextContent(element.getTextContent().replaceAll("₣", "&pound;"));
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[contains(text(),'₤')]")) {
            element.setTextContent(element.getTextContent().replaceAll("₤", "&curren;"));
         }

         for (DomElement element : currentPage.<DomElement>getByXPath("//*[contains(text(),'$')]")) {
            element.setTextContent(element.getTextContent().replaceAll("$", "&#x24;"));
         }

         if (!new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").exists()) {
            new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").mkdir();
         }

         File tempWebSiteFile = new File(tempWebSitePath);
         currentPage.save(tempWebSiteFile);
         Logger.debug(getLogMethod + "PageEncoding: " + currentPage.getCharset().displayName());
         Logger.debug(getLogMethod + "System-Encoding: " + System.getProperty("file.encoding"));
         if (!System.getProperty("file.encoding").equals(currentPage.getCharset().displayName())) {
            FileSysUtils.fileEncodingConverter(
               new String[]{
                  tempWebSiteFile.getAbsolutePath(),
                  System.getProperty("file.encoding"),
                  tempWebSiteFile.getAbsolutePath() + "l",
                  currentPage.getCharset().displayName()
               }
            );
            FileUtils.forceDelete(tempWebSiteFile);
            tempWebSiteFile = new File(tempWebSiteFile.getAbsolutePath() + "l");
         }

         if (!activeJS) {
            webClientSession.getOptions().setJavaScriptEnabled(false);
         }

         Logger.debug(getLogMethod + "creating screencaputre from current page to temp done");
         return tempWebSiteFile.getAbsolutePath();
      } catch (Exception error) {
         try {
            if (!new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").exists()) {
               new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").mkdir();
            }

            File ausgabedatei = new File(tempWebSitePath);
            FileWriter fw = new FileWriter(ausgabedatei);
            BufferedWriter bw = new BufferedWriter(fw);
            bw.write(
               "<html><h1>Beim Erstellen der aktuellen Ansicht ist ein Fehler aufgetreten. Sehen Sie im Log nach und informieren bitte den Entwickler im Forum. Danke</h1></html>"
            );
            bw.close();
         } catch (Exception ioe) {
            Logger.error(getLogMethod + "Erstellung einer Error-Ersatzseite ist fehlgeschlagen: " + ExceptionUtils.getStackTrace(ioe));
         }

         Logger.error(getLogMethod + "Exception beim Erstellen eines ScreenCaputure: " + ExceptionUtils.getStackTrace(error));
         return tempWebSitePath;
      }
   }

   public static void saveCurrentPageAsScreenshot(
      WebClient webClientSession,
      File savePath,
      String logoPath,
      String bankName
   ) throws Exception {
      String getLogMethod = "[screenCaputre] ";
      Boolean activeJS = webClientSession.getOptions().isJavaScriptEnabled();
      File folderPath = new File(savePath.getParent());

      try {
         if (!activeJS) {
            webClientSession.getOptions().setJavaScriptEnabled(true);
         }

         HtmlPage currentPage = ((HtmlPage)webClientSession.getCurrentWindow().getEnclosedPage()).cloneNode(true);
         if (!folderPath.exists()) {
            folderPath.mkdir();
         }

         currentPage.save(savePath);
         Logger.debug(getLogMethod + "PageEncoding: " + currentPage.getCharset().displayName());
         Logger.debug(getLogMethod + "System-Encoding: " + System.getProperty("file.encoding"));
         if (!System.getProperty("file.encoding").equals(currentPage.getCharset().displayName())) {
            File convertedFile = new File(savePath.getAbsolutePath() + ".converted");
            FileSysUtils.fileEncodingConverter(
               new String[]{
                  savePath.getAbsolutePath(), System.getProperty("file.encoding"), convertedFile.getAbsolutePath(), currentPage.getCharset().displayName()
               }
            );
            FileUtils.forceDelete(savePath);
            FileUtils.moveFile(convertedFile, savePath);
         }

         if (!activeJS) {
            webClientSession.getOptions().setJavaScriptEnabled(false);
         }

         Logger.debug(getLogMethod + "creating screencapture from current page to temp done");
      } catch (Exception error) {
         try {
            if (!new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").exists()) {
               new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").mkdir();
            }

            File ausgabedatei = new File(tempWebSitePath);
            FileWriter fw = new FileWriter(ausgabedatei);
            BufferedWriter bw = new BufferedWriter(fw);
            bw.write(
               "<html><h1>Beim Erstellen der aktuellen Ansicht ist ein Fehler aufgetreten. Sehen Sie im Log nach und informieren bitte den Entwickler im Forum. Danke</h1></html>"
            );
            bw.close();
         } catch (Exception ioe) {
            Logger.error(getLogMethod + "Erstellung einer Error-Ersatzseite ist fehlgeschlagen: " + ExceptionUtils.getStackTrace(ioe));
         }

         Logger.error(getLogMethod + "Exception beim Erstellen eines ScreenCaputure: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static void saveCurrentPageAsScreenshotArchiv(
      WebClient webClientSession,
      File savePath,
      String logoPath,
      String bankName
   ) throws Exception {
      String getLogMethod = "[screenCaputreArchiv] ";
      File folderPath = new File(savePath.getParent());
      File archivPath = new File(folderPath.getParent() + File.separator + savePath.getName().substring(0, savePath.getName().lastIndexOf(".")) + ".zip");
      String fileName = archivPath.getName();

      try {
         saveCurrentPageAsScreenshot(webClientSession, savePath, logoPath, bankName);
         ZipFileUtils.compressDirectory(folderPath, true, archivPath);
         FileSysUtils.forceDeleteTarget(folderPath);
         Logger.debug(
            "[HTMLUnitUtils] INFO: Vom folgenden Fehler wurde ein Screenshot-Archiv auf dem Desktop abgelegt! Datei: "
               + archivPath
               + " (Pfad: "
               + FileSysUtils.getUsersDesktop()
               + ")"
         );
         WebProgressMonitor.log(
            "INFO: Vom folgenden Fehler wurde ein Screenshot-Archiv auf dem Desktop abgelegt! Datei: "
               + archivPath
               + " (Pfad: "
               + FileSysUtils.getUsersDesktop()
               + ")"
         );
         WebDialogs.notifyError(
            "Vom folgenden Fehler des "
               + bankName
               + "-Sync wurde ein Screenshot-Archiv auf dem Desktop abgelegt!\n\nDatei:\n"
               + fileName
               + "\n(Pfad: "
               + FileSysUtils.getUsersDesktop()
               + ")\n\n\n(Dieses Verhalten kann in den Synchronisierungsoptionen des Kontos deaktiviert werden)",
            logoPath
         );
      } catch (Exception error) {
         try {
            if (!new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").exists()) {
               new File(System.getProperty("java.io.tmpdir") + "syncWebClient_ScreenCaptureTmp").mkdir();
            }

            File ausgabedatei = new File(tempWebSitePath);
            FileWriter fw = new FileWriter(ausgabedatei);
            BufferedWriter bw = new BufferedWriter(fw);
            bw.write(
               "<html><h1>Beim Erstellen der aktuellen Ansicht ist ein Fehler aufgetreten. Sehen Sie im Log nach und informieren bitte den Entwickler im Forum. Danke</h1></html>"
            );
            bw.close();
         } catch (Exception ioe) {
            Logger.error(getLogMethod + "Erstellung einer Error-Ersatzseite ist fehlgeschlagen: " + ExceptionUtils.getStackTrace(ioe));
         }

         Logger.error(getLogMethod + "Exception beim Erstellen eines ScreenCaputure: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
