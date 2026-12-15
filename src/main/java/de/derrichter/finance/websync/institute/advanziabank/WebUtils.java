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
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static final boolean LOCAL_TRANSACTIONS_READ_TEST = false;
   static final String LOCAL_TEST_DOWNLOAD_CURRENT_PATH = "/Users/derRichter/Desktop/Kontoauszug_current.pdf";
   static final String LOACAL_TEST_DOWNLOAD_ARCHIV_PATH = "/Users/derRichter/Desktop/Kontoauszug_archiv.pdf";
   static final String COOKIE_DETECT_PATH = "#usercentrics-root,#focus-lock-id";
   static final String COOKIE_ACCEPT_PATH = "button[data-testid='uc-accept-all-button']";
   static final String LOADER_CATCHSTRING = "DummyCatchString";
   static final String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static final String LOADER_PATH = "//div[@id='loader' and not(contains(@style,'display: none;'))]";
   static final String LOADER_TEXT = "Anfrage wird bearbeitet";
   protected static final String[] xpathSearchString = new String[1];
   protected static final String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = ".//div[contains(@class,'alert-content') and not(ancestor::div[contains(@style,'display:none')]) and not(ancestor::div[@hidden]) and not(ancestor::div[contains(@style,'display: none')])]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Sie sind bereits registriert";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String bankArt
   ) throws Exception {
      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            getLogIdent(bankArt),
            getLongName(bankArt),
            getLogoPath(bankArt),
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static WebDriver checkTANRequest(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkTANRequest] ";
      String tanArt = "Auswahl";
      String selectFormPath = "//form[contains(@id,'device-list-form')]";
      String selectMenuPath = "//div[contains(@id,'device-dropdown-button')]";
      String optionPath = "//a[contains(.,'SMS')]";
      String confirmPath = "//button[@id='nextButton']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(selectFormPath)));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "selectMenu",
                  selectMenuPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "selectOption",
                  optionPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "sendConfirm",
                  confirmPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(
                  pageAfterLoginResponse, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Auswahl gestartet ... untersuche Verfahrens-Abfrage ...");
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static WebDriver checkForMTAN(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForMTAN] ";
      String tanArt = "mobileTAN";
      String detectTANformPath = "//form[contains(@id,'otp-login')]";
      String secTextPath = "//label[contains(@class,'otp-info')]";
      String tanInputPath = "//input[contains(@id,'otp-input-1')]";
      String submitTanPath = "//button[contains(@id,'login')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "tanForm: " + tanForm);
            Logger.info("[WebSync:Advanzia] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-advanziabank.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Advanzia] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:Advanzia] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               SeleniumUtils.waitForPageLoading(
                  seleniumWebDriver, "//div[@id='loader' and not(contains(@style,'display: none;'))]", "Anfrage wird bearbeitet", true
               );

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitTan",
                     submitTanPath,
                     "DummyCatchString",
                     "DummyExclutionCatchString",
                     "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                     "Anfrage wird bearbeitet",
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               String pageAfterTanResponse = seleniumWebDriver.getPageSource();

               try {
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//*[contains(.,'Bitte versuchen Sie es erneut')]"));
                  Logger.debug("[WebSync:Advanzia] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn(
                     "Fehlermeldung der Advanzia Bank S.A.:\n\n\nDie eingegebene " + tanArt + " ist falsch.\nBitte versuchen Sie es erneut.",
                     "institutlogo-advanziabank.png"
                  );
                  retryInput = true;
               } catch (TimeoutException | NoSuchElementException wrongTAN) {
                  retryInput = false;

                  try {
                     checkSeleniumResponseHasError(
                        pageAfterTanResponse, seleniumWebDriver, bankArt
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            } while (retryInput);
         } catch (TimeoutException noTANauth) {
            Logger.debug(
               "[WebSync:Advanzia] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
            );
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String getShortName(String bankArt) throws Exception {
      String shortName = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            shortName = "Advanzia";
         } else if (bankArt.equals("Tagesgeld")) {
            shortName = "Advanzia";
         } else if (bankArt.equals("free.at")) {
            shortName = "free.at";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            shortName = "gebührenfrei.de";
         }

         return shortName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'shortName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLongName(String bankArt) throws Exception {
      String longName = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            longName = "Advanzia Bank S.A.";
         } else if (bankArt.equals("Tagesgeld")) {
            longName = "Advanzia Bank S.A.";
         } else if (bankArt.equals("free.at")) {
            longName = "free.at (Advanzia Bank)";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            longName = "gebührenfrei.de (Advanzia Bank)";
         }

         return longName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'longName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogIdent(String bankArt) throws Exception {
      String logIdent = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            logIdent = "[WebSync:Advanzia] ";
         } else if (bankArt.equals("Tagesgeld")) {
            logIdent = "[WebSync:Advanzia] ";
         } else if (bankArt.equals("free.at")) {
            logIdent = "[WebSync:free.at] ";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logIdent = "[WebSync:gebührenfrei.de] ";
         }

         return logIdent;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logIdent' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogoPath(String bankArt) throws Exception {
      String logoPath = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            logoPath = "institutlogo-advanziabank.png";
         } else if (bankArt.equals("Tagesgeld")) {
            logoPath = "institutlogo-advanziabank.png";
         } else if (bankArt.equals("free.at")) {
            logoPath = "institutlogo-free.png";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logoPath = "institutlogo-gebuehrenfrei.png";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logoPath' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLoginURL(String bankArt) throws Exception {
      String loginURL = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            loginURL = "https://mein.advanzia.com/b2b/de/";
         } else if (bankArt.equals("Tagesgeld")) {
            loginURL = "https://mein.advanziakonto.com";
         } else if (bankArt.equals("free.at")) {
            loginURL = "https://mein.free.at/b2c/de-AT/";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            loginURL = "https://mein.gebuhrenfrei.com/b2c/de/";
         }

         return loginURL;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'loginURL' fehlerhaft: " + logerror.getMessage());
      }
   }
}
