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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String LOADER_CATCHSTRING = "c-spinner";
   static String LOADER_EXCLUSIONS = "DummyLoaderExclution";
   static String LOADER_PATH = "//*[@class='c-spinner']";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[1];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//p[@class='c-error-message']";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "die von Ihnen eingegebenen Suchkriterien konnte keine Transaktion gefunden werden";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String blz
   ) throws Exception {
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      if (responsePageAsString.contains("Wir arbeiten für Sie")
         && responsePageAsString.contains("Zurzeit steht Ihnen das Online-Banking leider nicht zur Verf")) {
         String formWarnText = StringCharUtils.formMessageText(
            getLogIdent(blz), seleniumWebDriver.findElement(By.xpath("//div[@id='maintenance-message']")).getText()
         );
         Logger.debug(getLogIdent(blz) + getLogMethod + "errorText: " + formWarnText);
         WebDialogs.warn("Meldung der " + getLongName(blz) + ":\n\n\n" + formWarnText, getLogoPath(blz));
         throw new Exception("Webseite ist im Moment nicht verfügbar, vermutlich aufgrund von Wartungsarbeiten. Meldung der Bank wurde angezeigt");
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            getLogIdent(blz),
            getLongName(blz),
            getLogoPath(blz),
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static String getShortName(String blz) throws Exception {
      String shortName = null;

      try {
         if (blz.equals("DEMOMODE")) {
            shortName = "VWBank_DEMO";
         } else if (blz.equals("27020001")) {
            shortName = "AudiBank";
         } else if (blz.equals("27020800")) {
            shortName = "SeatBank";
         } else if (blz.equals("27020003")) {
            shortName = "SkodaBank";
         } else {
            if (!blz.equals("27020000")) {
               throw new Exception("Unbekannte BLZ angegeben");
            }

            shortName = "VWBank";
         }

         return shortName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'shortName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLongName(String blz) throws Exception {
      String longName = null;

      try {
         if (blz.equals("DEMOMODE")) {
            longName = "Volkswagen Finacial DEMO";
         } else if (blz.equals("27020001")) {
            longName = "Audi Bank";
         } else if (blz.equals("27020800")) {
            longName = "Seat Bank";
         } else if (blz.equals("27020003")) {
            longName = "Skoda Bank";
         } else {
            if (!blz.equals("27020000")) {
               throw new Exception("Unbekannte BLZ angegeben");
            }

            longName = "Volkswagen Bank";
         }

         return longName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'longName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogIdent(String blz) throws Exception {
      String logIdent = null;

      try {
         if (blz.equals("DEMOMODE")) {
            logIdent = "[WebSync:VWBank DEMO] ";
         } else if (blz.equals("27020001")) {
            logIdent = "[WebSync:AudiBank] ";
         } else if (blz.equals("27020800")) {
            logIdent = "[WebSync:SeatBank] ";
         } else if (blz.equals("27020003")) {
            logIdent = "[WebSync:SkodaBank] ";
         } else {
            if (!blz.equals("27020000")) {
               throw new Exception("Unbekannte BLZ angegeben");
            }

            logIdent = "[WebSync:VWBank] ";
         }

         return logIdent;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logIdent' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogoPath(String blz) throws Exception {
      String logoPath = null;

      try {
         if (blz.equals("DEMOMODE")) {
            logoPath = "institutlogo-volkswagenbank.png";
         } else if (blz.equals("27020001")) {
            logoPath = "institutlogo-audibank.png";
         } else if (blz.equals("27020800")) {
            logoPath = "institutlogo-seatbank.png";
         } else if (blz.equals("27020003")) {
            logoPath = "institutlogo-skodabank.png";
         } else {
            if (!blz.equals("27020000")) {
               throw new Exception("Unbekannte BLZ angegeben");
            }

            logoPath = "institutlogo-volkswagenbank.png";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logoPath' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static boolean PushTan(
      WebDriver seleniumWebDriver, String blz
   ) throws Exception {
      String getLogMethod = "[WebLogin-2FA] ";
      boolean isSelfException = false;
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      String tanArt = "pushTAN";
      String pushTanFormPath = "//*[contains(.,'Bestätigung mit pushTAN')]";
      String getTanPath = "//button[@id='submit_button']";

      try {
         try {
            Logger.debug(getLogIdent(blz) + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");
            Logger.debug(
               getLogIdent(blz)
                  + getLogMethod
                  + "Gefundene Abfrage mit xPathExpression des "
                  + tanArt
                  + "-Verfahren: "
                  + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(pushTanFormPath)))
            );
            Logger.debug(getLogIdent(blz) + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "callTAN", getTanPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            WebElement waiterCheck = null;
            WebProgressMonitor.log("Warte auf PushTan Freigabe ...");
            int tanRounds = 0;
            Thread.sleep(3000L);
            boolean waitPushTan = true;

            do {
               try {
                  waiterCheck = seleniumWebDriver.findElement(By.xpath(pushTanFormPath));
               } catch (TimeoutException | NoSuchElementException noBestSign) {
                  waitPushTan = false;
               }

               if (waitPushTan) {
                  Logger.info(getLogIdent(blz) + getLogMethod + "Warte weiter auf PushTan Freigabe (weitere 3 Sekunden) ...");
                  Thread.sleep(3000L);
                  tanRounds++;
               }

               if (tanRounds >= 79) {
                  isSelfException = true;
                  throw new Exception("PushTan Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf PushTan Freigabe abgebrochen");
               }
            } while (waitPushTan);

            return true;
         } catch (TimeoutException | NoSuchElementException noSecondSec) {
            Logger.debug(
               getLogIdent(blz)
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                  + noSecondSec.getMessage()
            );
            return false;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         isSelfException = true;
         throw new Exception("Warten auf PushTan Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static boolean PhotoTan(
      WebDriver seleniumWebDriver, String blz
   ) throws Exception {
      String getLogMethod = "[WebLogin-2FA] ";
      boolean isSelfException = false;
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      String tanArt = "photoTAN";
      String detectTANformPath = "//*[contains(.,'Bitte scannen Sie die photoTAN')]";
      String secTextPath = "(//div[@class='u-mt-xsmall'])[last()]";
      String tanInputPath = "//input[@id='photo-tan']";
      String submitTanPath = "//button[@id='submit_button']";
      String imageToScanPath = "//img[@id='photo-tan-cronto-image']";

      try {
         Logger.debug(getLogIdent(blz) + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            Logger.debug(
               getLogIdent(blz)
                  + getLogMethod
                  + "Gefundene Abfrage mit xPathExpression des "
                  + tanArt
                  + "-Verfahren: "
                  + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
            );
            Logger.debug(getLogIdent(blz) + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(imageToScanPath)));
            String base64ImageData = seleniumWebDriver.findElement(By.xpath(imageToScanPath)).getAttribute("src").trim();
            Logger.trace(getLogIdent(blz) + getLogMethod + "base64ImageData: " + base64ImageData);
            InputStream streamImage = StringCharUtils.base64ImagetoInputStream(base64ImageData);
            Logger.trace(getLogIdent(blz) + getLogMethod + "streamImage (InputStream): " + streamImage);
            String userTanInput = null;

            try {
               userTanInput = WebDialogs.askImageTAN(tanArt, streamImage, secText, getLogoPath(blz));
            } catch (Exception error) {
               isSelfException = true;
               if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString()) && error.toString().contains("OperationCanceledException")) {
                  throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
               }

               Logger.error(getLogIdent(blz) + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
               throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
            }

            WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
            Logger.debug(getLogIdent(blz) + getLogMethod + "tanInput: " + tanInput);
            tanInput.click();
            tanInput.sendKeys(new CharSequence[]{userTanInput});

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "submitTAN", submitTanPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver, blz);
               return true;
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (TimeoutException | NoSuchElementException noSecondSec) {
            Logger.debug(
               getLogIdent(blz)
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                  + noSecondSec.getMessage()
            );
            return false;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(getLogIdent(blz) + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   // Fork 1.0.8: Zwischenseite „Kreditkarte aktivieren“ nach dem Login (Issue #5).
   // Klickt nur „SPÄTER“ (Aktivierung überspringen), niemals „AKTIVIEREN“. Liefert true, wenn die Seite übersprungen wurde.
   static final String KARTE_AKTIVIEREN_PATH = "//*[contains(text(),'Kreditkarte aktivieren')]";
   static final String KARTE_SPAETER_PATH =
      "(//button[contains(translate(normalize-space(.),'SPÄTER','später'),'später')] | //a[contains(translate(normalize-space(.),'SPÄTER','später'),'später')])[1]";

   static boolean ueberspringeKreditkartenAktivierung(WebDriver seleniumWebDriver, String blz) throws Exception {
      String getLogMethod = "[ueberspringeKreditkartenAktivierung] ";
      if (seleniumWebDriver.findElements(By.xpath(KARTE_AKTIVIEREN_PATH)).isEmpty()) {
         return false;
      }

      if (seleniumWebDriver.findElements(By.xpath(KARTE_SPAETER_PATH)).isEmpty()) {
         throw new Exception(
            "Die Bank zeigt die Seite 'Kreditkarte aktivieren' ohne Knopf 'Später'. Bitte im Online-Banking unter "
               + InstitutOptions_VolkswagenBank.LOGIN_URL
               + " die Seite bestätigen bzw. überspringen und den Abruf wiederholen."
         );
      }

      Logger.info(getLogIdent(blz) + getLogMethod + "Zwischenseite 'Kreditkarte aktivieren' erkannt, überspringe mit 'Später' ...");
      WebProgressMonitor.log("Zwischenseite 'Kreditkarte aktivieren' wird mit 'Später' übersprungen (die Aktivierung bleibt Ihnen überlassen) ...");
      SeleniumUtils.clickElementHandleErrors(
         seleniumWebDriver, "kreditkarteSpaeter", KARTE_SPAETER_PATH, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
      );
      SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, "", true);
      return true;
   }

   // Fork 1.0.17: Abrufzeitraum setzen (Issue #27). Das Feld hat eine Eingabemaske und übernimmt nach jeder Änderung nur
   // Werte, die schon „bis“ enthalten. Einzeln getippte Zeichen verwirft die Seite deshalb sofort wieder; der Zeitraum muss
   // in einem Stück ankommen. Das Verlassen des Feldes (focusout) startet die Suche.
   static final String ZEITRAUM_SKRIPT = """
      var feld = arguments[0];
      feld.focus();
      feld.select();
      Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(feld, arguments[1]);
      feld.dispatchEvent(new InputEvent('input', {bubbles: true, inputType: 'insertFromPaste', data: arguments[1]}));
      var verlassen = false;
      feld.addEventListener('focusout', function () { verlassen = true; }, {once: true});
      feld.blur();
      if (!verlassen) {
         feld.dispatchEvent(new FocusEvent('focusout', {bubbles: true}));
      }
      """;
   private static final Pattern FRUEHESTES_DATUM = Pattern.compile("vor dem (\\d{2}\\.\\d{2}\\.\\d{4})");

   /**
    * Fork 1.0.17: Trägt den Abrufzeitraum ein und prüft, ob die Seite ihn übernommen hat. Reicht er weiter zurück, als die
    * Bank Umsätze anbietet (Kreditkarten 12 Monate), gilt das früheste Datum aus der Meldung der Bank (Issue #27).
    *
    * @return das tatsächlich eingetragene Anfangsdatum
    * @throws Exception wenn die Seite den Zeitraum nicht übernimmt; sonst würde unbemerkt nur ihr Vorgabezeitraum abgerufen
    */
   static String setzeZeitraum(WebDriver seleniumWebDriver, String blz, String feldPath, String von, String bis) throws Exception {
      String meldung = trageZeitraumEin(seleniumWebDriver, feldPath, von + " bis " + bis);
      Matcher fruehestes = FRUEHESTES_DATUM.matcher(meldung);
      if (fruehestes.find()) {
         von = fruehestes.group(1);
         Logger.info(getLogIdent(blz) + "Die Bank bietet Umsätze erst ab dem " + von + " an, Abrufzeitraum angepasst");
         meldung = trageZeitraumEin(seleniumWebDriver, feldPath, von + " bis " + bis);
      }

      if (!meldung.isEmpty()) {
         throw new Exception("Die Bank hat den Abrufzeitraum " + von + " bis " + bis + " nicht übernommen: " + meldung);
      }

      return von;
   }

   /** Fork 1.0.17: Liefert die Meldung der Seite zum eingetragenen Zeitraum, leer wenn sie ihn übernommen hat. */
   private static String trageZeitraumEin(WebDriver seleniumWebDriver, String feldPath, String zeitraum) {
      ((JavascriptExecutor)seleniumWebDriver).executeScript(ZEITRAUM_SKRIPT, seleniumWebDriver.findElement(By.xpath(feldPath)), zeitraum);
      List<WebElement> fehler = seleniumWebDriver.findElements(By.xpath(feldPath + "/ancestor::li//*[@id='range-error']"));
      String meldung = fehler.isEmpty() ? "" : String.valueOf(fehler.get(0).getDomProperty("textContent")).trim();
      String wert = seleniumWebDriver.findElement(By.xpath(feldPath)).getDomProperty("value");
      if (meldung.isEmpty() && !zeitraum.equals(wert)) {
         return "im Feld steht '" + wert + "'";
      }

      return meldung;
   }
}
