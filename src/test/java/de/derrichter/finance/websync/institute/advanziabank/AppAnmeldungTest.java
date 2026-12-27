/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.20): Tests für die App-Authentifizierung der Advanzia-Anmeldung (erfundene Werte).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.Test;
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

   @Test
   void liestDreistelligenAbgleichcode() throws Exception {
      assertEquals("123", WebUtils.leseAppCode(List.of(element("1"), element("2"), element("3"))));
      Exception fehler = assertThrows(
         Exception.class,
         () -> WebUtils.leseAppCode(List.of(element("1"), element("X"), element("3")))
      );
      assertEquals("App confirmation code has an unexpected format.", fehler.getMessage());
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
