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
package de.derrichter.finance.websync.institute.americanexpress;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String creditCardNr,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      boolean isSelfException = false;

      try {
         WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
         acceptCookies.click();
      } catch (Exception ignored) {
      }

      Double amount = Double.NaN;
      String amexType = "default";
      String typedCardSearchPath = "";
      String noFeedbackButtonPath = "//button[contains(.,'No, Thanks') or contains(.,'Nein, danke')]";
      String closeAxpOfferPath = "//div[@data-module-name='axp-dynamic-offer']//a[contains(@class,'close')]";
      String accountInfo = "";

      try {
         String cookieDetectPath = "//div[@id='consentContainer' and not(contains(@style,'display: none;'))]";
         String cookieAcceptPath = "//input[@id='sprite-AcceptButton_DE']";
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:AMEX] ",
            "American Express",
            "institutlogo-americanexpress.png",
            cookieDetectPath,
            cookieAcceptPath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            String messagePath = "//*[contains(@data-module-name,'axp-marketing-offer') or contains(@data-module-name,'axp-dynamic-offer')]";
            boolean hasAbortButton = false;

            do {
               Logger.info("[WebSync:AMEX] Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(messagePath)));
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "Zwischenseite oder PopUp mit Bank-Meldung erkannt die bestätigt werden muss...");

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "closeButton",
                     messagePath + "//*[contains(@class,'close')]",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     seleniumWebDriver.getPageSource(), seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } while (hasAbortButton);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info("[WebSync:AMEX] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         String cardsOverview = "//button[contains(@class,'accountSwitcher')]";
         Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardsOverview: " + cardsOverview);

         try {
            wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardsOverview)));
            WebElement cardsOverviewLink = seleniumWebDriver.findElement(By.xpath(cardsOverview));
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "cardsOverviewLink: " + cardsOverviewLink);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "cardsOverviewLink",
                  cardsOverview,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         } catch (TimeoutException | NoSuchElementException openTransPage) {
            isSelfException = true;
            String cardOverviewXML = seleniumWebDriver.getPageSource();
            Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardOverviewXML (Seite): \n" + cardOverviewXML);
            throw new Exception(
               "Link von Kartenübersicht kann nicht gefunden werden. Vermutlich unbekannte Meldung auf der Homepage. Bitte im Online-Banking prüfen. Ist dort nichts zu sehen: " + EntwicklerHinweis.TEXT + "\n" // Fork 1.0.24: GitHub statt Forum
                  + ExceptionUtils.getStackTrace(openTransPage)
            );
         }

         try {
            WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
            Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
            noFeedback.click();
         } catch (Exception ignored2) {
         }

         Logger.debug("[WebSync:AMEX] Karten-Endnummer aus den Einstellungen: " + creditCardNr.substring(10));
         Logger.trace("[WebSync:AMEX] Zu suchende Karten-End-Nr. ist: " + creditCardNr.substring(10, 15));

         try {
            WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
            Logger.debug(
               "[WebSync:AMEX] "
                  + getLogMethod
                  + "Gefundene xPathExpression zur gesuchten Karte: "
                  + wait.until(
                     ExpectedConditions.presenceOfElementLocated(
                        By.xpath("//*[contains(@class,'heading-2') and contains(text(),'" + creditCardNr.substring(10, 15) + "')]")
                     )
                  )
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.error(
               "[WebSync:AMEX] " + getLogMethod + "Saldoabruf: Kartenkonto-Regex fehlerhaft: Error:\n" + ExceptionUtils.getStackTrace(notFounderr)
            );
            throw new Exception("Letzte fünf Stellen der Kreditkartennummer auf Seite nicht gefunden! Überprüfen Sie Ihre Angaben.");
         }

         try {
            WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
            Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
            noFeedback.click();
         } catch (Exception ignored3) {
         }

         try {
            WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
            Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Cookie-Law Meldung... ");
            acceptCookies.click();
         } catch (Exception ignored4) {
         }

         Logger.info("[WebSync:AMEX] " + getLogMethod + "Kartenart finden: Karten aufrufen ...");
         String cardLinkPathMain = "(//*[contains(@class,'heading-2') and contains(text(),'" + creditCardNr.substring(10, 15) + "')])";
         String cardLinkPath = cardLinkPathMain + "[1]";
         if (creditCardNr.endsWith("-2")) {
            cardLinkPath = cardLinkPathMain + "[3]";
         } else if (creditCardNr.endsWith("-3")) {
            cardLinkPath = cardLinkPathMain + "[5]";
         }

         Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardLinkPath: ...[+0]: " + cardLinkPath);

         try {
            WebElement cardLink = seleniumWebDriver.findElement(By.xpath(cardLinkPath));
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "cardLink: " + cardLink);
            String amexTypeText = cardLink.getText();
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "amexTypeText: " + amexTypeText);
            if (amexTypeText.contains("Blue")) {
               amexType = "Blue";
               typedCardSearchPath = "contains(.,'Blue')";
            } else if (!amexTypeText.contains("Blue")
               && !amexTypeText.contains("Gold")
               && !amexTypeText.contains("Platinum")
               && !amexTypeText.contains("Business")
               && !amexTypeText.contains("Corporate")
               && !amexTypeText.contains("PAYBACK")) {
               amexType = "Private";
               typedCardSearchPath = "not(contains(.,'Blue')) and not(contains(.,'Gold')) and not(contains(.,'Platinum')) and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("Gold") && !amexTypeText.contains("Business") && !amexTypeText.contains("Corporate")) {
               amexType = "PrivateGold";
               typedCardSearchPath = "contains(.,'Gold') and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("Platinum") && !amexTypeText.contains("Business") && !amexTypeText.contains("Corporate")) {
               amexType = "PrivatePlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("PAYBACK")) {
               amexType = "PAYBACK";
               typedCardSearchPath = "contains(.,'PAYBACK')";
            } else if (!amexTypeText.contains("Gold") && !amexTypeText.contains("Platinum") && amexTypeText.contains("Business")) {
               amexType = "Business";
               typedCardSearchPath = "not(contains(.,'Blue')) and not(contains(.,'Gold')) and not(contains(.,'Platinum')) and contains(.,'Business')";
            } else if (amexTypeText.contains("Gold") && amexTypeText.contains("Business")) {
               amexType = "BusinessGold";
               typedCardSearchPath = "contains(.,'Gold') and contains(.,'Business')";
            } else if (amexTypeText.contains("Platinum") && amexTypeText.contains("Business")) {
               amexType = "BusinessPlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and contains(.,'Business')";
            } else if (!amexTypeText.contains("Gold") && !amexTypeText.contains("Platinum") && amexTypeText.contains("Corporate")) {
               amexType = "Corporate";
               typedCardSearchPath = "not(contains(.,'Gold')) and not(contains(.,'Platinum')) and contains(.,'Corporate')";
            } else if (amexTypeText.contains("Gold") && amexTypeText.contains("Corporate")) {
               amexType = "CorporateGold";
               typedCardSearchPath = "contains(.,'Gold') and contains(.,'Corporate')";
            } else if (amexTypeText.contains("Platinum") && amexTypeText.contains("Corporate")) {
               amexType = "CorporatePlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and contains(.,'Corporate')";
            }

            Logger.debug("[WebSync:AMEX] " + getLogMethod + "amexType nach Analyse: " + amexType);
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "typeSearchPath nach Analyse: " + typedCardSearchPath);

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored5) {
            }

            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardLinkPath)));
            boolean needRetry = false;

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "cardLink",
                  cardLinkPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (ElementNotInteractableException notClickable) {
               cardLinkPath = cardLinkPathMain + "[2]";
               if (creditCardNr.endsWith("-2")) {
                  cardLinkPath = cardLinkPathMain + "[4]";
               } else if (creditCardNr.endsWith("-3")) {
                  cardLinkPath = cardLinkPathMain + "[6]";
               }

               Logger.debug(
                  "[WebSync:AMEX] " + getLogMethod + "current cardLinkPath return ElementNotInteractableException: new cardLinkPath: ...[+1]: " + cardLinkPath
               );
               needRetry = true;
            } catch (Exception error) {
               if (!error.getMessage().contains("QSIWebResponsive")) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "noFeedbackButton",
                     noFeedbackButtonPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception ignored6) {
               }

               try {
                  WebElement closeApxOffer = seleniumWebDriver.findElement(By.xpath(closeAxpOfferPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Amex Offer Meldung... ");
                  closeApxOffer.click();
               } catch (Exception ignored7) {
               }

               needRetry = true;
            }

            if (needRetry) {
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "cardLink",
                     cardLinkPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }
            }

            Logger.info("[WebSync:AMEX] " + getLogMethod + "Punktestand auslesen...");

            try {
               String text2 = seleniumWebDriver.findElement(By.xpath("(//div[contains(@class,'loyalty-tile-title')])[1]")).getText();
               accountInfo = text2
                  + ": "
                  + seleniumWebDriver.findElement(By.xpath("(//div[contains(@class,'loyalty-tile-title')]//following::div)[1]")).getText();
               Logger.debug("[WebSync:AMEX] accountInfo: " + accountInfo);
            } catch (Exception error) {
               accountInfo = "Auslesen des Punktestands fehlerhaft!";
            }

            try {
               WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Cookie-Law Meldung... ");
               acceptCookies.click();
            } catch (Exception ignored8) {
            }

            Logger.info(
               "[WebSync:AMEX] "
                  + getLogMethod
                  + "Rechnungsseite aufrufen ... (GET "
                  + "https://global.americanexpress.com/activity?inav=de_myca_pc_statement_transactions"
                  + ")"
            );

            try {
               seleniumWebDriver.get("https://global.americanexpress.com/activity?inav=de_myca_pc_statement_transactions");
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.debug("[WebSync:AMEX] " + getLogMethod + "Page title befor Login is: " + seleniumWebDriver.getTitle());
            String pageBillXML = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(pageBillXML, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored9) {
            }

            try {
               WebElement closeApxOffer = seleniumWebDriver.findElement(By.xpath(closeAxpOfferPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Amex Offer Meldung... ");
               closeApxOffer.click();
            } catch (Exception ignored10) {
            }

            try {
               WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Cookie-Law Meldung... ");
               acceptCookies.click();
            } catch (Exception ignored11) {
            }

            cardsOverview = "//button[contains(@class,'accountSwitcher')]";
            Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardsOverview: " + cardsOverview);

            try {
               wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardsOverview)));
               WebElement cardsOverviewLink = seleniumWebDriver.findElement(By.xpath(cardsOverview));
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "cardsOverviewLink: " + cardsOverviewLink);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "cardsOverviewLink",
                     cardsOverview,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }
            } catch (TimeoutException | NoSuchElementException openTransPage) {
               isSelfException = true;
               String cardOverviewXML = seleniumWebDriver.getPageSource();
               Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardOverviewXML (Seite): \n" + cardOverviewXML);
               throw new Exception(
                  "Link von Kartenübersicht kann nicht gefunden werden. Vermutlich unbekannte Meldung auf der Homepage. Bitte im Online-Banking prüfen. Ist dort nichts zu sehen: " + EntwicklerHinweis.TEXT + "\n" // Fork 1.0.24: GitHub statt Forum
                     + ExceptionUtils.getStackTrace(openTransPage)
               );
            }

            cardLink = seleniumWebDriver.findElement(By.xpath(cardLinkPath));
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "cardLink: " + cardLink);
            amexTypeText = cardLink.getText();
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "amexTypeText: " + amexTypeText);
            if (amexTypeText.contains("Blue")) {
               amexType = "Blue";
               typedCardSearchPath = "contains(.,'Blue')";
            } else if (!amexTypeText.contains("Blue")
               && !amexTypeText.contains("Gold")
               && !amexTypeText.contains("Platinum")
               && !amexTypeText.contains("Business")
               && !amexTypeText.contains("Corporate")
               && !amexTypeText.contains("PAYBACK")) {
               amexType = "Private";
               typedCardSearchPath = "not(contains(.,'Blue')) and not(contains(.,'Gold')) and not(contains(.,'Platinum')) and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("Gold") && !amexTypeText.contains("Business") && !amexTypeText.contains("Corporate")) {
               amexType = "PrivateGold";
               typedCardSearchPath = "contains(.,'Gold') and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("Platinum") && !amexTypeText.contains("Business") && !amexTypeText.contains("Corporate")) {
               amexType = "PrivatePlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and not(contains(.,'Business')) and not(contains(.,'Corporate'))";
            } else if (amexTypeText.contains("PAYBACK")) {
               amexType = "PAYBACK";
               typedCardSearchPath = "contains(.,'PAYBACK')";
            } else if (!amexTypeText.contains("Gold") && !amexTypeText.contains("Platinum") && amexTypeText.contains("Business")) {
               amexType = "Business";
               typedCardSearchPath = "not(contains(.,'Blue')) and not(contains(.,'Gold')) and not(contains(.,'Platinum')) and contains(.,'Business')";
            } else if (amexTypeText.contains("Gold") && amexTypeText.contains("Business")) {
               amexType = "BusinessGold";
               typedCardSearchPath = "contains(.,'Gold') and contains(.,'Business')";
            } else if (amexTypeText.contains("Platinum") && amexTypeText.contains("Business")) {
               amexType = "BusinessPlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and contains(.,'Business')";
            } else if (!amexTypeText.contains("Gold") && !amexTypeText.contains("Platinum") && amexTypeText.contains("Corporate")) {
               amexType = "Corporate";
               typedCardSearchPath = "not(contains(.,'Gold')) and not(contains(.,'Platinum')) and contains(.,'Corporate')";
            } else if (amexTypeText.contains("Gold") && amexTypeText.contains("Corporate")) {
               amexType = "CorporateGold";
               typedCardSearchPath = "contains(.,'Gold') and contains(.,'Corporate')";
            } else if (amexTypeText.contains("Platinum") && amexTypeText.contains("Corporate")) {
               amexType = "CorporatePlatinum";
               typedCardSearchPath = "contains(.,'Platinum') and contains(.,'Corporate')";
            }

            Logger.debug("[WebSync:AMEX] " + getLogMethod + "amexType nach Analyse: " + amexType);
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "typeSearchPath nach Analyse: " + typedCardSearchPath);

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored12) {
            }

            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardLinkPath)));
            needRetry = false;

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "cardLink",
                  cardLinkPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (ElementNotInteractableException notClickable) {
               cardLinkPath = cardLinkPathMain + "[2]";
               if (creditCardNr.endsWith("-2")) {
                  cardLinkPath = cardLinkPathMain + "[4]";
               } else if (creditCardNr.endsWith("-3")) {
                  cardLinkPath = cardLinkPathMain + "[6]";
               }

               Logger.debug(
                  "[WebSync:AMEX] " + getLogMethod + "current cardLinkPath return ElementNotInteractableException: new cardLinkPath: ...[+1]: " + cardLinkPath
               );
               needRetry = true;
            } catch (Exception error) {
               if (!error.getMessage().contains("QSIWebResponsive")) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "noFeedbackButton",
                     noFeedbackButtonPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception ignored13) {
               }

               try {
                  WebElement closeApxOffer = seleniumWebDriver.findElement(By.xpath(closeAxpOfferPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Amex Offer Meldung... ");
                  closeApxOffer.click();
               } catch (Exception ignored14) {
               }

               needRetry = true;
            }

            if (needRetry) {
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "cardLink",
                     cardLinkPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }
            }

            String cardHomePageXML = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(cardHomePageXML, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (TimeoutException | NoSuchElementException openTransPage) {
            isSelfException = true;
            String cardHomePageXML = seleniumWebDriver.getPageSource();
            Logger.trace("[WebSync:AMEX] " + getLogMethod + "cardHomePageXML (Seite): \n" + cardHomePageXML);
            throw new Exception(
               "Link von Hauptseite der Karte kann nicht gefunden werden. Vermutlich unbekannte Meldung auf der Homepage. Bitte im Online-Banking prüfen. Ist dort nichts zu sehen: " + EntwicklerHinweis.TEXT + "\n" // Fork 1.0.24: GitHub statt Forum
                  + ExceptionUtils.getStackTrace(openTransPage)
            );
         }

         String amountPath = "//*[@data-module-name='axp-activity-vitals-total-lg']//div[contains(@class,'heading-5')]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountPath)));
         String amountText = seleniumWebDriver.findElement(By.xpath(amountPath)).getText();
         Logger.debug("[WebSync:AMEX] Card Amount Data: " + amountText);
         if (StringCharUtils.shrinkString(amountText).equals("Nicht verfügbar")) {
            throw new Exception("Saldo im Moment nicht verfügbar");
         }

         Double amount2 = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         amount = amount2 * -1.0;
         Logger.debug("[WebSync:AMEX] " + getLogMethod + "Amount: " + amount);
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         isSelfException = true;
         throw new Exception("Saldo konnte nicht ermittelt werden: " + error.getMessage());
      }

      try {
         WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
         Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
         noFeedback.click();
      } catch (Exception ignored15) {
      }

      try {
         WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
         Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Cookie-Law Meldung... ");
         acceptCookies.click();
      } catch (Exception ignored16) {
      }

      File downloadedFile = null;
      String doctext = null;
      String filetype = "";

      try {
         boolean localTest = false;
         if (!localTest) {

            try {
               WebElement acceptCookies = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'sprite-ContinueButton')]"));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Cookie-Law Meldung... ");
               acceptCookies.click();
            } catch (Exception ignored17) {
            }

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored18) {
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "searchLink",
                  "//a[@href='/activity/search']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               if (error.getMessage().contains("QSIWebResponsive")) {
                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "noFeedbackButton",
                        noFeedbackButtonPath,
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception ignored19) {
                  }
               }

               if (!error.getMessage().contains("QSIWebResponsive") && !error.getMessage().contains("receive the click: <div class=\"pad-0-l-md-down\">")) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "searchLink",
                     "//a[@href='/activity/search']",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error2) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error2));
               }
            }

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored20) {
            }

            String dateNowSimple = null;
            if (StringCharUtils.isNullOrEmptyOrNothing(toDateSimple)) {
               dateNowSimple = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
               toDateSimple = dateNowSimple;
            }

            SimpleDateFormat germanDate = new SimpleDateFormat("dd.MM.yyyy");
            SimpleDateFormat englishDate = new SimpleDateFormat("dd/MM/yyyy");
            Date fromDateConvert = germanDate.parse(fromDateSimple);
            fromDateSimple = englishDate.format(fromDateConvert);
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "fromDateSimple: " + fromDateSimple);
            Date toDateConvert = germanDate.parse(toDateSimple);
            toDateSimple = englishDate.format(toDateConvert);
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "toDateSimple: " + toDateSimple);
            String patternFieldPath = "(//input[@name='searchInput'])[1]";

            try {
               wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(patternFieldPath)));
            } catch (TimeoutException | NoSuchElementException noSearch) {
               isSelfException = true;
               throw new Exception(
                  "Suchfeld '"
                     + patternFieldPath
                     + "'konnte nicht gefunden werden. " + EntwicklerHinweis.TEXT + "\n"
                     + ExceptionUtils.getStackTrace(noSearch)
               );
            }

            WebElement patternField = seleniumWebDriver.findElement(By.xpath(patternFieldPath));
            patternField.click();
            patternField.sendKeys(new CharSequence[]{fromDateSimple});
            if (System.getProperty("os.name").toLowerCase().contains("mac")) {
               patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "a"})});
               patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "c"})});
               patternField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
            } else {
               patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "a"})});
               patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "c"})});
               patternField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
            }

            try {
               try {
                  WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
                  noFeedback.click();
               } catch (Exception ignored21) {
               }

               String startDatePath = "(//input[@id='startDate'])[1]";
               String endDatePath = "(//input[@id='endDate'])[1]";
               WebElement fromDateField = seleniumWebDriver.findElement(By.xpath(startDatePath));
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "fromDateField: " + fromDateField);
               WebElement toDateField = seleniumWebDriver.findElement(By.xpath(endDatePath));
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "toDateField: " + toDateField);

               try {
                  fromDateField.click();
               } catch (Exception error) {
                  if (!error.getMessage().contains("QSIWebResponsive")) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "noFeedbackButton",
                        noFeedbackButtonPath,
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception ignored22) {
                  }

                  try {
                     fromDateField = seleniumWebDriver.findElement(By.xpath(startDatePath));
                     Logger.debug("[WebSync:AMEX] " + getLogMethod + "startDate: " + fromDateField);
                     fromDateField.click();
                  } catch (Exception error2) {
                     if (!error2.getMessage().contains("QSIWebResponsive")) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error2));
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "noFeedbackButton",
                           noFeedbackButtonPath,
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception ignored23) {
                     }

                     try {
                        fromDateField = seleniumWebDriver.findElement(By.xpath(startDatePath));
                        Logger.debug("[WebSync:AMEX] " + getLogMethod + "startDate: " + fromDateField);
                        fromDateField.click();
                     } catch (Exception error3) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error3));
                     }
                  }
               }

               if (System.getProperty("os.name").toLowerCase().contains("mac")) {
                  fromDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "a"})});
                  fromDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "v"})});
               } else {
                  fromDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "a"})});
                  fromDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "v"})});
               }

               try {
                  WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
                  noFeedback.click();
               } catch (Exception ignored24) {
               }

               patternField.click();
               patternField.clear();
               patternField.sendKeys(new CharSequence[]{toDateSimple});
               if (System.getProperty("os.name").toLowerCase().contains("mac")) {
                  patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "a"})});
                  patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "c"})});
                  patternField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               } else {
                  patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "a"})});
                  patternField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "c"})});
                  patternField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               }

               try {
                  toDateField = seleniumWebDriver.findElement(By.xpath(endDatePath));
                  Logger.debug("[WebSync:AMEX] " + getLogMethod + "endDate: " + toDateField);
                  toDateField.click();
               } catch (Exception error) {
                  if (!error.getMessage().contains("QSIWebResponsive")) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "noFeedbackButton",
                        noFeedbackButtonPath,
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception ignored25) {
                  }

                  try {
                     toDateField = seleniumWebDriver.findElement(By.xpath(endDatePath));
                     Logger.debug("[WebSync:AMEX] " + getLogMethod + "endDate: " + toDateField);
                     toDateField.click();
                  } catch (Exception error2) {
                     if (!error2.getMessage().contains("QSIWebResponsive")) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error2));
                     }

                     try {
                        WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                        Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
                        noFeedback.click();
                     } catch (Exception ignored26) {
                     }

                     try {
                        toDateField = seleniumWebDriver.findElement(By.xpath(endDatePath));
                        Logger.debug("[WebSync:AMEX] " + getLogMethod + "endDate: " + toDateField);
                        toDateField.click();
                     } catch (Exception error3) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error3));
                     }
                  }
               }

               if (System.getProperty("os.name").toLowerCase().contains("mac")) {
                  toDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "a"})});
                  toDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.COMMAND, "v"})});
                  Thread.sleep(3000L);
               } else {
                  toDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "a"})});
                  toDateField.sendKeys(new CharSequence[]{Keys.chord(new CharSequence[]{Keys.CONTROL, "v"})});
               }

               try {
                  WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
                  noFeedback.click();
               } catch (Exception ignored27) {
               }

               Thread.sleep(1000L);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim setzen der Abrufzeitraum-Werte oder des Anfordern-Button (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
                     + "\nAuf dieser Seite befindliche Inputs zur Analyse:"
                     + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//input")
               );
            }

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored28) {
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitButton",
                  "(//button[contains(.,'Suchen')])[1]",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageAfterLoginResponse, seleniumWebDriver
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Thread.sleep(1000L);

            try {
               WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
               noFeedback.click();
            } catch (Exception ignored29) {
            }

            boolean haveNewTrans;
            int downloadCount;

            try {
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//span[contains(.,'Ihre Kontoinformationen sind derzeit nicht')]")));
               throw new Exception("Es tut uns leid. Ihre Kontoinformationen sind derzeit nicht verfügbar. Bitte versuchen Sie es später noch einmal.");
            } catch (TimeoutException | NoSuchElementException ignored30) {
               doctext = "Automatisch generierter Kontoauszug für ein Konto der American Express\n\n\nDatum des Auszugs:;"
                  + new Date()
                  + "\nKartennummer:;**** ****** "
                  + creditCardNr.substring(10)
                  + "\nKontostand:;"
                  + amount
                  + "\n";
               haveNewTrans = false;

               try {
                  if (seleniumWebDriver.findElement(By.xpath("//*[contains(.,'Keine Ergebnisse ')]")) != null) {
                     doctext = doctext + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
                  }
               } catch (Exception waiterror) {
                  haveNewTrans = true;
                  Logger.debug(
                     "[WebSync:AMEX] xpath //span[contains(.,'Keine Ergebnisse ')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
                  );
               }

               if (localTest) {
                  String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
                  downloadedFile = new File(docFixTempFilePath);
               }
               downloadCount = 1;

               try {
                  WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                  Logger.info("[WebSync:AMEX] " + getLogMethod + "Schließe Feedback Meldung... ");
                  noFeedback.click();
               } catch (Exception ignored31) {
               }
            }

            if (haveNewTrans || localTest) {
               boolean retry;
               do {
                  if (!localTest) {
                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "downloadsLink",
                           "//*[contains(@class,'icon-download')]//following::p[contains(.,'Herunterladen')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception error) {
                        if (!error.getMessage().contains("QSIWebResponsive")) {
                           isSelfException = true;
                           throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                        }

                        try {
                           SeleniumUtils.clickElementHandleErrors(
                              seleniumWebDriver,
                              "noFeedbackButton",
                              noFeedbackButtonPath,
                              WebUtils.LOADER_CATCHSTRING,
                              WebUtils.LOADER_EXCLUSIONS,
                              WebUtils.LOADER_PATH,
                              WebUtils.LOADER_TEXT,
                              true
                           );
                        } catch (Exception ignored32) {
                        }

                        try {
                           SeleniumUtils.clickElementHandleErrors(
                              seleniumWebDriver,
                              "downloadsLink",
                              "//*[contains(@class,'icon-download')]//following::p[contains(.,'Herunterladen')]",
                              WebUtils.LOADER_CATCHSTRING,
                              WebUtils.LOADER_EXCLUSIONS,
                              WebUtils.LOADER_PATH,
                              WebUtils.LOADER_TEXT,
                              true
                           );
                        } catch (Exception error2) {
                           isSelfException = true;
                           throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                        }
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "csvFileType",
                           "//input[contains(@id,'csv')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(
                           "WebDriver-Fehler: "
                              + ExceptionUtils.getStackTrace(error)
                              + "\nAuf dieser Seite befindliche Inputs zur Analyse:"
                              + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//input")
                        );
                     }

                     WebElement allDataButton = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'includeAll')]"));
                     if (allDataButton.isSelected()) {
                        try {
                           SeleniumUtils.clickElementHandleErrors(
                              seleniumWebDriver,
                              "allData",
                              "//input[contains(@id,'includeAll')]",
                              WebUtils.LOADER_CATCHSTRING,
                              WebUtils.LOADER_EXCLUSIONS,
                              WebUtils.LOADER_PATH,
                              WebUtils.LOADER_TEXT,
                              true
                           );
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception(
                              "WebDriver-Fehler: "
                                 + ExceptionUtils.getStackTrace(error)
                                 + "\nAuf dieser Seite befindliche Inputs zur Analyse:"
                                 + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//input")
                           );
                        }
                     }

                     try {
                        WebElement noFeedback = seleniumWebDriver.findElement(By.xpath(noFeedbackButtonPath));
                        noFeedback.click();
                     } catch (Exception ignored33) {
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "downloadButton",
                           "//a[contains(.,'Herunterladen')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(
                           "WebDriver-Fehler: "
                              + ExceptionUtils.getStackTrace(error)
                              + "\nAuf dieser Seite befindliche Links zur Analyse:"
                              + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//a")
                        );
                     }

                     Logger.debug("[WebSync:AMEX] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

                  Logger.debug("[WebSync:AMEX] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
                  filetype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
                  if (!filetype.toLowerCase().equals("txt")
                     && !filetype.toLowerCase().equals("htm")
                     && !filetype.toLowerCase().equals("html")
                     && !filetype.toLowerCase().equals("asp")
                     && !filetype.toLowerCase().equals("js")) {
                     retry = false;
                  } else {
                     Logger.warn(
                        "[WebSync:AMEX] "
                           + getLogMethod
                           + "wrong downloaded file: "
                           + downloadedFile.getAbsolutePath()
                           + " / falscher Dateityp, versuche es nochmals ..."
                     );
                     downloadCount++;
                     retry = true;
                  }

                  if (downloadCount >= 4) {
                     isSelfException = true;
                     throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert");
                  }
               } while (retry);

               String fileResponse = "";
               String fileencoding = "UTF-8";
               fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
               Logger.trace(
                  "[WebSync:AMEX] "
                     + getLogMethod
                     + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN DATA ======================\n"
                     + fileResponse
                     + "\n======================= END DATA =======================\n"
               );
               if (!fileencoding.equals("UTF-8")) {
                  Logger.info(
                     "[WebSync:AMEX] "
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

               Logger.trace(
                  "[WebSync:AMEX] "
                     + getLogMethod
                     + "getDataExport: soeben abgeholte und ausgelesene "
                     + filetype
                     + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
                     + doctext
                     + "\n======================= END DATA =======================\n"
               );
               if (!localTest) {
                  FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
                  Logger.debug("[WebSync:AMEX] " + getLogMethod + "deleting downloaded transactions-file ...");
                  FileSysUtils.forceDeleteTarget(downloadedFile);
               }
            }

            try {
               wait1.until(
                  ExpectedConditions.presenceOfElementLocated(By.xpath("//span[contains(.,'Leider konnten wir Ihre Registrierung bei Online Services nicht')]"))
               );
               throw new Exception(
                  "Anfrage-Verarbeitungsfehler (AMEX) ... Leider konnten wir Ihre Registrierung bei Online Services nicht vollst\\u00e4ndig bearbeiten. Bitte versuchen Sie es sp\\u00e4ter erneut"
               );
            } catch (TimeoutException | NoSuchElementException ignored34) {
            }
         }

         String[] dataResponse = new String[]{doctext, Double.toString(amount)};
         String[][] matrixArrayData = null;
         matrixArrayData = StringCharUtils.data2matrixArray(doctext, '"', ',');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;
         int betragSpalte = 2;
         if (matrixArrayData.length >= 1 && matrixArrayData[0].length == 5) {
            betragSpalte = 4;
         }

         for (int i = 0; i < matrixArrayData.length; i++) {
            if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
               Logger.trace(
                  "[WebSync:AMEX] "
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  String[] checkColumn = matrixArrayData[i][0].split("/");
                  float testnumber = Float.parseFloat(checkColumn[0]);
                  testnumber = Float.parseFloat(checkColumn[1]);
                  testnumber = Float.parseFloat(checkColumn[2]);
                  Logger.trace("[WebSync:AMEX] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ...");
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace("[WebSync:AMEX] " + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayData[i][0].split("/");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta = matrixArrayData[i][0].split("/");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][betragSpalte]));
                  betrag *= -1.0;
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  if (String.valueOf(betrag).indexOf("-") == -1) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                  }

                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][1])) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayData[i][1]));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     "[WebSync:AMEX] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                  );
                  arrayRowCount++;
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(error));
               }
            }
         }

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, false, "");
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "AMEX", creditCardNr, amount, Double.NaN, 0.0, fromDateSimple, toDateSimple, accountInfo
         );
         sortetBankArrayListAndData.addAll(sortetTransactionDataList);
         Logger.trace("[WebSync:AMEX] " + getLogMethod + "\n" + StringCharUtils.formatedArrayListForLog(sortetBankArrayListAndData));
         return sortetBankArrayListAndData;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
