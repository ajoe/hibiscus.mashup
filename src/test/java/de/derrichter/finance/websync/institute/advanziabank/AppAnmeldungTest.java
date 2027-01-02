/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Tests für die App-Authentifizierung der Advanzia-Anmeldung (erfundene Werte).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class AppAnmeldungTest {

   private static WebElement element(String text) {
      return (WebElement) Proxy.newProxyInstance(
         WebElement.class.getClassLoader(),
         new Class<?>[]{WebElement.class},
         (proxy, methode, args) -> {
            if ("getText".equals(methode.getName())) {
               return text;
            }
            throw new UnsupportedOperationException(methode.getName());
         }
      );
   }

   private static WebDriver seite(String adresse, String text, String... ziffern) {
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(),
         new Class<?>[]{WebDriver.class},
         (proxy, methode, args) -> switch (methode.getName()) {
            case "getCurrentUrl" -> adresse;
            case "findElement" -> element(text);
            case "findElements" -> List.of(ziffern).stream().map(AppAnmeldungTest::element).toList();
            case "toString" -> "Testseite";
            default -> throw new UnsupportedOperationException(methode.getName());
         }
      );
   }

   @Test
   void wartetAufDenCodeUndMeldetFehlerDerBank() throws Exception {
      String anmeldung = "https://id.beispiel.invalid/login";
      assertEquals("407", WebUtils.warteAufAppCode(seite(anmeldung, "Code vergleichen", "4", "0", "7"), 1L));

      Exception ohneAnfrage = assertThrows(Exception.class, () -> WebUtils.warteAufAppCode(seite(anmeldung, "Code kann nicht gefunden werden"), 1L));
      assertEquals("Die Anmeldung per App ist fehlgeschlagen. Meldung der Bank: Code kann nicht gefunden werden", ohneAnfrage.getMessage());

      Exception ohneCode = assertThrows(Exception.class, () -> WebUtils.warteAufAppCode(seite(anmeldung, "Bitte warten"), 0L));
      assertEquals(
         "Nach der Auswahl 'Authentifizierung über App' wurde kein Code zum Vergleichen angezeigt. " + EntwicklerHinweis.TEXT,
         ohneCode.getMessage()
      );
   }

   @Test
   void freigabeAblehnungUndAblaufInDerApp() {
      String anmeldung = "https://id.beispiel.invalid/login";
      assertDoesNotThrow(() -> WebUtils.warteAufAppFreigabe(seite("https://portal.beispiel.invalid/", "Willkommen"), 1L, () -> false));

      Exception abgelehnt = assertThrows(Exception.class, () -> WebUtils.warteAufAppFreigabe(seite(anmeldung, "Hinweis\nLogin abgebrochen"), 1L, () -> false));
      assertEquals("Die Anmeldung per App ist fehlgeschlagen. Meldung der Bank: Login abgebrochen", abgelehnt.getMessage());

      Exception abgelaufen = assertThrows(Exception.class, () -> WebUtils.warteAufAppFreigabe(seite(anmeldung, "Sitzung wurde beendet"), 1L, () -> false));
      assertEquals("Die Anmeldung per App ist fehlgeschlagen. Meldung der Bank: Sitzung wurde beendet", abgelaufen.getMessage());

      Exception keineAntwort = assertThrows(Exception.class, () -> WebUtils.warteAufAppFreigabe(seite(anmeldung, "Gerät überprüfen"), 0L, () -> false));
      assertEquals("Die Anmeldung wurde nicht innerhalb von 3 Minuten in der App freigegeben.", keineAntwort.getMessage());
   }

   @Test
   void abbrechenBeendetDasWartenAberNichtEineFertigeAnmeldung() throws Exception {
      String anmeldung = "https://id.beispiel.invalid/login";
      Exception abbruch = assertThrows(Exception.class, () -> WebUtils.warteAufAppFreigabe(seite(anmeldung, "Gerät überprüfen"), 5L, () -> true));
      assertEquals("Warten auf die Freigabe in der App durch Benutzer abgebrochen (OperationCanceledException)", abbruch.getMessage());
      assertDoesNotThrow(() -> WebUtils.warteAufAppFreigabe(seite("https://portal.beispiel.invalid/", "Willkommen"), 1L, () -> true));
   }

   @Test
   void hinweisNenntDenCodeNurWennErBekanntIst() {
      assertTrue(WebUtils.appHinweis("407").contains("\n\n407\n\n"));
      assertFalse(WebUtils.appHinweis(null).contains("null"));
   }

   @Test
   void liestDreistelligenAbgleichcode() throws Exception {
      assertEquals("123", WebUtils.leseAppCode(List.of("1", "2", "3")));
      Exception fehler = assertThrows(
         Exception.class,
         () -> WebUtils.leseAppCode(List.of("1", "X", "3"))
      );
      assertEquals("Der Code zum Vergleichen mit der App ist nicht lesbar. " + EntwicklerHinweis.TEXT, fehler.getMessage());
   }

   @Test
   void standardIstSmsUndUnbekannterWertFaelltAufSmsZurueck() {
      assertEquals(WebUtils.LoginMethode.SMS, WebUtils.LoginMethode.ausWert(null));
      assertEquals(WebUtils.LoginMethode.SMS, WebUtils.LoginMethode.ausWert("unbekannt"));
      assertEquals(WebUtils.LoginMethode.APP, WebUtils.LoginMethode.ausWert(" app "));
      assertEquals("SMS-Versand", WebUtils.LoginMethode.SMS.toString());
      assertEquals("Authentifizierung über App", WebUtils.LoginMethode.APP.toString());
   }
}
