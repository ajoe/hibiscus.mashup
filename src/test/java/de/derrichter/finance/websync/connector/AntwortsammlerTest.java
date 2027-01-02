/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test für das Sammeln fertig geladener Antworten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.HasCdp;
import org.openqa.selenium.logging.LogEntries;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.Logs;

class AntwortsammlerTest {
   private final List<LogEntry> protokoll = new ArrayList<>();
   private final Antwortsammler sammler = new Antwortsammler(browser(), adresse -> adresse.contains("/umsaetze"));

   /** Ein Browser, der nur sein Protokoll (beim Lesen geleert) und die Inhalte der Antworten kennt. */
   private WebDriver browser() {
      Logs logs = ersatz(Logs.class, (name, werte) -> {
         LogEntries eintraege = new LogEntries(new ArrayList<>(protokoll));
         protokoll.clear();
         return eintraege;
      });
      WebDriver.Options optionen = ersatz(WebDriver.Options.class, (name, werte) -> logs);
      return (WebDriver) Proxy.newProxyInstance(
         getClass().getClassLoader(), new Class<?>[]{WebDriver.class, HasCdp.class},
         (p, methode, werte) -> "manage".equals(methode.getName()) ? optionen : Map.of("body", "Inhalt " + ((Map<?, ?>) werte[1]).get("requestId"))
      );
   }

   private interface Aufruf {
      Object antwort(String name, Object... werte);
   }

   private <T> T ersatz(Class<T> art, Aufruf aufruf) {
      return art.cast(Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{art}, (p, methode, werte) -> aufruf.antwort(methode.getName(), werte)));
   }

   private void ereignis(String art, String werte) {
      protokoll.add(new LogEntry(Level.INFO, 0L, "{\"message\":{\"method\":\"Network." + art + "\",\"params\":" + werte.replace('\'', '"') + "}}"));
   }

   private void anfrage(String kennung, String methode, String adresse) {
      ereignis("requestWillBeSent", "{'requestId':'" + kennung + "','request':{'method':'" + methode + "','url':'" + adresse + "','postData':'von " + kennung + "'}}");
   }

   @Test
   void wartetUeberMehrereAufrufeAufDasEnde() {
      anfrage("1", "POST", "https://bank.example/umsaetze");
      ereignis("responseReceived", "{'requestId':'1','response':{'status':200}}");
      assertTrue(sammler.neue().isEmpty(), "noch nicht vollständig geladen");

      ereignis("loadingFinished", "{'requestId':'1'}");
      List<Antwortsammler.Antwort> fertige = sammler.neue();

      assertEquals(1, fertige.size());
      assertEquals("von 1", fertige.get(0).anfrage());
      assertEquals("Inhalt 1", fertige.get(0).antwort().getBody());
      assertEquals(200, fertige.get(0).antwort().getStatus());
      assertEquals("POST", fertige.get(0).antwort().getMethod());
      assertTrue(sammler.neue().isEmpty(), "jede Antwort nur einmal");
   }

   @Test
   void uebergehtFremdeAbgebrocheneUndVorabAnfragen() {
      anfrage("1", "GET", "https://bank.example/bild.png");
      anfrage("2", "OPTIONS", "https://bank.example/umsaetze");
      anfrage("3", "POST", "https://bank.example/umsaetze");
      ereignis("loadingFailed", "{'requestId':'3'}");
      for (String kennung : List.of("1", "2", "3")) {
         ereignis("loadingFinished", "{'requestId':'" + kennung + "'}");
      }

      assertTrue(sammler.neue().isEmpty());
   }
}
