/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Online-Banking der Ayvens Bank (früher LeasePlan Bank) unter sparen.ayvensbank.de: Anmeldung mit
 * SMS-Code, Saldo, Umsätze und Abmeldung (Issue #33). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.leaseplanbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Saldo und Umsätze werden im angemeldeten Browser von denselben Adressen geholt, aus denen die Seite ihre Übersicht
 * füllt. Sie liefern alle Umsätze auf einmal, die Tabelle auf der Seite zeigt immer nur zehn.
 */
class NeuesPortal {
   static final String BASIS = "https://sparen.ayvensbank.de";
   static final String ANMELDEN = "/anmelden";
   static final String SITZUNG = "/api/auth/session";
   static final String KONTO = "/api/savings/account-current";
   static final String UMSAETZE = "/api/savings/transactions";
   static final String ABMELDEN = "/api/savings/logout";

   static final By BENUTZERNAME = By.id("username");
   static final By PASSWORT = By.id("password");
   static final By WEITER = By.cssSelector("[data-testid='login-with-credentials-submit-button']");
   static final By SMS_CODE = By.id("smsCode");
   static final By SMS_WEITER = By.cssSelector("[data-testid='login-with-sms-submit-button']");
   static final int SMS_VERSUCHE = 3;

   /** Lehnt die Cookies ab, falls das Fenster gerade angezeigt wird. */
   static final String JS_COOKIES_ABLEHNEN = "var k = document.getElementById('onetrust-reject-all-handler');"
      + "if (k && k.offsetParent !== null) { k.click(); }";

   /** Fehlermeldung der Anmeldeseite; ein leerer Text, wenn keine zu sehen ist. */
   static final String JS_FEHLER = "if (document.querySelector('#smsCode[aria-invalid=true]')) { return 'SMS'; }"
      + "if (document.querySelector('#username[aria-invalid=true]')) { return 'Benutzername oder Passwort ist falsch'; }"
      + "return Array.from(document.querySelectorAll('main [role=alert]')).map(function(e) { return e.innerText.trim(); }).filter(Boolean).join(' ');";

   /** arguments: Adresse, Methode, Inhalt. Liefert Status und Antwort. */
   static final String JS_ABRUF = "var fertig = arguments[arguments.length - 1];"
      + "fetch(arguments[0], {method: arguments[1], headers: {'Content-Type': 'application/json'}, body: arguments[2] || undefined})"
      + ".then(function(a) { return a.text().then(function(t) { fertig([a.status, t]); }); })"
      + ".catch(function(f) { fertig([0, String(f)]); });";

   private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
   /** Antwort von {@link #JS_FEHLER}, wenn das Feld für den SMS-Code als falsch markiert ist. */
   private static final String FALSCHER_CODE = "SMS";
   private static final int ABRUF_VERSUCHE = 3;
   private static final Pattern FELDNAME = Pattern.compile("\"([A-Za-z_]{1,40})\"\\s*:");

   private final WebDriver browser;
   private final String basis;
   private final Consumer<String> protokoll;

   /** Fragt den Nutzer nach dem SMS-Code. */
   interface CodeAbfrage {
      String frage(String text) throws Exception;
   }

   /** Status und Text einer Antwort der Bank. */
   record Antwort(long status, String text) {
   }

   NeuesPortal(WebDriver browser, String basis, Consumer<String> protokoll) {
      this.browser = browser;
      this.basis = basis;
      this.protokoll = protokoll;
   }

   void anmelden(String benutzername, String passwort, CodeAbfrage codeAbfrage) throws Exception {
      browser.get(basis + ANMELDEN);
      try {
         warten(45L).until(ExpectedConditions.elementToBeClickable(PASSWORT));
      } catch (TimeoutException keinFormular) {
         throw new Exception("Die Anmeldeseite der Bank zeigt kein Anmeldeformular. " + EntwicklerHinweis.TEXT, keinFormular);
      }

      Formularfelder.fuelle(() -> browser.findElement(BENUTZERNAME), "Benutzername", benutzername, this::lehneCookiesAb);
      Formularfelder.fuelle(() -> browser.findElement(PASSWORT), "Passwort", passwort, this::lehneCookiesAb);
      String davor = fehler();
      Formularfelder.klicke(browser, browser.findElement(WEITER));

      try {
         warten(90L).until(b -> !neuerFehler(davor).isEmpty() || vorhanden(SMS_CODE) || !vorhanden(PASSWORT) && istAngemeldet());
      } catch (TimeoutException keineAntwort) {
         throw new Exception("Die Bank hat nach dem Absenden der Anmeldedaten nicht reagiert. " + EntwicklerHinweis.TEXT, keineAntwort);
      }

      if (vorhanden(SMS_CODE)) {
         bestaetigeMitCode(codeAbfrage);
      } else if (!neuerFehler(davor).isEmpty()) {
         throw new Exception("Meldung der Bank bei der Anmeldung: " + neuerFehler(davor));
      }
   }

   private void bestaetigeMitCode(CodeAbfrage codeAbfrage) throws Exception {
      String text = "Die Ayvens Bank hat einen einmaligen Code (TAN) per SMS an Ihre hinterlegte Mobilfunknummer geschickt. Bitte geben Sie ihn hier ein.";
      String hinweis = "";
      for (int versuch = 0; versuch < SMS_VERSUCHE; versuch++) {
         String code = codeAbfrage.frage(hinweis + text);
         Formularfelder.fuelle(() -> browser.findElement(SMS_CODE), "SMS-Code", code.trim(), this::lehneCookiesAb);
         String davor = fehler();
         Formularfelder.klicke(browser, browser.findElement(SMS_WEITER));
         warteAufEndeDerMeldung();
         try {
            warten(60L).until(b -> FALSCHER_CODE.equals(fehler()) || !neuerFehler(davor).isEmpty() || istAngemeldet());
         } catch (TimeoutException keineAntwort) {
            throw new Exception("Die Bank hat auf den SMS-Code nicht reagiert. " + EntwicklerHinweis.TEXT, keineAntwort);
         }
         if (istAngemeldet()) {
            return;
         }
         if (!FALSCHER_CODE.equals(fehler())) {
            throw new Exception("Meldung der Bank zum SMS-Code: " + neuerFehler(davor));
         }
         hinweis = "Der eingegebene Code war falsch.\n\n";
      }
      throw new Exception("Der SMS-Code wurde " + SMS_VERSUCHE + "-mal falsch eingegeben");
   }

   /** Die Markierung eines falschen Codes verschwindet erst, wenn die Seite den nächsten prüft. */
   private void warteAufEndeDerMeldung() {
      try {
         warten(5L).until(b -> !FALSCHER_CODE.equals(fehler()));
      } catch (TimeoutException bleibt) {
         Logger.debug("[WebSync:LeasePlanBank] Meldung zum SMS-Code steht noch auf der Seite");
      }
   }

   /** Ob Benutzername, Passwort und SMS-Code bestätigt sind. */
   boolean istAngemeldet() {
      return istBestaetigt(rufe(SITZUNG, "GET", "").text());
   }

   static boolean istBestaetigt(String sitzung) {
      try {
         JSONObject nutzer = sitzung.startsWith("{") ? new JSONObject(sitzung).optJSONObject("user") : null;
         return nutzer != null && nutzer.optBoolean("isOtpVerified");
      } catch (JSONException keineSitzung) {
         return false;
      }
   }

   double saldo(String kontonummer) throws Exception {
      return saldo(hole(KONTO), kontonummer, protokoll);
   }

   List<ArrayList<Object>> umsaetze(LocalDate von, String kontonummer) throws Exception {
      return umsaetze(hole(UMSAETZE), von, kontonummer);
   }

   void abmelden() throws Exception {
      Antwort antwort = rufe(ABMELDEN, "POST", "{}");
      browser.manage().deleteAllCookies();
      if (antwort.status() < 200L || antwort.status() >= 300L) {
         throw new Exception("Die Bank hat die Abmeldung nicht bestätigt (Status " + antwort.status() + ")");
      }
   }

   private String hole(String adresse) throws Exception {
      Antwort antwort = rufe(adresse, "GET", "");
      if (antwort.status() != 200L) {
         throw new Exception(
            "Die Bank hat die Kontodaten nicht geliefert (" + adresse + ", Status " + antwort.status()
               + "). Bitte melden Sie sich einmal im Browser unter " + basis
               + " an und prüfen Sie, ob die Bank dort eine Bestätigung oder ein neues Passwort verlangt."
         );
      }
      return antwort.text();
   }

   private Antwort rufe(String adresse, String methode, String inhalt) {
      for (int versuch = 1;; versuch++) {
         try {
            Object ergebnis = ((JavascriptExecutor) browser).executeAsyncScript(JS_ABRUF, adresse, methode, inhalt);
            if (ergebnis instanceof List<?> teile && teile.size() == 2 && teile.get(0) instanceof Number status) {
               return new Antwort(status.longValue(), String.valueOf(teile.get(1)));
            }
            return new Antwort(0L, "");
         } catch (JavascriptException seitenwechsel) {
            // Nach der Anmeldung lädt die Bank die Übersicht; ein Abruf in diesem Moment bricht ab
            if (versuch == ABRUF_VERSUCHE) {
               throw seitenwechsel;
            }
         }
      }
   }

   /** Saldo des Tagesgeldkontos. Beträge in „Sparzielen“ gehören nicht dazu, ihre Umsätze liefert die Bank getrennt. */
   static double saldo(String json, String kontonummer, Consumer<String> protokoll) throws Exception {
      JSONArray konten;
      try {
         konten = new JSONObject(json).getJSONArray("accounts");
         if (konten.isEmpty()) {
            throw new Exception("Die Bank zeigt zu dieser Anmeldung kein Tagesgeldkonto");
         }
         // Die Umsatzseite der Bank gehört immer zum ersten Konto
         JSONObject konto = konten.getJSONObject(0);
         if (!enthaelt(konto, kontonummer)) {
            if (konten.length() > 1) {
               throw new Exception("Die Bank zeigt mehrere Tagesgeldkonten, das erste passt nicht zur Kontonummer in Hibiscus. " + EntwicklerHinweis.TEXT);
            }
            protokoll.accept("Hinweis: Die Bank nennt zum Tagesgeldkonto nicht die Kontonummer aus Hibiscus. Es wird das einzige Konto dieser Anmeldung abgerufen.");
         }
         return konto.getDouble("amount");
      } catch (JSONException anders) {
         throw unbekannterAufbau("Kontodaten", json, anders);
      }
   }

   private static boolean enthaelt(JSONObject konto, String kontonummer) {
      return !kontonummer.isBlank() && konto.toMap().values().stream()
         .anyMatch(wert -> String.valueOf(wert).replaceAll("[^A-Za-z0-9]", "").endsWith(kontonummer.replaceAll("\\s", "")));
   }

   /** Umsätze ab dem angegebenen Tag in der Form, die StatementWorker und DataWorker erwarten. */
   static List<ArrayList<Object>> umsaetze(String json, LocalDate von, String kontonummer) throws Exception {
      List<ArrayList<Object>> zeilen = new ArrayList<>();
      try {
         JSONArray umsaetze = new JSONArray(json);
         for (int i = 0; i < umsaetze.length(); i++) {
            JSONObject umsatz = umsaetze.getJSONObject(i);
            LocalDate tag = tag(umsatz.getString("date"));
            if (!tag.isBefore(von)) {
               zeilen.add(zeile(umsatz, tag, kontonummer, i + 1));
            }
         }
      } catch (JSONException | DateTimeParseException anders) {
         throw unbekannterAufbau("Umsätze", json, anders);
      }
      return zeilen;
   }

   private static ArrayList<Object> zeile(JSONObject umsatz, LocalDate tag, String kontonummer, int nummer) throws Exception {
      String zweck = umsatz.optString("description").replaceAll("<.*?>", "").replaceAll("\\s+", " ").trim();
      String gegenkonto = umsatz.optString("reference").replaceAll("\\s+", "");
      if (!kontonummer.isBlank() && gegenkonto.endsWith(kontonummer)) {
         gegenkonto = "";
      }
      boolean istIban = gegenkonto.matches("[A-Z]{2}\\d{2}[A-Z0-9]{10,30}");
      boolean istDeutsch = istIban && gegenkonto.startsWith("DE") && gegenkonto.length() == 22;

      ArrayList<Object> zeile = new ArrayList<>();
      zeile.add(SysUtils.getDate(tag.getYear(), tag.getMonthValue() - 1, tag.getDayOfMonth()));
      zeile.add(SysUtils.getDate(tag.getYear(), tag.getMonthValue() - 1, tag.getDayOfMonth()));
      zeile.add(umsatz.getDouble("amount"));
      zeile.add(0.0); // Zwischensaldo
      zeile.add("EUR");
      zeile.add(zweck.contains("Zins") ? "Zinszahlung" : "Überweisung");
      zeile.add(zweck);
      zeile.add(istIban ? gegenkonto : "");
      zeile.add(""); // BIC
      zeile.add(""); // Name des Gegenkontos
      zeile.add(istDeutsch ? gegenkonto.substring(12) : istIban ? "" : gegenkonto);
      zeile.add(istDeutsch ? gegenkonto.substring(4, 12) : "");
      zeile.addAll(List.of("", "", "", "", "", "")); // Kommentar, Primanota, Kunden-, EndToEnd-, Mandatsreferenz, Transaktions-ID
      zeile.add(nummer);
      zeile.add(Boolean.FALSE);
      return zeile;
   }

   /** Zeitpunkte mit Zeitzone werden wie auf der Seite in deutscher Zeit angezeigt, sonst zählt das Datum. */
   static LocalDate tag(String text) {
      if (text.matches(".*T.*(Z|[+-]\\d{2}:\\d{2})")) {
         return OffsetDateTime.parse(text).atZoneSameInstant(BERLIN).toLocalDate();
      }
      return LocalDate.parse(text.substring(0, Math.min(10, text.length())));
   }

   /** Nennt nur die Namen der Felder, keine Inhalte, damit die Meldung in ein Issue kopiert werden kann. */
   private static Exception unbekannterAufbau(String was, String json, Exception ursache) {
      List<String> felder = FELDNAME.matcher(json).results().map(NeuesPortal::feldname).distinct().limit(40L).toList();
      Logger.debug("[WebSync:LeasePlanBank] Aufbau nicht erkannt: " + ursache.getClass().getSimpleName());
      return new Exception(was + " der Bank sind anders aufgebaut als erwartet (Felder: " + String.join(", ", felder) + "). " + EntwicklerHinweis.TEXT);
   }

   private static String feldname(MatchResult treffer) {
      return treffer.group(1);
   }

   private void lehneCookiesAb() {
      ((JavascriptExecutor) browser).executeScript(JS_COOKIES_ABLEHNEN);
   }

   private String fehler() {
      return String.valueOf(((JavascriptExecutor) browser).executeScript(JS_FEHLER));
   }

   private String neuerFehler(String davor) {
      String fehler = fehler();
      return fehler.equals(davor) ? "" : fehler;
   }

   private boolean vorhanden(By stelle) {
      return !browser.findElements(stelle).isEmpty();
   }

   private FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
