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
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebAuth {
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));

      try {
         boolean noBookmark = true;
         int round = 0;

         do {
            Logger.info("[WebSync:Santander] " + getLogMethod + "Santander" + "-Login aufrufen ... (GET " + "https://meine.santander.de/olb" + ")");

            try {
               seleniumWebDriver.get("https://meine.santander.de/olb");
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.debug(
                  "[WebSync:Santander] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
            }

            try {
               seleniumWebDriver.findElement(By.xpath("//*[contains(.,'ein Lesezeichen aufgerufen haben')]"));
               noBookmark = false;
               WebProgressMonitor.log("Login fehlgeschlagen ... Aufruf von Lesezeichen wurde unterstellt ... beginne von vorne ...");
               Logger.debug(
                  "[WebSync:Santander] " + getLogMethod + "Login fehlgeschlagen ... Aufruf von Lesezeichen wurde unterstellt ... beginne von vorne ..."
               );
            } catch (TimeoutException | NoSuchElementException notMobileTan) {
               noBookmark = true;
            }

            if (noBookmark) {
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Santander] ",
                  "Santander Consumer Bank AG",
                  "institutlogo-santanderconsumerbank.png",
                  "#usercentrics-root,#uc-center-container",
                  "button[data-testid='uc-accept-all-button']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  String userXpath = "//input[contains(@id,'alias')]";
                  String passXpath = "//input[contains(@id,'password')]";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userXpath)));
                  WebElement inputUsername = seleniumWebDriver.findElement(By.xpath(userXpath));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "inputUsername: " + inputUsername);
                  WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath(passXpath));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "inputPassword: " + inputPasswd);
                  SeleniumUtils.closeCookieLaw(
                     seleniumWebDriver,
                     "[WebSync:Santander] ",
                     "Santander Consumer Bank AG",
                     "institutlogo-santanderconsumerbank.png",
                     "#usercentrics-root,#uc-center-container",
                     "button[data-testid='uc-accept-all-button']",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT
                  );
                  wait.until(ExpectedConditions.elementToBeClickable(inputUsername));
                  inputUsername.click();
                  inputUsername.sendKeys(new CharSequence[]{responseLogin});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  Thread.sleep(1000L);
                  SeleniumUtils.closeCookieLaw(
                     seleniumWebDriver,
                     "[WebSync:Santander] ",
                     "Santander Consumer Bank AG",
                     "institutlogo-santanderconsumerbank.png",
                     "#usercentrics-root,#uc-center-container",
                     "button[data-testid='uc-accept-all-button']",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT
                  );
                  wait.until(ExpectedConditions.elementToBeClickable(inputPasswd));
                  inputPasswd.click();
                  inputPasswd.sendKeys(new CharSequence[]{responsePassword});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Santander] ",
                  "Santander Consumer Bank AG",
                  "institutlogo-santanderconsumerbank.png",
                  "#usercentrics-root,#uc-center-container",
                  "button[data-testid='uc-accept-all-button']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//button[contains(.,'Einloggen')]",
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

               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Thread.sleep(2000L);
               String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterLoginResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Santander] ",
                  "Santander Consumer Bank AG",
                  "institutlogo-santanderconsumerbank.png",
                  "#usercentrics-root,#uc-center-container",
                  "button[data-testid='uc-accept-all-button']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  seleniumWebDriver.findElement(By.xpath("//*[contains(.,'ein Lesezeichen aufgerufen haben')]"));
                  noBookmark = false;
                  WebProgressMonitor.log("Login fehlgeschlagen ... Aufruf von Lesezeichen wurde unterstellt ... beginne von vorne ...");
                  Logger.debug(
                     "[WebSync:Santander] " + getLogMethod + "Login fehlgeschlagen ... Aufruf von Lesezeichen wurde unterstellt ... beginne von vorne ..."
                  );
               } catch (TimeoutException | NoSuchElementException notMobileTan) {
                  noBookmark = true;
               }

               if (++round >= 2) {
                  isSelfException = true;
                  throw new Exception("Fehlerhinweis auf Lesezeichen nicht erfolgreich umgangen, setze Auth-Daten zurück. Bitte nochmals versuchen");
               }
            }
         } while (!noBookmark);

         int loginWaiter = 0;
         boolean successfulLogin = false;
         String tanArt = null;
         String detectTANformPath = null;
         String detectSuccessfulLogin = "(//*[contains(.,'Abmelden')])[1]";
         String secTextPath = null;
         String tanInputPath = null;
         String submitTanPath = null;

         try {
            while (true) {
               try {
                  SeleniumUtils.closeCookieLaw(
                     seleniumWebDriver,
                     "[WebSync:Santander] ",
                     "Santander Consumer Bank AG",
                     "institutlogo-santanderconsumerbank.png",
                     "#usercentrics-root,#uc-center-container",
                     "button[data-testid='uc-accept-all-button']",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT
                  );
                  wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectSuccessfulLogin)));
                  successfulLogin = true;
               } catch (TimeoutException | NoSuchElementException ignored) {
               }

               try {
                  detectTANformPath = "//div[contains(@class,'SigningOverlay')]//p[contains(.,'SMS')]";
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "mobileTAN als aktivtives 2FA-Sicherheitsverfahren erkannt ...");
                  tanArt = "mobileTAN";
                  secTextPath = "//div[contains(@class,'SigningOverlay')]//p[contains(.,'SMS')]";
                  tanInputPath = "//input[@id='otp-input']";
                  // Fork 1.0.17: „Absenden“ hat jetzt eine id und steht vor „Abbrechen“ (Issue #21)
                  submitTanPath = WebUtils.TAN_ABSENDEN_PATH;
               } catch (TimeoutException | NoSuchElementException ignored2) {
               }

               try {
                  detectTANformPath = "//div[contains(@class,'SigningOverlay')]//p[contains(.,'SantanderSign')]";
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "Banking-App als aktivtives 2FA-Sicherheitsverfahren erkannt");
                  tanArt = "bankingApp";
               } catch (TimeoutException | NoSuchElementException ignored3) {
               }

               if (tanArt != null) {
                  Logger.debug(
                     "[WebSync:Santander] " + getLogMethod + "Durchfüren des " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ..."
                  );
                  if (tanArt.equals("bankingApp")) {
                     try {
                        WebElement waiterCheck = null;
                        WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
                        int rounds = 0;
                        Thread.sleep(3000L);
                        boolean waitAppAuth = true;

                        do {
                           try {
                              waiterCheck = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
                           } catch (TimeoutException | NoSuchElementException noBestSign) {
                              waitAppAuth = false;
                           }

                           if (waitAppAuth) {
                              Logger.info("[WebSync:Santander] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                              Thread.sleep(3000L);
                              rounds++;
                           }

                           if (rounds >= 79) {
                              isSelfException = true;
                              throw new Exception(
                                 "Banking-App Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
                              );
                           }
                        } while (waitAppAuth);
                     } catch (Exception error) {
                        if (isSelfException) {
                           throw new Exception(error.getMessage());
                        }

                        isSelfException = true;
                        throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
                     }

                     WebPush.setSecAuthMeth(tanArt);
                     tanArt = null;
                     loginWaiter = 27;
                  } else if (tanArt.equals("mobileTAN")) {
                     String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")[1]")).getText().trim();
                     String userTanInput = null;
                     boolean retryInput = false;

                     do {
                        try {
                           userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-santanderconsumerbank.png");
                        } catch (Exception error) {
                           isSelfException = true;
                           if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                              && error.toString().contains("OperationCanceledException")) {
                              throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                           }

                           Logger.error("[WebSync:Santander] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                           throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
                        }

                        // Fork 1.0.17: neue TAN-Felder per Einfügen füllen, sonst wie bisher feldweise (Issue #21)
                        if (!WebUtils.trageNeueTanEin(seleniumWebDriver, userTanInput)) {
                           WebElement tanInput1 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[1]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput1: " + tanInput1);
                           WebElement tanInput2 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[2]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput2: " + tanInput2);
                           WebElement tanInput3 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[3]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput3: " + tanInput3);
                           WebElement tanInput4 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[4]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput4: " + tanInput4);
                           WebElement tanInput5 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[5]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput5: " + tanInput5);
                           WebElement tanInput6 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[6]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput6: " + tanInput6);
                           new Actions(seleniumWebDriver)
                              .click(tanInput1)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput1.sendKeys(new CharSequence[]{userTanInput.substring(0, 1)});
                           new Actions(seleniumWebDriver)
                              .click(tanInput2)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput2.sendKeys(new CharSequence[]{userTanInput.substring(1, 2)});
                           new Actions(seleniumWebDriver)
                              .click(tanInput3)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput3.sendKeys(new CharSequence[]{userTanInput.substring(2, 3)});
                           new Actions(seleniumWebDriver)
                              .click(tanInput4)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput4.sendKeys(new CharSequence[]{userTanInput.substring(3, 4)});
                           new Actions(seleniumWebDriver)
                              .click(tanInput5)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput5.sendKeys(new CharSequence[]{userTanInput.substring(4, 5)});
                           new Actions(seleniumWebDriver)
                              .click(tanInput6)
                              .sendKeys(new CharSequence[]{Keys.CLEAR})
                              .sendKeys(new CharSequence[]{Keys.END})
                              .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                              .perform();
                           tanInput6.sendKeys(new CharSequence[]{userTanInput.substring(5, 6)});
                        }

                        try {
                           SeleniumUtils.clickElementHandleErrors(
                              seleniumWebDriver,
                              "submitTAN",
                              submitTanPath,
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

                        String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

                        try {
                           WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//p[contains(@class,'MuiFormHelperText-root')]"));
                           Logger.debug("[WebSync:Santander] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                           WebDialogs.warn(
                              "Fehlermeldung der Santander Consumer Bank AG:\n\n\nDie eingegebene " + tanArt + " ist falsch.",
                              "institutlogo-santanderconsumerbank.png"
                           );
                           retryInput = true;
                        } catch (TimeoutException | NoSuchElementException wrongTAN) {
                           retryInput = false;
                        }

                        try {
                           WebUtils.checkSeleniumResponseHasError(
                              pageAfter2FLoginResponse, seleniumWebDriver
                           );
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception(error.getMessage());
                        }

                        WebPush.setSecAuthMeth(tanArt);
                        tanArt = null;
                     } while (retryInput);

                     loginWaiter = 27;
                  }
               }

               loginWaiter++;

               try {
                  WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[@id='alias' or @id='password']"));
                  isSelfException = true;
                  throw new Exception("Die Loginseite wird wieder angezeigt. 2FA wurde wohl abgebrochen oder war zu langsam.");
               } catch (TimeoutException | NoSuchElementException ignored4) {
                  if (loginWaiter >= 60 || successfulLogin || tanArt != null) {
                     if (loginWaiter >= 60) {
                        throw new Exception("sucessfull-login timeout");
                     }

                     try {
                        WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[@id='alias' or @id='password']"));
                        isSelfException = true;
                        throw new Exception(
                           "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT
                        );
                     } catch (TimeoutException | NoSuchElementException ignored5) {
                        return seleniumWebDriver;
                     }
                  }
               }
            }
         } catch (Exception loginWaitError) {
            Logger.trace(
               "[WebSync:Santander] "
                  + getLogMethod
                  + "... bei der Seite mit dem vermeintlich angebotenen Sicherheitsverfahren handelt es sich um diese im XML-Format: \n"
                  + seleniumWebDriver.getPageSource()
            );
            if (isSelfException) {
               throw new Exception(loginWaitError.getMessage());
            }

            isSelfException = true;
            throw new Exception(
               "Angebotenes Sicherheitsverfahren nicht erkannt oder bekannt und Login wohl nicht erfolgreich. " + EntwicklerHinweis.TEXT + " Stacktrace: "
                  + ExceptionUtils.getStackTrace(loginWaitError)
            );
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:Santander] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));

      try {
         String currentURL = seleniumWebDriver.getCurrentUrl();
         String currentURLmain = currentURL.substring(0, currentURL.lastIndexOf("#/") + 2);
         String logoutURL = currentURLmain + "logout";

         try {
            seleniumWebDriver.get(logoutURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Santander] " + getLogMethod + "logoutPage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:Santander] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();
         String successLogoutXpath = "//*[contains(.,'Sie haben sich erfolgreich ausgeloggt') or contains(.,'Die Sitzung wurde zu Ihrer Sicherheit beendet')]";

         try {
            Logger.debug(
               "[WebSync:Santander] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            try {
               WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.trace("[WebSync:Santander] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:Santander] " + getLogMethod + "Logout bei der '" + "Santander Consumer Bank AG" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:Santander] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
