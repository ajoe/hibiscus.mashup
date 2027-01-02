/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für den gemeinsamen Ablauf in BrowserAbruf, ohne Browser und Bank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;

class BrowserAbrufTest {
   private final List<String> schritte = new ArrayList<>();
   private String fehlerBei = "";
   private Exception fehler = new Exception("Seite umgebaut");

   private static <T> T ersatz(Class<T> art, InvocationHandler verhalten) {
      return art.cast(Proxy.newProxyInstance(BrowserAbrufTest.class.getClassLoader(), new Class<?>[]{art}, verhalten));
   }

   private void schritt(String name) throws Exception {
      schritte.add(name);
      if (name.equals(fehlerBei)) {
         throw fehler;
      }
   }

   private void rufeAb() throws ApplicationException {
      Konto konto = ersatz(Konto.class, (proxy, methode, args) -> null);
      ProgressMonitor monitor = ersatz(ProgressMonitor.class, (proxy, methode, args) -> {
         if ("setPercentComplete".equals(methode.getName()) && (Integer)args[0] == 100) {
            schritte.add("fertig");
         }
         return methode.getReturnType() == int.class ? 0 : null;
      });
      new Probe().run(konto, monitor, true, true);
   }

   private List<String> schritteBeiFehler(String schritt) {
      fehlerBei = schritt;
      ApplicationException gemeldet = assertThrows(ApplicationException.class, this::rufeAb);
      assertEquals(fehler.getMessage(), gemeldet.getMessage());
      assertSame(fehler, gemeldet.getCause());
      return schritte;
   }

   @Test
   void ohneFehler() throws Exception {
      rufeAb();
      assertEquals(List.of("starten", "anmelden", "lesen", "abmelden", "importieren Auszug", "beenden", "Zwischenspeicher leeren", "fertig"), schritte);
   }

   @Test
   void browserStartetNicht() {
      assertEquals(List.of("starten", "Support-Paket", "Zwischenspeicher leeren", "fertig"), schritteBeiFehler("starten"));
   }

   /** Ohne Anmeldung gibt es nichts abzumelden. */
   @Test
   void anmeldungScheitert() {
      assertEquals(
         List.of("starten", "anmelden", "Bildschirmfoto", "Passwort vergessen", "Support-Paket", "beenden", "Zwischenspeicher leeren", "fertig"), schritteBeiFehler("anmelden")
      );
   }

   /** Das Bildschirmfoto braucht die Seite mit dem Fehler, also vor der Abmeldung. */
   @Test
   void lesenScheitert() {
      assertEquals(
         List.of("starten", "anmelden", "lesen", "Bildschirmfoto", "Passwort vergessen", "abmelden", "Support-Paket", "beenden", "Zwischenspeicher leeren", "fertig"),
         schritteBeiFehler("lesen")
      );
   }

   @Test
   void importScheitert() {
      assertEquals(
         List.of("starten", "anmelden", "lesen", "abmelden", "importieren Auszug", "Support-Paket", "beenden", "Zwischenspeicher leeren", "fertig"),
         schritteBeiFehler("importieren Auszug")
      );
   }

   /** Nach „Abbrechen“ ist weder das Passwort falsch noch die Seite umgebaut. */
   @Test
   void abbruchDurchDenNutzer() {
      fehler = new Exception("OperationCanceled: vom Nutzer abgebrochen");
      assertEquals(List.of("starten", "anmelden", "beenden", "Zwischenspeicher leeren", "fertig"), schritteBeiFehler("anmelden"));
   }

   /** Die Umsätze sind schon gelesen, sie werden trotzdem importiert. */
   @Test
   void abmeldungScheitert() {
      fehlerBei = "abmelden";
      assertDoesNotThrow(this::rufeAb);
      assertEquals(List.of("starten", "anmelden", "lesen", "abmelden", "importieren Auszug", "beenden", "Zwischenspeicher leeren", "fertig"), schritte);
   }

   @Test
   void fehlerOhneMeldung() {
      fehler = new NullPointerException();
      assertEquals(
         List.of("starten", "anmelden", "Bildschirmfoto", "Passwort vergessen", "Support-Paket", "beenden", "Zwischenspeicher leeren", "fertig"), schritteBeiFehler("anmelden")
      );
   }

   private final class Probe extends BrowserAbruf<String> {
      @Override
      public String getShortName() {
         return "Probe";
      }

      @Override
      public String getLongName() {
         return "Probebank";
      }

      @Override
      public String getLogoPath() {
         return "";
      }

      @Override
      protected WebDriver starteBrowser() throws Exception {
         schritt("starten");
         return ersatz(WebDriver.class, (proxy, methode, args) -> null);
      }

      @Override
      protected void anmelden(WebDriver browser, Konto konto, ProgressMonitor monitor) throws Exception {
         schritt("anmelden");
      }

      @Override
      protected String lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
         schritt("lesen");
         return "Auszug";
      }

      @Override
      protected void importiere(String auszug, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception {
         schritt("importieren " + auszug);
      }

      @Override
      protected void abmelden(WebDriver browser) throws Exception {
         schritt("abmelden");
      }

      @Override
      void vergissPasswort(Konto konto, ProgressMonitor monitor) {
         schritte.add("Passwort vergessen");
      }

      @Override
      void erstelleBildschirmfoto(WebDriver browser, Konto konto, ProgressMonitor monitor) {
         schritte.add("Bildschirmfoto");
      }

      @Override
      void erstelleSupportPaket(WebDriver browser, Konto konto, ProgressMonitor monitor, Exception fehlerDesAbrufs) {
         schritte.add("Support-Paket");
      }

      @Override
      void leereZwischenspeicher() { // SysUtils braucht ein laufendes Jameica
         schritte.add("Zwischenspeicher leeren");
      }

      @Override
      void beende(WebDriver browser) {
         schritte.add("beenden"); // das Original beendet auch fremde Browser-Treiber (killall)
      }
   }
}
