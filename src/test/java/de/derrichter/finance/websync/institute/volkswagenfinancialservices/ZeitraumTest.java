/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Setzen des Abrufzeitraums bei der Volkswagen Bank. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class ZeitraumTest {
   private static final String BLZ = "27020000";
   private static final String FELD = "//input[@id='range']";

   private final List<String> eingaben = new ArrayList<>();

   private static WebElement element(String eigenschaft, String inhalt) {
      return (WebElement) Proxy.newProxyInstance(
         WebElement.class.getClassLoader(), new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
            if (methode.getName().equals("getDomProperty") && args[0].equals(eigenschaft)) {
               return inhalt;
            }
            throw new UnsupportedOperationException(methode.getName());
         });
   }

   /** Nachgebaute Seite: {@code meldung} liefert zum Zeitraum die Fehlermeldung, {@code feldInhalt} den Wert im Feld. */
   private WebDriver seite(Function<String, String> meldung, Function<String, String> feldInhalt) {
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class, JavascriptExecutor.class}, (proxy, methode, args) -> {
            String letzte = eingaben.isEmpty() ? "" : eingaben.get(eingaben.size() - 1);
            switch (methode.getName()) {
               case "executeScript":
                  eingaben.add((String) ((Object[]) args[1])[1]);
                  return null;
               case "findElement":
                  return element("value", feldInhalt.apply(letzte));
               case "findElements":
                  String text = meldung.apply(letzte);
                  return text.isEmpty() ? List.of() : List.of(element("textContent", text));
               default:
                  throw new UnsupportedOperationException(methode.getName());
            }
         });
   }

   @Test
   void uebernommenerZeitraum() throws Exception {
      WebDriver seite = seite(zeitraum -> "", zeitraum -> zeitraum);
      assertEquals("05.10.2025", WebUtils.setzeZeitraum(seite, BLZ, FELD, "05.10.2025", "20.12.2026"));
      assertEquals(List.of("05.10.2025 bis 20.12.2026"), eingaben);
   }

   @Test
   void zuFruehesDatumWirdAngepasst() throws Exception {
      WebDriver seite = seite(
         zeitraum -> zeitraum.startsWith("20.12.2025")
            ? ""
            : "Umsätze vor dem 20.12.2025 stehen nicht zur Verfügung. Bitte korrigieren Sie Ihre Eingabe.",
         zeitraum -> zeitraum);
      assertEquals("20.12.2025", WebUtils.setzeZeitraum(seite, BLZ, FELD, "26.09.2025", "20.12.2026"));
      assertEquals(List.of("26.09.2025 bis 20.12.2026", "20.12.2025 bis 20.12.2026"), eingaben);
   }

   @Test
   void nichtUebernommenerZeitraumBrichtAb() {
      WebDriver pflichtfeld = seite(zeitraum -> "Pflichtfelder müssen ausgefüllt werden", zeitraum -> "");
      Exception fehler = assertThrows(Exception.class, () -> WebUtils.setzeZeitraum(pflichtfeld, BLZ, FELD, "05.12.2026", "20.12.2026"));
      assertTrue(fehler.getMessage().contains("Pflichtfelder"), fehler.getMessage());

      WebDriver leer = seite(zeitraum -> "", zeitraum -> "");
      assertThrows(Exception.class, () -> WebUtils.setzeZeitraum(leer, BLZ, FELD, "05.12.2026", "20.12.2026"));
   }

   @Test
   void wiederholteMeldungFuehrtNichtZurEndlosschleife() {
      WebDriver seite = seite(zeitraum -> "Umsätze vor dem 20.12.2025 stehen nicht zur Verfügung.", zeitraum -> zeitraum);
      assertThrows(Exception.class, () -> WebUtils.setzeZeitraum(seite, BLZ, FELD, "26.09.2025", "20.12.2026"));
      assertEquals(2, eingaben.size());
   }
}
