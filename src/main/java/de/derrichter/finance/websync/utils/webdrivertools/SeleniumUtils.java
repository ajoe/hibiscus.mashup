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

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.ExcelTextUtils; // Fork 1.0.9: Excel-Lesen in ExcelTextUtils zentralisiert
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.Charset;
import java.text.DecimalFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Capabilities;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.InvalidElementStateException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class SeleniumUtils {
   protected static String[] xpathSearchString = new String[0];
   protected static String[] xpathSearchStringExclusion = new String[0];

   public static String getBrowserAndVersion(RemoteWebDriver browserDriver) throws Exception {
      String browser_version = null;
      Capabilities cap = browserDriver.getCapabilities();
      String browsername = cap.getBrowserName();
      if ("internet explorer".equalsIgnoreCase(browsername)) {
         String uAgent = (String)browserDriver.executeScript("return navigator.userAgent;", new Object[0]);
         Logger.info("[SeleniumUtils] RAW uAgent: " + uAgent);
         if (uAgent.contains("MSIE") && uAgent.contains("Windows")) {
            browser_version = uAgent.substring(uAgent.indexOf("MSIE") + 5, uAgent.indexOf("Windows") - 2);
         } else if (uAgent.contains("Trident/7.0")) {
            browser_version = "11.0";
         } else {
            browser_version = "0.0";
         }
      } else {
         browser_version = cap.getBrowserVersion();
      }

      String browserversion = browser_version.substring(0, browser_version.indexOf("."));
      Logger.info("[SeleniumUtils] return formated Name+Version: " + browsername + " ver. " + browserversion);
      return browsername + " ver. " + browserversion;
   }

   public static String getBrowserVersion(RemoteWebDriver browserDriver) throws Exception {
      String browser_version = null;
      Capabilities cap = browserDriver.getCapabilities();
      String browsername = cap.getBrowserName();
      Logger.info("[SeleniumUtils] Browsername: " + browsername);
      if ("internet explorer".equalsIgnoreCase(browsername)) {
         String uAgent = (String)browserDriver.executeScript("return navigator.userAgent;", new Object[0]);
         Logger.info("[SeleniumUtils] RAW uAgent: " + uAgent);
         if (uAgent.contains("MSIE") && uAgent.contains("Windows")) {
            browser_version = uAgent.substring(uAgent.indexOf("MSIE") + 5, uAgent.indexOf("Windows") - 2);
         } else if (uAgent.contains("Trident/7.0")) {
            browser_version = "11.0";
         } else {
            browser_version = "0.0";
         }
      } else {
         browser_version = cap.getBrowserVersion();
      }

      Logger.info("[SeleniumUtils] Browser-Version: " + browser_version);
      return browser_version;
   }

   public static boolean waitForJSandJQueryToLoad(WebDriver seleniumWebDriver) {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      ExpectedCondition<Boolean> jQueryLoad = new ExpectedCondition<>() {
         @Override
         public Boolean apply(WebDriver driver) {
            try {
               return (Long)SeleniumUtils.getDriver(driver).executeScript("return jQuery.active", new Object[0]) == 0L;
            } catch (Exception e) {
               return true;
            }
         }
      };
      ExpectedCondition<Boolean> jsLoad = new ExpectedCondition<>() {
         @Override
         public Boolean apply(WebDriver driver) {
            return SeleniumUtils.getDriver(driver).executeScript("return document.readyState", new Object[0]).toString().equals("complete");
         }
      };
      return wait.until(jQueryLoad) && wait.until(jsLoad);
   }

   public static void takeSeleniumSnapshot(
      WebDriver seleniumWebDriver, String fileName
   ) throws Exception {
      String sourceCodeFilePath = SysUtils.SUPPORT_TEMP_PATH + fileName + ".html";
      String screenshotFilePath = System.getProperty("java.io.tmpdir") + File.separator + fileName + ".png";
      takeRuntimeCodeToFile(seleniumWebDriver, sourceCodeFilePath);
      takeErrorScreenshotInTemp(seleniumWebDriver, fileName);
      FileUtils.copyFileToDirectory(new File(screenshotFilePath), new File(SysUtils.SUPPORT_TEMP_PATH));
      // Fork 1.0.14: Die System-Property "chromedriver.logfile.path" wurde im
      // gesamten Projekt nie gesetzt; new File(null) warf daher einen
      // NullPointerException (Meldung "null") und der Chromedriver-Log fehlte im
      // Support-Paket. Nun die Datei, die BrowserFactory tatsächlich anlegt
      // (WorkDir/chromedriver.log); wird kopiert nur, wenn sie existiert.
      File chromedriverLogFile = new File(Application.getConfig().getWorkDir(), "chromedriver.log");
      if (chromedriverLogFile.exists()) {
         FileUtils.copyFileToDirectory(chromedriverLogFile, new File(SysUtils.SUPPORT_TEMP_PATH));
      }
      FileSysUtils.forceDeleteTarget(new File(screenshotFilePath));
   }

   public static void takeRuntimeCodeToFile(
      WebDriver seleniumWebDriver, String sourceCodeFilePath
   ) throws Exception {
      FileUtils.writeStringToFile(new File(sourceCodeFilePath), seleniumWebDriver.findElement(By.xpath("//html")).getAttribute("outerHTML"), "UTF-8");

      try {
         List<WebElement> iframes = seleniumWebDriver.findElements(By.xpath("//iframe"));

         for (int i = 0; i < iframes.size(); i++) {
            if (!iframes.get(i).getAttribute("style").contains("display: none") && !iframes.get(i).getAttribute("style").contains("display:none")) {
               seleniumWebDriver.switchTo().frame(i);
               FileUtils.writeStringToFile(
                  new File(sourceCodeFilePath.replace(".html", "_iframe" + i + ".html")),
                  seleniumWebDriver.findElement(By.xpath("//html")).getAttribute("outerHTML"),
                  "UTF-8"
               );
               seleniumWebDriver.switchTo().defaultContent();
            }
         }
      } catch (Exception error) {
         Logger.error("[SeleniumUtils] iFrames auslesen fehlerhaft: ! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
      }

      try {
         String currentWindow = seleniumWebDriver.getWindowHandle();
         int currentWindowCount = 0;
         if (seleniumWebDriver.getWindowHandles().size() < 1) {
            for (String window : seleniumWebDriver.getWindowHandles()) {
               if (!window.equals(currentWindow)) {
                  currentWindowCount++;
                  seleniumWebDriver.switchTo().window(window);
                  Logger.debug("[SeleniumUtils] Modal dialog or other Tab found...");
                  FileUtils.writeStringToFile(
                     new File(sourceCodeFilePath.replace(".html", "_TabOrModalDialog" + currentWindowCount + ".html")),
                     seleniumWebDriver.findElement(By.xpath("//html")).getAttribute("outerHTML"),
                     "UTF-8"
                  );
               }
            }
         }

         seleniumWebDriver.switchTo().window(currentWindow);
      } catch (Exception error) {
         Logger.error("[SeleniumUtils] ModalDialoge/Tabs auslesen fehlerhaft: ! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String takeErrorScreenshotInTemp(
      WebDriver seleniumWebDriver, String fileName
   ) throws Exception {
      File screenShotFile = VerdeckteEingaben.bildschirmfoto(seleniumWebDriver, OutputType.FILE); // Fork 1.0.17: Eingabefelder (Anmeldename) im Foto verdeckt (Issue #28)
      String tempScreenshotPath = System.getProperty("java.io.tmpdir") + File.separator + fileName + ".png";
      FileUtils.moveFile(screenShotFile, new File(tempScreenshotPath));
      Logger.debug(
         "[SeleniumUtils] INFO: Vom folgenden Fehler wurde ein Screenshot im Temp-Verzeichnis abgelegt! Datei: "
            + fileName
            + " (Pfad: "
            + tempScreenshotPath
            + ")"
      );
      return tempScreenshotPath;
   }

   public static void takeErrorScreenshotOnDesktop(
      WebDriver seleniumWebDriver,
      String logoPath,
      String bankName,
      String fileName
   ) throws Exception {
      File screenShotFile = VerdeckteEingaben.bildschirmfoto(seleniumWebDriver, OutputType.FILE); // Fork 1.0.17: Eingabefelder (Anmeldename) im Foto verdeckt (Issue #28)
      String tempScreenshotPath = FileSysUtils.getUsersDesktop() + fileName + ".png";
      FileUtils.moveFile(screenShotFile, new File(tempScreenshotPath));
      Logger.debug(
         "[SeleniumUtils] INFO: Vom folgenden Fehler wurde ein Screenshot auf dem Desktop abgelegt! Datei: "
            + fileName
            + " (Pfad: "
            + FileSysUtils.getUsersDesktop()
            + ")"
      );
      WebProgressMonitor.log(
         "INFO: Vom folgenden Fehler wurde ein Screenshot auf dem Desktop abgelegt! Datei: " + fileName + " (Pfad: " + FileSysUtils.getUsersDesktop() + ")"
      );
      WebDialogs.notifyError(
         "Vom folgenden Fehler des "
            + bankName
            + "-Sync wurde ein Screenshot auf dem Desktop abgelegt!\n\nDatei:\n"
            + fileName
            + ".png\n(Pfad: "
            + FileSysUtils.getUsersDesktop()
            + ")\n\n\n(Dieses Verhalten kann in den Synchronisierungsoptionen des Kontos deaktiviert werden)",
         logoPath
      );
   }

   protected static JavascriptExecutor getDriver(WebDriver driver) {
      return (JavascriptExecutor)driver;
   }

   public static void quitBrowserDriver(WebDriver seleniumWebDriver) throws Exception {
      String webdriver = "webdriver";
      if (seleniumWebDriver instanceof EdgeDriver) {
         Logger.debug("[SeleniumUtils] WebDriver-Instanz ist EdgeDriver und wird nun beendet ...");
         webdriver = "msedgedriver";
      } else if (seleniumWebDriver instanceof ChromeDriver) {
         Logger.debug("[SeleniumUtils] WebDriver-Instanz ist ChromeDriver und wird nun beendet ...");
         webdriver = "chromedriver";
      }

      try {
         seleniumWebDriver.close();
      } catch (NullPointerException nullerror) {
         Logger.debug("[SeleniumUtils] Keine WebDriver-Instanz zum schließen vorhanden! (NullPointerException)");
      } catch (Exception error) {
         Logger.debug("[SeleniumUtils] WebDriver schließen ausgeführt mit Fehlern, wohl bereits sauber beendet. => " + error.getMessage());
      }

      try {
         seleniumWebDriver.quit();
      } catch (NullPointerException nullerror) {
         Logger.debug("[SeleniumUtils] Keine WebDriver-Instanz zum beenden vorhanden. (NullPointerException)");
      } catch (Exception error) {
         Logger.debug("[SeleniumUtils] WebDriver beenden nicht durchgeführt, wohl bereits sauber beendet. => " + error.getMessage());
      } finally {
         Logger.debug("[SeleniumUtils] Noch laufende WebDriver killen...");
         String osname = System.getProperty("os.name");
         String osarch = System.getProperty("os.arch");
         Logger.debug("[SeleniumUtils] OS-Info: " + osname + " " + osarch);

         try {
            ProcessBuilder builder = new ProcessBuilder();
            builder.redirectInput();
            builder.redirectOutput();
            builder.redirectErrorStream(true);
            if (osname.contains("Win")) {
               String[] cmd = new String[]{"cmd", "/c", "taskkill", "/f", "/im", webdriver + ".exe"};
               builder.command(cmd);
            } else {
               String[] cmd = new String[]{"killall", "-v", webdriver};
               builder.command(cmd);
            }

            Process process = builder.start();
            Logger.trace("[SeleniumUtils] Command-Object: " + process.toString());
            Logger.trace("[SeleniumUtils] Command InputStream: " + process.getInputStream().toString());
            InputStream is = process.getInputStream();
            Reader r = new InputStreamReader(is);
            BufferedReader in = new BufferedReader(r);
            String output = "";
            int linerun = 0;

            String line;
            while ((line = in.readLine()) != null) {
               if (++linerun > 1) {
                  output = output + "\n";
               }

               output = output + line;
            }

            in.close();
            Logger.trace("[SeleniumUtils] Command Input/Output/Error: " + output);
         } catch (Exception error) {
            Logger.error("[SeleniumUtils] WebDriver Task-Kill fehlgeschlagen! Stacktrace: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static void showFormatedListOfAllWebElementsInLog(WebDriver seleniumWebDriver, String xpathForElements) throws Exception {
      List<WebElement> allElements = seleniumWebDriver.findElements(By.xpath(xpathForElements));
      DecimalFormat df = new DecimalFormat("0000");
      String logListe = new String();

      for (int i = 0; i < allElements.size(); i++) {
         logListe = logListe
            + "\n| "
            + df.format(i)
            + " |  outerHTML:: "
            + allElements.get(i).getAttribute("outerHTML")
            + " |  innerHTML:: "
            + allElements.get(i).getAttribute("innerHTML")
            + " |  getText (shrinked):: "
            + StringCharUtils.shrinkString(allElements.get(i).getText());
      }

      Logger.trace("[SeleniumUtils] Liste aller WebElemente die dem xPath entsprechen:" + logListe);
   }

   public static void showSortedListOfTextOfAllWebElements(WebDriver seleniumWebDriver, String xpathForElements, boolean reverseSort) throws Exception {
      List<WebElement> allElements = seleniumWebDriver.findElements(By.xpath(xpathForElements));
      DecimalFormat df = new DecimalFormat("0000");
      String logListe = new String();
      ArrayList<String> obtainedList = new ArrayList<>();

      for (WebElement we : allElements) {
         obtainedList.add(we.getText());
      }

      ArrayList<String> sortedList = new ArrayList<>();

      for (String s : obtainedList) {
         sortedList.add(s);
      }

      Collections.sort(sortedList);
      if (reverseSort) {
         Collections.reverse(sortedList);
      }

      for (int i = 0; i < sortedList.size(); i++) {
         logListe = logListe + "\n| " + df.format(i) + " |  " + StringCharUtils.shrinkString(sortedList.get(i));
      }

      Logger.trace("[SeleniumUtils] Liste aller WebElemente-Texte die dem xPath entsprechen (sortiert):" + logListe);
   }

   public static ArrayList<String> getSortedDatesAsStringOfAllWebElements(
      WebDriver seleniumWebDriver, String xpathForElements, String dateRegex, boolean reverseSort
   ) throws Exception {
      List<WebElement> allElements = seleniumWebDriver.findElements(By.xpath(xpathForElements));
      ArrayList<String> originalDateTextList = new ArrayList<>();
      ArrayList<String> correctDateTextList = new ArrayList<>();
      DecimalFormat df2 = new DecimalFormat("00");
      DecimalFormat df4 = new DecimalFormat("0000");
      new String();

      for (WebElement we : allElements) {
         String elementText = we.getText();
         Logger.trace("[SeleniumUtils] Linktext der nun nach Datum durchsucht wird:" + elementText);
         Pattern datumsMuster = Pattern.compile(dateRegex);
         Matcher datumsSuche = datumsMuster.matcher(elementText);
         datumsSuche.find();
         Logger.trace("[SeleniumUtils] Search-Matcher: " + datumsSuche);
         originalDateTextList.add(datumsSuche.group(0));
         String[] datumArray = datumsSuche.group(0).split("\\.");
         correctDateTextList.add(datumArray[2] + df2.format(Integer.valueOf(datumArray[1])) + df2.format(Integer.valueOf(datumArray[0])));
      }

      String logListe = "";

      for (int i = 0; i < originalDateTextList.size(); i++) {
         logListe = logListe + "\n| " + df4.format(i) + " |  " + StringCharUtils.shrinkString(originalDateTextList.get(i));
      }

      Logger.trace("[SeleniumUtils] Liste aller ausgelesenen Datum-Texte in WebElemente-Texte dem xPath entsprechen (im Original):" + logListe);
      logListe = "";

      for (int i = 0; i < correctDateTextList.size(); i++) {
         logListe = logListe + "\n| " + df4.format(i) + " |  " + StringCharUtils.shrinkString(correctDateTextList.get(i));
      }

      Logger.trace("[SeleniumUtils] Liste aller ausgelesenen Datum-Texte in WebElemente-Texte dem xPath entsprechen (neu formatiert):" + logListe);
      ArrayList<String> sortedList = new ArrayList<>();

      for (String s : correctDateTextList) {
         sortedList.add(s);
      }

      Collections.sort(sortedList);

      for (int i = 0; i < sortedList.size(); i++) {
         for (int x = 0; x < correctDateTextList.size(); x++) {
            sortedList.set(i, sortedList.get(i).replaceAll(correctDateTextList.get(x), originalDateTextList.get(x)));
         }
      }

      if (reverseSort) {
         Collections.reverse(sortedList);
      }

      logListe = "";

      for (int i = 0; i < sortedList.size(); i++) {
         logListe = logListe + "\n| " + df4.format(i) + " |  " + StringCharUtils.shrinkString(sortedList.get(i));
      }

      Logger.trace("[SeleniumUtils] Liste aller ausgelesenen Datum-Texte in WebElemente-Texte dem xPath entsprechen (sortiert):" + logListe);
      return sortedList;
   }

   public static String getFormatedListOfAllWebElements(WebDriver seleniumWebDriver, String xpathForElements) throws Exception {
      List<WebElement> allButtons = seleniumWebDriver.findElements(By.xpath(xpathForElements));
      DecimalFormat df = new DecimalFormat("0000");
      String logListe = new String();

      for (int i = 0; i < allButtons.size(); i++) {
         logListe = logListe
            + "\n| "
            + df.format(i)
            + " |  outerHTML:: "
            + allButtons.get(i).getAttribute("outerHTML")
            + " |  innerHTML:: "
            + allButtons.get(i).getAttribute("innerHTML")
            + " |  getText (shrinked):: "
            + StringCharUtils.shrinkString(allButtons.get(i).getText());
      }

      Logger.trace("[SeleniumUtils] Liste aller WebElemente die dem xPath entsprechen:" + logListe);
      return logListe;
   }

   public static void clickElementHandleErrors(
      WebDriver seleniumWebDriver,
      String elementName,
      String xPath,
      String loaderCatchString,
      String loaderExclusion,
      String loaderPath,
      String loadingText,
      boolean loaderCritIsElement
   ) throws NoSuchElementException, TimeoutException, Exception {
      String getLogMethod = "[clickErrorHandle] ";
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      boolean isSelfException = false;
      WebElement thisElement = null;
      Logger.debug(getLogMethod + "click " + elementName + ": " + xPath);

      try {
         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(xPath)));
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new NoSuchElementException("element '" + elementName + "' not found: " + ExceptionUtils.getStackTrace(notFounderr));
         }

         boolean clickSuccessful = false;
         boolean clickCanceled = false;
         int round = 1;

         do {
            try {
               thisElement = seleniumWebDriver.findElement(By.xpath(xPath));
               wait1.until(ExpectedConditions.elementToBeClickable(thisElement));
               thisElement.click();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
               Thread.sleep(500L);
               clickSuccessful = true;
            } catch (ElementClickInterceptedException clickError) {
               if (!clickError.getMessage().contains(loaderCatchString) && !clickError.getMessage().contains("bb-notification--success")) {
                  if (clickError.getMessage().contains(loaderExclusion)) {
                     Logger.trace(
                        getLogMethod
                           + "{ElementClickInterceptedException} element '"
                           + elementName
                           + "' miss, error-Overlay catch the click: "
                           + clickError.getMessage().split("\\R", 2)[0]
                     );
                     clickCanceled = true;
                     break;
                  }

                  // Fork 1.0.5: aus Nightly 0.9.83 übernommen – Chrome nennt das Element inzwischen zwischen beiden Textteilen
                  if (!clickError.getMessage().contains("element click intercepted: Element ")
                     || !clickError.getMessage().contains(" is not clickable at point")) {
                     Logger.trace(
                        getLogMethod
                           + "{ElementClickInterceptedException} element '"
                           + elementName
                           + "' miss the click: "
                           + clickError.getMessage().split("\\R", 2)[0]
                           + "\nwith this outerHTML:\n"
                     );
                     isSelfException = true;
                     throw new Exception(
                        "{ElementClickInterceptedException} element '" + elementName + "' miss the click: " + ExceptionUtils.getStackTrace(clickError)
                     );
                  }

                  Logger.trace(
                     getLogMethod
                        + "{ElementClickInterceptedException} element '"
                        + elementName
                        + "' click intercepted: Element is not clickable at point -> versuche 'Scroll Element to Middle und Action-Click' als Alternative ..."
                  );
                  scrollElementInMiddleOfScreen(seleniumWebDriver, xPath);
                  waitForJSandJQueryToLoad(seleniumWebDriver);
                  waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
                  Thread.sleep(250L);
                  Actions actions = new Actions(seleniumWebDriver);
                  thisElement = seleniumWebDriver.findElement(By.xpath(xPath));
                  actions.moveToElement(thisElement).click().build().perform();
                  waitForJSandJQueryToLoad(seleniumWebDriver);
                  waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
                  clickSuccessful = true;
               } else {
                  Logger.trace(
                     getLogMethod
                        + "{ElementClickInterceptedException} element '"
                        + elementName
                        + "' miss, loader catch the click: "
                        + clickError.getMessage().split("\\R", 2)[0]
                  );
                  waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
                  Thread.sleep(1000L);
               }
            } catch (TimeoutException timeoutError) {
               if (timeoutError.getMessage().contains("waiting for element to be clickable")
                  && round != 2
                  && round != 4
                  && round != 6
                  && round != 8
                  && round != 10) {
                  Logger.trace(
                     getLogMethod + "{TimeoutException} element '" + elementName + "' not clickable at this time: " + timeoutError.getMessage()
                  );
                  thisElement = seleniumWebDriver.findElement(By.xpath(xPath));
               } else if (round != 2 && round != 4 && round != 6 && round != 8 && round != 10) {
                  if (!timeoutError.getMessage().contains("waiting for element to be clickable")) {
                     isSelfException = true;
                     throw new Exception("{TimeoutException}SELF element '" + elementName + "' click-timeout: " + ExceptionUtils.getStackTrace(timeoutError));
                  }
               } else {
                  Logger.trace(
                     getLogMethod
                        + "{TimeoutException} element '"
                        + elementName
                        + "' not clickable at this time: Expected condition failed: waiting for element to be clickable ->  Versuch #"
                        + round
                        + ": wende 'action' als Alternative an..."
                  );
                  Actions actions = new Actions(seleniumWebDriver);
                  thisElement = seleniumWebDriver.findElement(By.xpath(xPath));
                  actions.moveToElement(thisElement).click().build().perform();
                  waitForJSandJQueryToLoad(seleniumWebDriver);
                  waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
                  Thread.sleep(250L);
                  clickSuccessful = true;
               }
            } catch (StaleElementReferenceException statleError) {
               try {
                  Logger.trace(getLogMethod + "... reagiere auf {StaleElementReferenceException} element '" + elementName + "'...");
                  thisElement = seleniumWebDriver.findElement(By.xpath(xPath));
               } catch (NoSuchElementException notFound) {
                  Logger.trace(
                     getLogMethod
                        + "{StaleElementReferenceException} element '"
                        + elementName
                        + "'Element nicht mehr gefunden nach StaleElementReferenceException..."
                  );
                  clickCanceled = true;
                  break;
               }
            } catch (NoSuchElementException notFound) {
               Logger.trace(
                  getLogMethod + "{NoSuchElementException} element '" + elementName + "'Element nicht mehr gefunden... breche ab... eventuell Folgefehler..."
               );
               clickCanceled = true;
               break;
            } catch (ElementNotInteractableException notClickable) {
               throw new ElementNotInteractableException("Element not clickable, maybe a shadow-twin was selected: " + notClickable.getMessage());
            }

            if (round > 60) {
               isSelfException = true;
               throw new Exception("element '" + elementName + "' round-timeout for click on the element");
            }

            round++;
         } while (!clickSuccessful);

         if (clickCanceled) {
            Logger.debug(getLogMethod + "clicking on element '" + elementName + "' was canceled. now you have to check the page for errors...");
            seleniumWebDriver.switchTo().defaultContent();
         } else {
            Logger.debug(getLogMethod + "clicking on element '" + elementName + "' was successfully. now wait for loading...");
            seleniumWebDriver.switchTo().defaultContent();
            waitForPageLoading(seleniumWebDriver, loaderPath, loadingText, loaderCritIsElement);
         }
      } catch (ElementNotInteractableException notClickable) {
         throw new ElementNotInteractableException(notClickable.getMessage());
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static void waitForPageLoading(WebDriver seleniumWebDriver, String xPath, String loadingText, boolean isElementSearch) throws Exception {
      String getLogMethod = "[waitForPageLoading] ";
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      int waitCyclus = 0;
      int currentloaderRound = 0;
      int allLoaderRounds = 0;

      do {
         try {
            waitForJSandJQueryToLoad(seleniumWebDriver);
            if (StringCharUtils.isNullOrEmptyOrNothing(xPath)) {
               xPath = "//div[contains(@class,'LoadingOverlay') or contains(@class,'pageLoader') and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
            }

            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(xPath)));
            WebElement loaderElement = seleniumWebDriver.findElements(By.xpath(xPath)).get(0);
            String loaderElementText = "DummyText";

            try {
               loaderElementText = StringCharUtils.shrinkString(loaderElement.getText());
            } catch (Exception error) {
               Logger.error("[SeleniumUtils] " + getLogMethod + "Text des Loaders nicht lesbar: " + error.getMessage());
            }

            if ((isElementSearch || !loaderElementText.contains(loadingText)) && !isElementSearch) {
               Logger.debug(
                  "[SeleniumUtils] "
                     + getLogMethod
                     + "Warte-Text in xPath nicht (mehr) gefunden, Laden ist wohl beendet (Lade-Dauer: ca. "
                     + waitCyclus
                     + " Sek.)"
               );
               break;
            }

            Logger.trace(
               "[SeleniumUtils] " + getLogMethod + "xPath und/oder Text von Loader-Animation gefunden, fokusiere Loader und warte eine Sekunde ..."
            );
            scrollElementInMiddleOfScreen(seleniumWebDriver, xPath);
            Thread.sleep(1000L);
            waitCyclus++;
            if (++currentloaderRound >= 5) {
               JavascriptExecutor js = (JavascriptExecutor)seleniumWebDriver;
               Logger.trace(
                  "[SeleniumUtils] " + getLogMethod + "scroll up to restart the scroll-down action, because the time to load looks like the load is hang..."
               );
               js.executeScript("window.scrollTo(0, 0)", new Object[0]);
               Thread.sleep(2000L);
               currentloaderRound = 0;
            }

            // Fork 1.0.5: aus Nightly 0.9.83 übernommen – nicht endlos auf eine hängende Ladeanimation warten
            if (++allLoaderRounds >= 7) {
               Logger.trace("[SeleniumUtils] " + getLogMethod + "xPath und/oder Text von Loader-Animation nach vielen Runden immer noch da?! Breche daher ab...");
               break;
            }
         } catch (StaleElementReferenceException loaderErneuert) {
            // Fork 1.0.18: Die Seite hat die Ladeanimation beim Hinscrollen ersetzt oder entfernt. Neu suchen statt den Abruf
            // abzubrechen; waitCyclus begrenzt die Versuche (Issue #31)
            waitCyclus++;
            Logger.debug("[SeleniumUtils] " + getLogMethod + "Ladeanimation wurde von der Seite ausgetauscht, suche sie erneut ...");
         } catch (TimeoutException | NoSuchElementException | IndexOutOfBoundsException notFounderr) {
            Logger.debug(
               "[SeleniumUtils] "
                  + getLogMethod
                  + "Loader-xPath not found, Laden ist wohl beendet (Lade-Dauer: ca. "
                  + waitCyclus
                  + " Sek.) :: "
                  + notFounderr.getMessage()
            );
            waitForJSandJQueryToLoad(seleniumWebDriver);
            break;
         }
      } while (waitCyclus < 60);
   }

   public static void waitForWindow(WebDriver seleniumWebDriver) throws InterruptedException {
      int timecount = 1;

      do {
         seleniumWebDriver.getWindowHandles();
         Thread.sleep(200L);
      } while (++timecount <= 30 && seleniumWebDriver.getWindowHandles().size() != 2);
   }

   public static void switchToModalDialog(WebDriver seleniumWebDriver, String parent) {
      if (seleniumWebDriver.getWindowHandles().size() == 2) {
         for (String window : seleniumWebDriver.getWindowHandles()) {
            if (!window.equals(parent)) {
               seleniumWebDriver.switchTo().window(window);
               System.out.println("Modal dialog found");
               break;
            }
         }
      }
   }

   public static void closeCookieLaw(
      WebDriver seleniumWebDriver,
      String logIdent,
      String longName,
      String logo,
      String cookieDetectPath,
      String cookieAcceptPath,
      String loaderCatchString,
      String loaderExclusion,
      String loaderPath,
      String loaderText
   ) throws Exception {
      logIdent = logIdent + "[SeleniumUtils] ";
      String getLogMethod = "[closeCookieLaw] ";
      boolean isSelfException = false;
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      WebDriverWait wait7 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(7L));
      boolean isClosed = false;
      int round = 1;
      WebElement submitButton = null;
      String iframeID = null;
      int shadowCount = cookieDetectPath.split(",").length - 1;
      String[] shadowHostPath = new String[shadowCount];
      String shadowContentPath = null;
      WebElement[] shadowHost = new WebElement[shadowCount];
      SearchContext shadowRoot = null;
      WebElement shadowContent = null;

      do {
         try {
            if (cookieDetectPath.startsWith("iframe")) {
               iframeID = cookieDetectPath.split(":")[1];
               wait3.until(ExpectedConditions.presenceOfElementLocated(By.id(iframeID)));
               Logger.debug(logIdent + getLogMethod + "Cookie-Law im iFrame gefunden das nun geschlossen werden soll...");
               seleniumWebDriver.switchTo().frame(iframeID);
               wait7.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cookieAcceptPath)));
               submitButton = seleniumWebDriver.findElement(By.xpath(cookieAcceptPath));
            } else if (cookieDetectPath.startsWith("//")) {
               wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cookieDetectPath)));
               Logger.debug(logIdent + getLogMethod + "Cookie-Law mit xPath gefunden das nun geschlossen werden soll...");
            } else {
               String cookieCssPath = cookieDetectPath;
               Logger.debug(logIdent + getLogMethod + "shadowCount: " + shadowCount);
               if (cookieDetectPath.contains("###")) {
                  cookieCssPath = cookieDetectPath.replace("###", "");
               }

               for (int shadow = 0; shadow < shadowCount; shadow++) {
                  shadowHostPath[shadow] = cookieCssPath.split(",")[shadow];
                  Logger.trace(logIdent + getLogMethod + "shadowHostPath: " + java.util.Arrays.toString(shadowHostPath)); // Fork 1.0.10: Array statt seiner Adresse ins Log
                  if (shadow == 0) {
                     wait3.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(shadowHostPath[shadow])));
                     shadowHost[shadow] = seleniumWebDriver.findElement(By.cssSelector(shadowHostPath[shadow]));
                  } else {
                     try {
                        shadowHost[shadow] = shadowRoot.findElement(By.cssSelector(shadowHostPath[shadow]));
                     } catch (NoSuchElementException notFind) {
                        int rounds = 0;

                        do {
                           Thread.sleep(1000L);

                           try {
                              shadowHost[shadow] = shadowRoot.findElement(By.cssSelector(shadowHostPath[shadow]));
                           } catch (NoSuchElementException notFindNext) {
                              shadowHost[shadow] = null;
                           }
                        } while (shadowContent == null && ++rounds < 3);
                     }
                  }

                  Logger.trace(logIdent + getLogMethod + "Cookie-Law shadowHost#" + shadow + ":\n" + shadowHost[shadow].getAttribute("outerHTML"));
                  if (shadowHost[shadow] == null) {
                     Logger.debug(
                        logIdent + getLogMethod + "Kein Cookie-Law gefunden das geschlossen werden konnte: shadowHost" + shadow + "  = null"
                     );
                     isClosed = true;
                     break;
                  }

                  shadowRoot = shadowHost[shadow].getShadowRoot();
                  Logger.trace(logIdent + getLogMethod + "Cookie-Law shadowRoot: " + shadowRoot);
               }

               if (shadowRoot == null) {
                  Logger.debug(logIdent + getLogMethod + "Kein Cookie-Law gefunden das geschlossen werden konnte: shadowRoot = null");
                  isClosed = true;
                  break;
               }

               shadowContentPath = cookieCssPath.split(",")[shadowCount];
               Logger.trace(logIdent + getLogMethod + "shadowContentPath: " + shadowContentPath);
               int rounds = 0;

               do {
                  Thread.sleep(500L);

                  try {
                     shadowContent = shadowRoot.findElement(By.cssSelector(shadowContentPath));
                  } catch (NoSuchElementException notFind) {
                     shadowContent = null;
                  }
               } while (shadowContent == null && ++rounds < 3);

               Logger.trace(logIdent + getLogMethod + "Cookie-Law shadowContent:\n" + shadowContent.getAttribute("outerHTML"));
               if (shadowContent == null) {
                  Logger.debug(logIdent + getLogMethod + "Kein Cookie-Law gefunden das geschlossen werden konnte: shadowContent = null;");
                  isClosed = true;
                  break;
               }

               Logger.debug(logIdent + getLogMethod + "Cookie-Law mit CSS gefunden das nun geschlossen werden soll...");
               if (cookieAcceptPath.equals("*")) {
                  submitButton = shadowContent;
               } else {
                  submitButton = shadowContent.findElement(By.cssSelector(cookieAcceptPath));
               }
            }

            try {
               if (!cookieDetectPath.startsWith("//") && !cookieDetectPath.startsWith("iframe")) {
                  try {
                     submitButton.click();
                     waitForJSandJQueryToLoad(seleniumWebDriver);
                  } catch (ElementClickInterceptedException clickIntercept) {
                     Logger.debug(logIdent + getLogMethod + "ElementClickInterceptedException: " + clickIntercept.getMessage().split("\n")[0]);
                     Logger.debug(logIdent + getLogMethod + "Klicke shadowContent als Alternative...");
                     shadowContent.click();
                  }

                  waitForJSandJQueryToLoad(seleniumWebDriver);
               } else {
                  clickElementHandleErrors(
                     seleniumWebDriver, "acceptCookies", cookieAcceptPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                  );
               }

               Thread.sleep(1500L);

               try {
                  if (!cookieDetectPath.startsWith("//") && !cookieDetectPath.startsWith("iframe")) {
                     shadowRoot.findElement(By.cssSelector(shadowContentPath));
                  } else {
                     seleniumWebDriver.findElement(By.xpath(cookieDetectPath));
                  }

                  if (round >= 5) {
                     isSelfException = true;
                     throw new Exception("Klick hat auch nach 5 Versuchen nicht gewirkt?!");
                  }

                  round++;
               } catch (NoSuchElementException notFind) {
                  isClosed = true;
               }
            } catch (Exception error) {
               if (!error.getMessage().contains("detached shadow root") && !error.getMessage().contains("contains unresolvable namespaces")) {
                  if (isSelfException) {
                     throw new Exception("Cookie-Law konnte nicht geschlossen werden: " + error.getMessage());
                  }

                  isSelfException = true;
                  throw new Exception("Cookie-Law konnte nicht geschlossen werden: " + ExceptionUtils.getStackTrace(error));
               }

               isClosed = true;
            }
         } catch (TimeoutException noCookieLawAfterWait) {
            Logger.debug(
               logIdent
                  + getLogMethod
                  + "Kein Cookie-Law gefunden das geschlossen werden konnte: wait timeout (TimeoutException): "
                  + noCookieLawAfterWait.getMessage().split("\n")[0]
            );
            isClosed = true;
         } catch (NoSuchElementException noElement) {
            Logger.debug(
               logIdent + getLogMethod + "Cookie-Law oder Element nicht gefunden (NoSuchElementException): " + noElement.getMessage().split("\n")[0]
            );
            isClosed = true;
         } catch (Exception error) {
            Logger.debug(logIdent + getLogMethod + "Cookie-Law  konnte nicht geschlossen werden: " + ExceptionUtils.getStackTrace(error));
            isClosed = true;
         }
      } while (!isClosed);
   }

   public static void checkSecBorderBuster(
      WebDriver seleniumWebDriver,
      String logIdent,
      String longName,
      String logo,
      String loaderCatchString,
      String loaderExclusion,
      String loaderPath,
      String loaderText
   ) throws Exception {
      logIdent = logIdent + "[SeleniumUtils] ";
      String getLogMethod = "[checkSecBorderBuster] ";
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      WebDriverWait wait15 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));

      try {
         String reCaptchaDetect = "//iframe[@title='reCAPTCHA']";
         String reCaptchaCheckboxPath = "//span[contains(@class,'recaptcha-checkbox')]";
         wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(reCaptchaDetect)));
         Logger.debug(logIdent + getLogMethod + "Security-Border erkannt, starte Challange ...");
         WebElement reCaptchaFrame = seleniumWebDriver.findElement(By.xpath(reCaptchaDetect));
         seleniumWebDriver.switchTo().frame(reCaptchaFrame.getAttribute("name"));

         try {
            clickElementHandleErrors(
               seleniumWebDriver,
               "startChallangeCheckbox",
               reCaptchaCheckboxPath,
               loaderCatchString,
               loaderExclusion,
               loaderPath,
               loaderText,
               true
            );
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         boolean callangeToDo = true;
         int challangeRound = 1;

         do {
            try {
               String reCaptchaChallengeDetect = "//iframe[contains(@title,'recaptcha challenge')]";
               wait15.until(ExpectedConditions.presenceOfElementLocated(By.xpath(reCaptchaChallengeDetect)));
               Logger.debug(logIdent + getLogMethod + "Sicherheits-Challange erkannt, starte Buster ...");
               Thread.sleep(2000L);
               WebElement reCaptchaChallengeFrame = seleniumWebDriver.findElement(By.xpath(reCaptchaChallengeDetect));
               seleniumWebDriver.switchTo().frame(reCaptchaChallengeFrame.getAttribute("name"));
            } catch (TimeoutException | NoSuchElementException waiterror) {
               if (challangeRound == 1) {
                  throw new Exception("WebDriver-Fehler: Sicherheitsaufgabe nach Aufruf nicht erkannt?! " + waiterror.getMessage());
               }

               callangeToDo = false;
               break;
            }

            try {
               Thread.sleep(500L);
               String helpShadowPath = "//div[contains(@class,'help-button-holder')]";
               wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(helpShadowPath)));
               WebElement helpShadow = seleniumWebDriver.findElement(By.xpath(helpShadowPath));
               helpShadow.click();
               Logger.debug(logIdent + getLogMethod + "Challange-Buster click #" + challangeRound + " done, wait...");
               waitForJSandJQueryToLoad(seleniumWebDriver);
               challangeRound++;
               Thread.sleep(4000L);
            } catch (ElementClickInterceptedException clickerror) {
               try {
                  seleniumWebDriver.findElement(By.xpath(reCaptchaDetect));
                  Logger.trace(logIdent + getLogMethod + "Security-Border ist wohl noch am schließen ...");
               } catch (TimeoutException | NoSuchElementException waiterror) {
                  callangeToDo = false;
               }
            } catch (TimeoutException | NoSuchElementException waiterror) {
               if (challangeRound == 1) {
                  throw new Exception("WebDriver-Fehler: Sicherheitsaufgabe erkannt, aktivieren Sie eine Erweiterung zum Erledigen");
               }

               callangeToDo = false;
            }

            if (challangeRound > 15) {
               throw new Exception("WebDriver-Fehler: Sicherheitsaufgabe nach 15 Versuchen ungelöst. Bitte versuchen Sie es nochmals");
            }

            seleniumWebDriver.switchTo().defaultContent();
         } while (callangeToDo);
      } catch (TimeoutException | NoSuchElementException ignored) {
      }
   }

   public static String checkWebDriverResponse(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String logIdent,
      String longName,
      String logo,
      String[] xpathSearchArray,
      String[] xpathSearchArrayExclusion
   ) throws Exception {
      logIdent = logIdent + "[SeleniumUtils] ";
      String getLogMethod = "[checkWebDriverResponse] ";
      boolean isSelfException = false;

      try {
         Logger.trace(logIdent + getLogMethod + "Funktion 'StringCharUtils.checkWebDriverResponse' wurde aufgerufen...");
         xpathSearchString = xpathSearchArray;
         xpathSearchStringExclusion = xpathSearchArrayExclusion;
         WebElement xPathResultElement = null;
         String xPathResult = null;
         String xpathSearchRun = null;

         try {
            for (String searchString : xpathSearchString) {
               try {
                  xPathResultElement = seleniumWebDriver.findElement(By.xpath(searchString));
                  Logger.debug(logIdent + getLogMethod + "Gefundene xPathExpression: " + searchString);
                  xPathResult = xPathResultElement.getText();
                  boolean isReal = true;
                  if (StringCharUtils.isNullOrEmptyOrNothing(xPathResult)) {
                     Logger.debug(
                        logIdent
                           + getLogMethod
                           + "diese xPathExpression ist aber beim Auslesen mit Selenium leer und liefert keinen Text ... versuche noch alternativ den CSS-InnerHTML ..."
                     );
                     xPathResult = xPathResultElement.getAttribute("innerHTML");
                     xPathResult = xPathResult.replaceAll("\\<.*?\\>", "").trim();
                     if (StringCharUtils.isNullOrEmptyOrNothing(xPathResult)) {
                        Logger.debug(logIdent + getLogMethod + "diese xPathExpression ist aber scheinbar wirklich leer und liefert keinen Text ...");
                        isReal = false;
                     } else {
                        Logger.debug(
                           logIdent + getLogMethod + "diese xPathExpression enthält den innerHTML (ohne HTML-Tags!) also nur Text: " + xPathResult
                        );
                     }
                  }

                  if (!StringCharUtils.isNullOrEmptyOrNothing(xPathResult)) {
                     for (String searchExclusionString : xpathSearchStringExclusion) {
                        if (xPathResult.contains(searchExclusionString)) {
                           Logger.debug(logIdent + getLogMethod + "diese xPathExpression enthält aber folgende Ausnahme: " + searchExclusionString);
                           isReal = false;
                        }
                     }
                  }

                  if (isReal) {
                     xpathSearchRun = searchString;
                     break;
                  }
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  Logger.trace(logIdent + getLogMethod + "xPathExpression '" + searchString + "' ergab kein Ergebnis");
               }
            }
         } catch (Exception notFounderr) {
            isSelfException = true;
            throw new Exception("xPath-Suche fehlerhaft: " + ExceptionUtils.getStackTrace(notFounderr));
         }

         if (xpathSearchRun != null) {
            String formatedMessageText;

            try {
               formatedMessageText = StringCharUtils.formMessageText(logIdent + getLogMethod, xPathResult);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error);
            }

            String xPathResultHTML = xPathResultElement.getAttribute("outerHTML");
            Logger.trace(logIdent + getLogMethod + "xPathExpressions outerHTML: " + xPathResultHTML);
            if ((xPathResultHTML.contains("info") || xPathResultHTML.contains("Info") || xpathSearchRun.contains("info") || xpathSearchRun.contains("Info"))
               && !xPathResultHTML.contains("class=\"screeninfo\"")
               && !xPathResultHTML.contains("error")
               && !xPathResultHTML.contains("Error")
               && !xpathSearchRun.contains("error")
               && !xpathSearchRun.contains("Error")
               && !xPathResultHTML.contains("alert-danger")
               && !xPathResultHTML.contains("alert-icon")
               && !xPathResultHTML.contains("alert-warn")
               && !xPathResultHTML.contains("aufgrund von Systemarbeiten")) {
               Logger.info(logIdent + getLogMethod + "Informations-Nachricht der " + longName + ": " + formatedMessageText);
               WebProgressMonitor.log("Informations-Nachricht der " + longName + ": " + formatedMessageText);
               return null;
            } else if ((
                  xPathResultHTML.contains("warn")
                     || xPathResultHTML.contains("Warn")
                     || xpathSearchRun.contains("warn")
                     || xpathSearchRun.contains("Warn")
                     || xPathResultHTML.contains("exclamationMark")
                     || xPathResultHTML.contains("Ohne ausreichend Guthaben")
                     || xPathResultHTML.contains("servicebanner")
               )
               && !xPathResultHTML.contains("error")
               && !xPathResultHTML.contains("Error")
               && !xPathResultHTML.contains("ERROR")
               && !xpathSearchRun.contains("error")
               && !xpathSearchRun.contains("Error")
               && !xPathResultHTML.contains("iconWarning")
               && !xpathSearchRun.contains("iconWarning")
               && !xPathResultHTML.contains("alert-danger")
               && !xPathResultHTML.contains("alert-icon")
               && !xPathResultHTML.contains("alert-warn")) {
               Logger.warn(logIdent + getLogMethod + "Warnungs-Nachricht der " + longName + ": " + formatedMessageText);
               WebProgressMonitor.log("Warnungs-Nachricht der " + longName + ": " + formatedMessageText);
               return null;
            } else if (!xPathResultHTML.contains(" hidden") && !xPathResultHTML.contains(" Hidden")) {
               WebDialogs.error("Fehlermeldung von " + longName + ":\n\n\n" + formatedMessageText, logo);
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + formatedMessageText);
            } else {
               Logger.debug(logIdent + getLogMethod + "dieses xPathResultHTML enthält aber folgende Attribute-Ausnahme: hidden");
               return null;
            }
         } else {
            return null;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkWebDriverResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String downloadStatementAndConvert(
      WebDriver seleniumWebDriver,
      String logIdent,
      String downloadButtonPath,
      String fileencoding,
      String loader_catchstring,
      String loader_exclustions,
      String loader_path,
      String loader_text
   ) throws Exception {
      logIdent = logIdent + "[SeleniumUtils] ";
      String getLogMethod = "[downloadStatementAndConvert] ";
      boolean isSelfException = false;
      Logger.trace(logIdent + getLogMethod + "Funktion 'StringCharUtils.downloadStatementAndConvert' wurde aufgerufen...");
      File downloadedFile = null;
      String doctext = null;
      String doctype = "???";

      try {
         boolean localTest = false;
         if (localTest) {
            String docFixTempFilePath = "C:\\Users\\richs\\Desktop\\Kontoauszug.xlsx";
            downloadedFile = new File(docFixTempFilePath);
         }

         boolean downloadedFileIsFalse = false;
         int downloadCount = 1;

         do {
            if (!localTest) {
               WebElement downloadButton = seleniumWebDriver.findElement(By.xpath(downloadButtonPath));
               JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{downloadButton});

               try {
                  clickElementHandleErrors(
                     seleniumWebDriver,
                     "downloadButton",
                     downloadButtonPath,
                     loader_catchstring,
                     loader_exclustions,
                     loader_path,
                     loader_text,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               Logger.debug(logIdent + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

               do {
                  Thread.sleep(500L);
                  int waiter = 0;

                  do {
                     downloadedFile = FileSysUtils.lastFileModified(BrowserFactory.downloadDir());
                     if (downloadedFile == null) {
                        Thread.sleep(1000L);
                        waiter++;
                     }
                  } while (downloadedFile == null && waiter < 30);

                  if (downloadedFile == null || !downloadedFile.exists()) {
                     isSelfException = true;
                     throw new Exception(
                        "Download des Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                           + System.getProperty("chromium.root.path")
                           + "' und '"
                           + BrowserFactory.downloadDir()
                           + "' eintragen"
                     );
                  }
               } while (downloadedFile.getAbsolutePath().endsWith(".crdownload") || downloadedFile.getAbsolutePath().endsWith(".tmp"));
            }

            Logger.debug(logIdent + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
            doctype = downloadedFile.getAbsolutePath().substring(downloadedFile.getAbsolutePath().lastIndexOf(".") + 1).toLowerCase();
            if (!doctype.equals("txt") && !doctype.equals("htm") && !doctype.equals("html") && !doctype.equals("asp") && !doctype.equals("js")) {
               downloadedFileIsFalse = false;
            } else {
               Logger.warn(
                  logIdent + getLogMethod + "wrong downloaded file: " + downloadedFile.getAbsolutePath() + " / Falscher Dateityp, versuche es nochmals ..."
               );
               downloadCount++;
               downloadedFileIsFalse = true;
            }

            if (downloadCount >= 4) {
               isSelfException = true;
               throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert: Typ: " + doctype.toUpperCase());
            }
         } while (downloadedFileIsFalse);

         if (doctype.equals("xls")) {
            Logger.debug(logIdent + getLogMethod + "[downloaded " + doctype + "-FILE]: " + downloadedFile);
            Logger.debug(logIdent + getLogMethod + "Erzeuge einen Kontoauszug aus dem " + doctype.toUpperCase() + "-Dokument ...");

            try {
               // Fork 1.0.9: Leseablauf jetzt in ExcelTextUtils. doctext ist hier noch null – der
               // Originalcode hat "doctext = doctext + …" gerechnet, der Text beginnt deshalb bis heute
               // mit dem Wort "null". Genau so bleibt es.
               String excelText = ExcelTextUtils.getSheetAsText(downloadedFile, ExcelTextUtils.Format.XLS, true);
               if (!excelText.isEmpty()) {
                  doctext = doctext + excelText;
               }
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Beim Lesen der hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
            }
         } else if (doctype.equals("xlsx")) {
            Logger.debug(logIdent + getLogMethod + "[downloaded " + doctype + "-FILE]: " + downloadedFile);
            Logger.debug(logIdent + getLogMethod + "Erzeuge einen Kontoauszug aus dem " + doctype.toUpperCase() + "-Dokument ...");

            try {
               // Fork 1.0.9: Leseablauf jetzt in ExcelTextUtils, siehe den xls-Zweig oben.
               String excelText = ExcelTextUtils.getSheetAsText(downloadedFile, ExcelTextUtils.Format.XLSX, true);
               if (!excelText.isEmpty()) {
                  doctext = doctext + excelText;
               }
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Beim Lesen der hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
            }
         } else if (doctype.equals("csv")) {
            String fileResponse = "";
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            Logger.trace(
               logIdent
                  + getLogMethod
                  + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN RAW DATA WITH ORIGINAL ENCODING ======================\n"
                  + fileResponse
                  + "\n======================= END RAW DATA WITH ORIGINAL ENCODING =======================\n"
            );
            if (!fileencoding.equals("UTF-8")) {
               Logger.info(
                  logIdent
                     + getLogMethod
                     + "CSV-Datei mit Zeichen-Codierung '"
                     + fileencoding
                     + "' auslesen und zu System-Codierung '"
                     + System.getProperty("file.encoding")
                     + "' konvertieren..."
               );
               byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
               doctext = new String(filebytes, System.getProperty("file.encoding"));
            } else {
               doctext = fileResponse;
            }
         }

         if (!localTest) {
            FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
            Logger.debug(logIdent + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
         }

         Logger.trace(
            logIdent
               + getLogMethod
               + "getDataExport: soeben abgeholte und ausgelesener "
               + doctype.toUpperCase()
               + "-Auszug (text): \n====================== BEGIN RAW DATA ======================\n"
               + doctext
               + "\n======================= END RAW DATA =======================\n"
         );
         return doctext;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkWebDriverResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static WebDriver fillDateRangeSearchFields(
      WebDriver seleniumWebDriver,
      String logIdent,
      String longName,
      String logo,
      String fromDate,
      String toDate,
      String fromDateInputPath,
      String toDateInputPath,
      String searchButtonPath,
      boolean closeSelector,
      String loaderCatchstring,
      String loaderExclustions,
      String loaderPath,
      String loadingText
   ) throws Exception {
      logIdent = logIdent + "[SeleniumUtils] ";
      String getLogMethod = "[fillDateRangeSearchFields] ";
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      Logger.trace(logIdent + getLogMethod + "Funktion 'StringCharUtils.fillDateRangeSearchFields' wurde aufgerufen...");

      try {
         Logger.debug(logIdent + getLogMethod + "fromDate: " + fromDate);

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundenes Von-Datum Feld: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(fromDateInputPath)))
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            throw new Exception("Von-Datum Feld wurde nicht gefunden.  xPathExpression " + fromDateInputPath + " ergab kein Ergebnis");
         }

         Boolean staleElement = true;

         while (staleElement) {
            try {
               WebElement fromDateInput = seleniumWebDriver.findElement(By.xpath(fromDateInputPath));
               scrollElementInMiddleOfScreen(seleniumWebDriver, fromDateInputPath);
               fromDateInput.click();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(200L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement fromDateInput = seleniumWebDriver.findElement(By.xpath(fromDateInputPath));
               fromDateInput.clear();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(100L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            } catch (InvalidElementStateException i) {
               staleElement = false;
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement fromDateInput = seleniumWebDriver.findElement(By.xpath(fromDateInputPath));
               new Actions(seleniumWebDriver)
                  .click(fromDateInput)
                  .sendKeys(new CharSequence[]{Keys.CLEAR})
                  .sendKeys(new CharSequence[]{Keys.END})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .perform();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(200L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement fromDateInput = seleniumWebDriver.findElement(By.xpath(fromDateInputPath));
               fromDateInput.sendKeys(new CharSequence[]{fromDate});
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(100L);
               if (closeSelector) {
                  new Actions(seleniumWebDriver).sendKeys(new CharSequence[]{Keys.ESCAPE}).perform();
               }

               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         waitForJSandJQueryToLoad(seleniumWebDriver);
         Thread.sleep(500L);
         Logger.debug(logIdent + getLogMethod + "toDate: " + toDate);

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundenes Bis-Datum Feld: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(toDateInputPath)))
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            throw new Exception("Bis-Datum Feld wurde nicht gefunden.  xPathExpression " + toDateInputPath + " ergab kein Ergebnis");
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement toDateInput = seleniumWebDriver.findElement(By.xpath(toDateInputPath));
               toDateInput.click();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(200L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement toDateInput = seleniumWebDriver.findElement(By.xpath(toDateInputPath));
               toDateInput.clear();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(100L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
            } catch (InvalidElementStateException i) {
               staleElement = false;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement toDateInput = seleniumWebDriver.findElement(By.xpath(toDateInputPath));
               new Actions(seleniumWebDriver)
                  .click(toDateInput)
                  .pause(200L)
                  .sendKeys(new CharSequence[]{Keys.CLEAR})
                  .sendKeys(new CharSequence[]{Keys.END})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .perform();
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(100L);
               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         staleElement = true;

         while (staleElement) {
            try {
               WebElement toDateInput = seleniumWebDriver.findElement(By.xpath(toDateInputPath));
               toDateInput.sendKeys(new CharSequence[]{toDate});
               waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(100L);
               if (closeSelector) {
                  new Actions(seleniumWebDriver).sendKeys(new CharSequence[]{Keys.ESCAPE}).perform();
               }

               staleElement = false;
            } catch (StaleElementReferenceException e) {
               staleElement = true;
               Logger.debug(logIdent + getLogMethod + "Wait for staleElement: StaleElementReferenceException");
            }
         }

         waitForJSandJQueryToLoad(seleniumWebDriver);
         Thread.sleep(500L);
      } catch (Exception error) {
         throw new Exception(
            "Fehler beim Setzen der Formular-Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
               + ExceptionUtils.getStackTrace(error)
         );
      }

      scrollElementInMiddleOfScreen(seleniumWebDriver, searchButtonPath);

      try {
         seleniumWebDriver.findElement(By.xpath(searchButtonPath)).click();
         waitForJSandJQueryToLoad(seleniumWebDriver);
      } catch (Exception error) {
         throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
      }

      Thread.sleep(2000L);
      return seleniumWebDriver;
   }

   private static final int MAX_STALE_RETRIES = 10;

   public static void scrollElementInMiddleOfScreen(WebDriver seleniumWebDriver, String elementPath) throws InterruptedException {
      WebElement element = seleniumWebDriver.findElement(By.xpath(elementPath));
      JavascriptExecutor javaScriptExector = (JavascriptExecutor)seleniumWebDriver;
      // Fork 1.0.5: aus Nightly 0.9.83 übernommen – auf StaleElementReferenceException reagieren (hier zusätzlich begrenzt)
      int startY = 0;
      int startYj = 0;

      for (int attempt = 0; attempt < MAX_STALE_RETRIES; attempt++) {
         try {
            startY = element.getLocation().getY();
            System.out.print("element [" + elementPath + "] Start Y-Postion from Selenium: " + startY + "\n");
            startYj = Integer.valueOf(
               String.valueOf(javaScriptExector.executeScript("return arguments[0].getBoundingClientRect().top;", new Object[]{element})).split("\\.")[0]
            );
            System.out.print("element [" + elementPath + "] Start Y-Postion from JavaScript: " + startYj + "\n");
            break;
         } catch (StaleElementReferenceException staleError) {
            try {
               System.out.print("... reagiere auf {StaleElementReferenceException} element '" + elementPath + "'...");
               element = seleniumWebDriver.findElement(By.xpath(elementPath));
            } catch (NoSuchElementException notFound) {
               System.out.print("{StaleElementReferenceException} element '" + elementPath + "' nicht mehr gefunden. Es folgt der Abbruch");
               break;
            }
         }
      }

      int currentY = 0;
      int currentYj = 0;
      int round = 0;

      do {
         javaScriptExector = (JavascriptExecutor)seleniumWebDriver;
         element = seleniumWebDriver.findElement(By.xpath(elementPath));
         javaScriptExector.executeScript(
            "arguments[0].scrollIntoView({\n            behavior: 'auto',\n            block: 'center',\n            inline: 'center'\n        });",
            new Object[]{element}
         );
         waitForJSandJQueryToLoad(seleniumWebDriver);
         Thread.sleep(500L);

         for (int attempt = 0; attempt < MAX_STALE_RETRIES; attempt++) {
            element = seleniumWebDriver.findElement(By.xpath(elementPath));

            try {
               currentY = element.getLocation().getY();
               System.out.print("element [" + elementPath + "] current Y-Postion from Selenium: " + currentY + "\n");
               currentYj = Integer.valueOf(
                  String.valueOf(javaScriptExector.executeScript("return arguments[0].getBoundingClientRect().top;", new Object[]{element})).split("\\.")[0]
               );
               System.out.print("element [" + elementPath + "] current Y-Postion from JavaScript: " + currentYj + "\n");
               break;
            } catch (StaleElementReferenceException staleError) {
               System.out.print("Wait for staleElement: StaleElementReferenceException");
            }
         }

         if (startY == currentY && startY != currentYj && startYj != currentYj) {
            currentY = currentYj;
            System.out.print("current corrected Y-Postion of element  [" + elementPath + "]: " + currentY + "\n");
         }
      } while (++round < 3 && currentY == startY);
   }

   public static void checkAndCloseInfoMessage(
      WebDriver seleniumWebDriver,
      String logident,
      String longName,
      String loginUrl,
      String logoPath,
      String detectPath,
      String messagePath,
      String closePath,
      String lOADER_CATCHSTRING,
      String lOADER_EXCLUSIONS,
      String lOADER_PATH,
      String lOADER_TEXT
   ) throws Exception {
      boolean isSelfException = false;
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));

      try {
         boolean hasAbortButton = false;

         do {
            Logger.info(logident + "Prüfen ob etwas bestätigt werden muss...");
            wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPath)));
            Logger.debug(logident + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
            String formWarnText = "";

            for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath))) {
               String headlinetext = headline.getText();
               formWarnText = formWarnText + StringCharUtils.formMessageText(logident, headlinetext) + " ";
            }

            Logger.debug(logident + "warnText: " + formWarnText);
            WebDialogs.warn(
               "Meldung der "
                  + longName
                  + ":\n\n\n"
                  + formWarnText.trim()
                  + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                  + loginUrl
                  + "\nan und bestätigen Sie diese Meldung(en).",
               logoPath
            );
            Logger.debug(logident + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

            try {
               wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closePath)));
            } catch (TimeoutException | NoSuchElementException notAborterr) {
               hasAbortButton = false;
               isSelfException = true;
               throw new Exception("Im Onlinebanking muss auf folgende Meldung reagiert werden: " + formWarnText.trim());
            }

            hasAbortButton = true;
            Logger.warn(logident + "Meldung(en) der Bank: " + formWarnText);
            WebProgressMonitor.log("Meldung(en) der Bank: " + formWarnText);

            try {
               clickElementHandleErrors(
                  seleniumWebDriver, "abortButton", closePath, lOADER_CATCHSTRING, lOADER_EXCLUSIONS, lOADER_PATH, lOADER_TEXT, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         } while (hasAbortButton);
      } catch (TimeoutException | NoSuchElementException notFounderr) {
         Logger.info(logident + "Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         throw new Exception("Meldung anzeigen fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
