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
package de.derrichter.finance.websync.institute.dkbvisa;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.finance.websync.utils.webdrivertools.FriendlyCaptcha; // Fork 1.0.8
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis; // Fork 1.0.17
import java.io.InputStream;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean; // Fork 1.0.17
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor; // Fork 1.0.14: sichtbare Meldungen der Seite lesen
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebAuth {
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      optionalOptions = "DEAKTIVIERT";
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));

      try {
         Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "DKB-Visa" + "-Login aufrufen ... (GET " + "https://banking.dkb.de/login" + ")");

         try {
            seleniumWebDriver.get("https://banking.dkb.de/login");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Thread.sleep(1000L);
            Logger.debug(
               "[WebSync:DKB-Visa] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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

         String cookieDetectPath = "iframe:privacy-iframe";
         String cookieAcceptPath = "//button[@class='btn refuse-all']";
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:DKB-Visa] ",
            "Deutsche Kreditbank AG (VISA)",
            "institutlogo-dkbvisa.png",
            cookieDetectPath,
            cookieAcceptPath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         // Fork 1.0.17: Das Cookie-Overlay erscheint auch erst beim Ausfüllen oder während der Anti-Roboter-Prüfung. Deshalb
         // vor jedem Klick und in jeder Warterunde ablehnen, nicht erst nach der Prüfung (Issue #26)
         AtomicBoolean cookiesAbgelehnt = new AtomicBoolean(false);
         Runnable cookieOverlayAblehnen = () -> {
            if (WebUtils.lehneCookieOverlayAb(seleniumWebDriver)) {
               cookiesAbgelehnt.set(true);
            }
         };

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "loginpage: Suche Login-Elemente...");
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[@id='username' or @name='username']")));
            WebElement inputUsername = seleniumWebDriver.findElement(By.xpath("//input[@id='username' or @name='username']"));
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "inputUsername: " + inputUsername);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath("//input[@id='password' or @name='password']"));
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "inputPassword: " + inputPasswd);
            WebUtils.fuelleFeldAus(seleniumWebDriver, "username", responseLogin, cookieOverlayAblehnen); // Fork 1.0.17
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebUtils.fuelleFeldAus(seleniumWebDriver, "password", responsePassword, cookieOverlayAblehnen); // Fork 1.0.17
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         // Fork 1.0.8: Die DKB prüft beim Anmelden per Friendly Captcha. Erst absenden, wenn die Prüfung im Browser fertig ist,
         // sonst meldet die Seite „Bitte verifiziere, dass du ein Mensch bist“ (Issue #1)
         try {
            // Fork 1.0.14: Das Lösen der Prüfung dauert je nach Rechner und Verbindung bis zu einer Minute
            FriendlyCaptcha.warteAufLoesung(seleniumWebDriver, "[WebSync:DKB-Visa] ", FriendlyCaptcha.STANDARD_WARTEZEIT, cookieOverlayAblehnen); // Fork 1.0.17
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         // Fork 1.0.14: Die DKB-Seite blendet ihr Cookie-Overlay erst nach einigen Sekunden als Usercentrics-CMP
         // ein (im Shadow-DOM). Es liegt dann über dem Login-Formular und fängt den Klick auf „Anmelden“ ab.
         // Abgelehnte Cookies sind hier das mildere Mittel. Ein fehlendes Overlay meldet SeleniumUtils nur
         // im Protokoll; schiefgehen darf das Schließen aber nicht - den Klick auf den Anmelden-Knopf
         // absichert clickElementHandleErrors selbst, deshalb bleibt ein Fehler hier folgenlos.
         try {
            if (!cookiesAbgelehnt.get()) { // Fork 1.0.17: nur, wenn es nicht schon oben abgelehnt wurde
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:DKB-Visa] ",
                  "Deutsche Kreditbank AG (VISA)",
                  "institutlogo-dkbvisa.png",
                  "#usercentrics-cmp-ui,#deny",
                  "*",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );
            }
         } catch (Exception overlayFehler) {
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Cookie-Overlay nicht geschlossen, mache trotzdem weiter: " + overlayFehler.getMessage());
         }

         // Fork 1.0.17: Erschien das Overlay beim Tippen, können Zeichen fehlen. Dann nicht absenden, damit kein
         // Fehlversuch mit unvollständigem Passwort bei der Bank gezählt wird (Issue #26)
         if (!WebUtils.istVollstaendigAusgefuellt(seleniumWebDriver, "username", responseLogin)
            || !WebUtils.istVollstaendigAusgefuellt(seleniumWebDriver, "password", responsePassword)) {
            isSelfException = true;
            throw new Exception("Die Anmeldefelder wurden nicht vollständig ausgefüllt, die Anmeldung wurde deshalb nicht abgeschickt. Bitte erneut versuchen.");
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitContinue",
               // Fork 1.0.14: Die Anmeldeseite verwendet jetzt die Knöpfe des Bank-Designsystems („sui-button“);
               // der alte Klassenpfad kommt nur noch bei älteren Auslieferungen der Seite vor
               "//button[contains(@class,'button--primary') and contains(@class,'large')]"
                  + " | //button[contains(@class,'sui-button') and contains(normalize-space(.),'Anmelden')]",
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
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         boolean isChipTan = false;
         boolean isChipTanQR = false;
         boolean isAppTan = false;
         boolean isAppConfirm = false;
         boolean appAuthHasCancel = false;

         do {
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Prüfen auf Verfahren der Zwei-Faktor-Authentifizierung ...");
            WebProgressMonitor.log("Erste Login-Phase abgeschlossen, prüfe auf Verfahren der Zwei-Faktor-Authentifizierung ...");
            isChipTan = false;
            isChipTanQR = false;
            isAppTan = false;
            isAppConfirm = false;
            appAuthHasCancel = false;
            String appDetectPath = "//*[contains(@class,'mfaApp') and contains(.,'Anmeldung mit deiner DKB-App')]";
            boolean haveFound = false;

            try {
               seleniumWebDriver.findElement(By.xpath(appDetectPath));
               Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Banking-App ist als Verfahren gesetzt ..."); // Fork 1.0.15: im Protokoll sichtbar (Issue #1)
               boolean callAltTan = false;
               if (optionalOptions.equals("true")) {
                  callAltTan = true;
               }

               if (callAltTan) {
                  Logger.debug(
                     "[WebSync:DKB-Visa] "
                        + getLogMethod
                        + ">>> Durch optionalen Paramenter 'Erzwingen' <<< von alternativer TAN-Eingabe mit Tan-Generator oder TAN2Go-App, je nach genutzem Login-Benutzer..."
                  );
                  WebProgressMonitor.log("Erzwingen von alternativer TAN-Eingabe mit Tan-Generator oder TAN2Go-App, je nach genutzem Login-Benutzer...");
                  Logger.info(
                     "[WebSync:DKB-Visa] "
                        + getLogMethod
                        + "Erzwingen von alternativer TAN-Eingabe mit Tan-Generator oder TAN2Go-App, je nach genutzem Login-Benutzer..."
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "loginWithTan",
                        "(//a[contains(@href,'javascript:loginWithTan')])[1]",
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
                     wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'um den aktuellen Prozesszustand wiederherzustellen')]")));
                     Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Prozesszustand verloren?, daher nochmal ...");

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "resetProzess",
                           "(//a[contains(@href,'LoginWithTan') or contains(@href,'chooseTanAlias')])[1]",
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
                  } catch (TimeoutException | NoSuchElementException ignored) {
                  }
               } else {
                  haveFound = true;
                  isAppConfirm = true;
               }
            } catch (TimeoutException | NoSuchElementException noBankingApp) {
               Logger.debug(
                  "[WebSync:DKB-Visa] "
                     + getLogMethod
                     + "Sicherheitsverfahren 'Banking-App' ohne TAN-Eingabe wird NICHT (direkt) angeboten, prüfe auf Selektor und manuelle TAN-Eingabe ..."
               );
            }

            if (!haveFound) {
               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//form[contains(@class,'selectMfaMethod')]")));
                  // Fork 1.0.15: im Protokoll sichtbar (Issue #1)
                  Logger.info(
                     "[WebSync:DKB-Visa] " + getLogMethod + "Auswahl gefunden: Selektieren der Methode zur Zwei-Faktor-Authentifizierung..."
                  );
                  // Fork 1.0.15: Die Auswahl ist ein Popup („Authentifizierung“), das die Seite hinter dem weiterhin vorhandenen
                  // Login-Formular einfügt. Alle Selektoren deshalb auf das Popup-Formular beschränken; geklickt wird das Label
                  // des Optionsfelds (<label for="…">), das Optionsfeld selbst ist im Designsystem der Bank nicht sichtbar (Issue #1)
                  if (optionalOptions.equals("true")) {
                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "submitContinue",
                           "//form[contains(@class,'selectMfaMethod')]//label[@for='chip_tan_manual']", // Fork 1.0.15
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

                     haveFound = true;
                     isChipTan = true;
                  } else {
                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "submitContinue",
                           "//form[contains(@class,'selectMfaMethod')]//label[@for='seal_one']", // Fork 1.0.15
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

                     haveFound = true;
                     isAppConfirm = true;
                  }

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "submitContinue",
                        // Fork 1.0.15: „Weiter“ des Popups. Der bisherige Selektor //button[contains(@class,'button--primary')]
                        // traf den ersten Primärknopf der Seite, also „Anmelden“ des verdeckten Login-Formulars (Issue #1)
                        "//form[contains(@class,'selectMfaMethod')]//button[@type='submit']",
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

                  pageAfterLoginResponse = seleniumWebDriver.getPageSource();

                  try {
                     WebUtils.checkSeleniumResponseHasError(
                        pageAfterLoginResponse, seleniumWebDriver
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }

                  // Fork 1.0.15: Nach „Weiter“ fordert die Seite die Freigabe an und zeigt erst danach „Bitte bestätige die
                  // Anmeldung mit deiner DKB-App.“. Bis zu 10 Sekunden darauf warten, sonst endet die Warteschleife unten nach
                  // drei Sekunden, bevor die Anzeige da ist (Issue #1)
                  if (isAppConfirm) {
                     try {
                        wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(appDetectPath)));
                        Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "DKB-App gewählt, Anzeige der Banking-App-Freigabe erschienen");
                     } catch (TimeoutException noAppWaiting) {
                        Logger.info(
                           "[WebSync:DKB-Visa] "
                              + getLogMethod
                              + "DKB-App gewählt, Anzeige der Banking-App-Freigabe aber nach 10 Sekunden nicht erschienen. Aktuelle Seite: "
                              + seleniumWebDriver.getCurrentUrl()
                        );
                     }
                  }
               } catch (TimeoutException | NoSuchElementException noChipTanManual) {
                  Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Zwei-Faktor-Authentifizierung mit TAN wird nicht (mehr?) angezeigt");
               }
            }

            if (!haveFound) {
               try {
                  seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN manuell')]"));
                  Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "chipTan manuell ist als Verfahren gesetzt ...");
                  haveFound = true;
                  isChipTan = true;
               } catch (TimeoutException | NoSuchElementException ignored2) {
               }

               try {
                  seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN QR')]"));
                  Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "chipTan QR ist als Verfahren gesetzt ...");
                  WebProgressMonitor.log("chipTAN QR als Verfahren erkannt, starte Abfrage ...");
                  haveFound = true;
                  isChipTanQR = true;
               } catch (TimeoutException | NoSuchElementException ignored3) {
               }

               try {
                  seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN optisch')]"));
                  Logger.warn(
                     "[WebSync:DKB-Visa] " + getLogMethod + "chipTan optisch (Flickercode) ist als Verfahren gesetzt, wird aber NICHT unterstützt ..."
                  );
                  Logger.info(
                     "[WebSync:DKB-Visa] " + getLogMethod + "Das 2FA-Sicherheitsverfahren wird daher nun automatisch auf 'chipTAN manuell' gewechselt ... "
                  );
                  WebProgressMonitor.log("Info-Warnung: chipTan optisch (Flickercode) ist als Verfahren gesetzt, wird aber NICHT unterstützt.");
                  WebProgressMonitor.log("Das 2FA-Sicherheitsverfahren wird daher nun automatisch auf 'chipTAN manuell' gewechselt ...");

                  try {
                     WebElement chipTanManualButton = seleniumWebDriver.findElement(By.xpath("//a[text()='chipTAN manuell']"));
                     Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "chipTanManualButton: " + chipTanManualButton);

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "chipTanManualButton",
                           "//a[text()='chipTAN manuell']",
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

                     pageAfterLoginResponse = seleniumWebDriver.getPageSource();

                     try {
                        WebUtils.checkSeleniumResponseHasError(
                           pageAfterLoginResponse, seleniumWebDriver
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(error.getMessage());
                     }

                     haveFound = true;
                     isChipTan = true;
                  } catch (TimeoutException | NoSuchElementException noChipTan) {
                     Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Sicherheitsverfahren 'chipTAN manuell' wird NICHT zur Auswahl angeboten!");
                  }
               } catch (TimeoutException | NoSuchElementException ignored4) {
               }
            }

            if (isAppConfirm) {
               // Fork 1.0.17: Hinweisfenster in Jameica, bis die Freigabe da ist (Issue #28); schließt im finally unten
               AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(
                  "DKB-VISA: Freigabe in der DKB-App",
                  "Bitte bestätigen Sie die Anmeldung in Ihrer DKB-App.\n\nDieses Fenster schließt sich danach von selbst.",
                  "institutlogo-dkbvisa.png"
               );
               try {
                  WebElement waiterCheck = null;
                  WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
                  int rounds = 0;
                  Thread.sleep(3000L);
                  boolean waitBestSign = true;

                  do {
                     try {
                        waiterCheck = seleniumWebDriver.findElement(By.xpath(appDetectPath));
                     } catch (TimeoutException | NoSuchElementException noBestSign) {
                        waitBestSign = false;
                     }

                     if (waitBestSign) {
                        // Fork 1.0.17: „Abbrechen“ im Hinweisfenster beendet das Warten (Issue #28)
                        if (hinweis.istAbgebrochen()) {
                           isSelfException = true;
                           throw new Exception("Warten auf die Freigabe in der DKB-App durch Benutzer abgebrochen (OperationCanceledException)"); // Fork 1.0.18: kein Fehler-Foto nach „Abbrechen“
                        }
                        Logger.info("[WebSync:DKB-Visa] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                        Thread.sleep(3000L);
                        rounds++;
                     } else {
                        try {
                           wait1.until(
                              ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'um den aktuellen Prozesszustand wiederherzustellen')]"))
                           );
                           Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Prozesszustand verloren?, daher nochmal ...");

                           try {
                              SeleniumUtils.clickElementHandleErrors(
                                 seleniumWebDriver,
                                 "resetProzess",
                                 "(//a[contains(@href,'LoginWithTan')])[1]",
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

                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored5) {
                        }

                        try {
                           wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//form[contains(@action,'InfoOpenLoginRequest')]")));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "TAN-Sicherheitsverfahren wird angefordert?, es wurde wohl Baning-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored6) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//form[contains(@action,'Vorschaltseite/single.xhtml')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "altes Sicherheitsverfahren iTAN angezeigt?, es wurde wohl Baning-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored7) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//form[contains(@action,'chooseTanAlias')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "TAN2go verlangt die Wahl des Endgeräts?, es wurde wohl Baning-App abgelehnt, daher nochmal ..."
                           );

                           try {
                              SeleniumUtils.clickElementHandleErrors(
                                 seleniumWebDriver,
                                 "jsBackButton",
                                 "//button[@tid='$pageflow-back']",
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

                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored8) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//label[contains(.,'TAN aus Ihrer DKB-TAN2go-App')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "Sicherheitsverfahren TAN2go angezeigt?, es wurde wohl Baning-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored9) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN manuell')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "Sicherheitsverfahren 'chipTAN manuell'? angezeigt?, es wurde wohl Banking-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored10) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN optisch')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "Sicherheitsverfahren 'chipTAN optisch (Flickercode)'? angezeigt?, es wurde wohl Banking-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored11) {
                        }

                        try {
                           seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Sie nutzen')]//b[contains(.,'chipTAN QR')]"));
                           Logger.debug(
                              "[WebSync:DKB-Visa] "
                                 + getLogMethod
                                 + "Sicherheitsverfahren 'chipTAN QR (QR-Code)'? angezeigt?, es wurde wohl Banking-App abgelehnt, daher nochmal ..."
                           );
                           appAuthHasCancel = true;
                        } catch (TimeoutException | NoSuchElementException ignored12) {
                        }
                     }

                     // Fork 1.0.17: 3 statt 1 Minute; wer nach der langen Anti-Roboter-Prüfung nicht gleich hinsieht,
                     // verpasste die Freigabe (Issue #28). Läuft die Anfrage bei der DKB vorher ab, endet die Schleife über die Seite
                     if (rounds >= 59) {
                        isSelfException = true;
                        throw new Exception(
                           "Banking-App Authentifizierung auch nach 3 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
                        );
                     }
                  } while (waitBestSign);
                  // Fork 1.0.14: Nach drei Sekunden kann noch niemand in der Banking-App bestätigt haben. Verschwindet
                  // die Anzeige der App-Freigabe so schnell, war das Verfahren offenbar ein anderes - die Adresse der Seite
                  // ins Log, damit in Fehlerberichten erkennbar ist, dass diese Warteschleife zu früh endet
                  if (rounds == 0) {
                     Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Anzeige der Banking-App-Freigabe schon nach drei Sekunden nicht mehr gefunden. Aktuelle Seite: " + seleniumWebDriver.getCurrentUrl());
                  }
               } catch (Exception error) {
                  if (isSelfException) {
                     throw new Exception(error.getMessage());
                  }

                  isSelfException = true;
                  throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
               } finally {
                  hinweis.close(); // Fork 1.0.17
               }
            }
         } while (appAuthHasCancel);

         String tanArt = "unkown-tan";
         String secText = "Bitte geben Sie Ihre Tan ein";
         InputStream streamImage = null;
         if (!isAppConfirm) {
            if (isAppTan) {
               secText = seleniumWebDriver.findElement(By.xpath("//label[contains(@id,'tan-label')]")).getText().trim();
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "secText: \n" + secText);
               tanArt = "TAN2go";
            } else if (isChipTan) {
               secText = seleniumWebDriver.findElement(By.xpath("//ol[contains(@class,'instructions')]")).getText();
               tanArt = "chipTan";
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "secText: \n" + secText);
            } else if (isChipTanQR) {
               String imageToScanPath = "//img[@alt='QR-Code']";
               wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(imageToScanPath)));
               String base64ImageData = seleniumWebDriver.findElement(By.xpath(imageToScanPath)).getAttribute("src").trim();
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "base64ImageData: " + base64ImageData);
               streamImage = StringCharUtils.base64ImagetoInputStream(base64ImageData);
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "streamImage (InputStream): " + streamImage);
               secText = seleniumWebDriver.findElement(By.xpath("(//form[@id='next']//fieldset//div[@class='hide-for-small-down'])[last()]")).getText().trim();
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "secText: \n" + secText);
               tanArt = "chipTanQR";
            } else {
               try {
                  seleniumWebDriver.findElement(By.xpath("//td[contains(.,'Summe in Euro')]"));
                  Logger.debug(
                     "[WebSync:DKB-Visa] " + getLogMethod + "Summe in Euro wird angezeigt, dieser Login-Vorgang wohl ohne Zwei-Faktor-Authentifizierung ..."
                  );
                  isAppConfirm = true;
               } catch (TimeoutException | NoSuchElementException noBankingApp) {
                  Logger.trace(
                     "[WebSync:DKB-Visa] "
                        + getLogMethod
                        + "... bei der Seite mit dem vermeintlich angebotenen Sicherheitsverfahren handelt es sich um diese im XML-Format: \n"
                        + seleniumWebDriver.getPageSource()
                  );
                  isSelfException = true;
                  // Fork 1.0.8: abgelehnte Anti-Roboter-Prüfung verständlich melden (Issue #1)
                  if (!seleniumWebDriver.findElements(By.xpath("//*[contains(text(),'dass du ein Mensch bist')]")).isEmpty()) {
                     throw new Exception(
                        "Die DKB hat die Anmeldung wegen der Anti-Roboter-Prüfung (Friendly Captcha) abgelehnt: 'Bitte verifiziere, dass du ein Mensch bist'. Bitte später erneut versuchen und im Issue auf GitHub melden."
                     );
                  }

                  throw new Exception("Angebotenes Sicherheitsverfahren nicht erkannt oder bekannt. " + EntwicklerHinweis.TEXT);
               }
            }
         }

         if (!isAppConfirm) {
            String userTanInput = null;

            try {
               if (isChipTanQR) {
                  userTanInput = WebDialogs.askImageTAN(tanArt, streamImage, secText, "institutlogo-dkbvisa.png");
               } else {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-dkbvisa.png");
               }
            } catch (Exception error) {
               isSelfException = true;
               if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString()) && error.toString().contains("OperationCanceledException")) {
                  throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
               }

               Logger.error("[WebSync:DKB-Visa] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
               throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
            }

            WebElement tanInput = seleniumWebDriver.findElement(By.xpath("//div[@data-testid='sui-numeric-input__boxes-container']"));
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "tanInput: " + tanInput);
            tanInput.click();
            tanInput.sendKeys(new CharSequence[]{userTanInput});
            Thread.sleep(500000L);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitContinue",
                  "//button[contains(@class,'button--primary')]",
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

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//*[@id='username' or @name='username']"));

            // Fork 1.0.14: Adresse und sichtbare Hinweise der Seite ins Log, damit in Fehlerberichten erkennbar
            // wird, was die Bank nach dem Absenden tatsächlich gezeigt hat
            Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Seite nach dem Anmelden: " + seleniumWebDriver.getCurrentUrl());
            Logger.info(
               "[WebSync:DKB-Visa] "
                  + getLogMethod
                  + "Meldungen auf der Seite: "
                  + meldeHinweiseDerSeite(seleniumWebDriver).replace(responseLogin, "*******").replace(responsePassword, "*******")
            );

            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT);
         } catch (TimeoutException | NoSuchElementException ignored13) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:DKB-Visa] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   /**
    * Liest die sichtbaren Meldungen der aktuellen Seite (z. B. „Bitte verifiziere, dass du ein Mensch bist“).
    * Neu im Fork 1.0.14: Solche Meldungen waren in Fehlerberichten bisher nicht enthalten.
    */
   private static String meldeHinweiseDerSeite(WebDriver seleniumWebDriver) {
      try {
         Object texte = ((JavascriptExecutor) seleniumWebDriver).executeScript(
            "var treffer = [];"
               + "document.querySelectorAll('[role=\"alert\"],[class*=\"alert\"],[class*=\"notification\"],[class*=\"error\"],[class*=\"message\"]').forEach(function (feld) {"
               + "  if (!(feld.offsetWidth || feld.offsetHeight)) { return; }"
               + "  var text = (feld.innerText || '').replace(/\\s+/g, ' ').trim();"
               + "  if (text && text.length <= 200) { treffer.push(text); }"
               + "});"
               + "return treffer.slice(0, 5).join(' | ');"
         );
         return (texte == null || String.valueOf(texte).isEmpty()) ? "keine" : String.valueOf(texte);
      } catch (Exception nichtLesbar) {
         return "nicht lesbar (" + nichtLesbar.getClass().getSimpleName() + ")";
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));

      try {
         Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Abmelden aufrufen (" + "https://banking.dkb.de/logout" + ")");

         try {
            seleniumWebDriver.get("https://banking.dkb.de/logout");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(1000L);
            Logger.debug(
               "[WebSync:DKB-Visa] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'erfolgreich abgemeldet')]";

         try {
            Logger.debug(
               "[WebSync:DKB-Visa] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Logout bei der '" + "Deutsche Kreditbank AG (VISA)" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:DKB-Visa] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
