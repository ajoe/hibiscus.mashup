/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Schließen des Einwilligungs-Overlays auf der Advanzia-Anmeldeseite
 * (Issue #2) mit einer nachgebauten Seite statt eines Browsers. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class EinwilligungsOverlayTest {

   /** Ein Element der nachgebauten Seite. */
   private static final class Element {
      boolean sichtbar;
      boolean veraltet;
      int klicks;
      Runnable beimKlick = () -> { };

      Element(boolean sichtbar) {
         this.sichtbar = sichtbar;
      }

      WebElement alsWebElement() {
         return (WebElement) Proxy.newProxyInstance(
            WebElement.class.getClassLoader(), new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
               switch (methode.getName()) {
                  case "isDisplayed":
                     if (this.veraltet) {
                        throw new StaleElementReferenceException("nicht mehr in der Seite");
                     }
                     return this.sichtbar;
                  case "isEnabled":
                     return true;
                  case "click":
                     this.klicks++;
                     this.beimKlick.run();
                     return null;
                  case "hashCode":
                     return System.identityHashCode(proxy);
                  case "equals":
                     return proxy == args[0];
                  case "toString":
                     return "Element(sichtbar=" + this.sichtbar + ")";
                  default:
                     throw new UnsupportedOperationException(methode.getName());
               }
            });
      }
   }

   /** Nachgebaute Seite: CSS-Selektor des Plugins -> Treffer in Dokumentreihenfolge. */
   private static final class Seite {
      final Map<String, List<Element>> treffer = new LinkedHashMap<>();
      int skripte;

      Seite mit(String selektor, Element... elemente) {
         this.treffer.computeIfAbsent(selektor, s -> new ArrayList<>()).addAll(List.of(elemente));
         return this;
      }

      WebDriver alsWebDriver() {
         return (WebDriver) Proxy.newProxyInstance(
            WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class, JavascriptExecutor.class}, (proxy, methode, args) -> {
               switch (methode.getName()) {
                  case "findElements":
                     String selektor = ((By) args[0]).toString().replaceFirst("^By\\.cssSelector: ", "");
                     List<WebElement> ergebnis = new ArrayList<>();
                     for (Element element : this.treffer.getOrDefault(selektor, List.of())) {
                        ergebnis.add(element.alsWebElement());
                     }
                     return ergebnis;
                  case "executeScript":
                     this.skripte++;
                     this.treffer.getOrDefault(WebUtils.PPMS_OVERLAY_PATH, List.of()).forEach(e -> e.sichtbar = false);
                     return 1L;
                  case "hashCode":
                     return System.identityHashCode(proxy);
                  case "equals":
                     return proxy == args[0];
                  case "toString":
                     return "Seite";
                  default:
                     throw new UnsupportedOperationException(methode.getName());
               }
            });
      }
   }

   @Test
   void sichtbaresElementPrueftAlleTrefferNichtNurDenErsten() {
      Element unsichtbar = new Element(false);
      Element veraltet = new Element(true);
      veraltet.veraltet = true;
      Element sichtbar = new Element(true);
      WebDriver driver = new Seite().mit("#x", unsichtbar, veraltet, sichtbar).alsWebDriver();

      WebElement gefunden = WebUtils.sichtbaresElement(driver, "#x");
      gefunden.click();

      assertEquals(1, sichtbar.klicks);
      assertNull(WebUtils.sichtbaresElement(driver, "#nichts"));
   }

   @Test
   void klicktAlleAblehnenAuchWennErsterOverlayTrefferUnsichtbarIst() throws Exception {
      Element unsichtbaresOverlay = new Element(false);
      Element sichtbaresOverlay = new Element(true);
      Element ablehnen = new Element(true);
      ablehnen.beimKlick = () -> sichtbaresOverlay.sichtbar = false;
      Element zustimmen = new Element(true);
      Seite seite = new Seite()
         .mit(WebUtils.PPMS_OVERLAY_PATH, unsichtbaresOverlay, sichtbaresOverlay)
         .mit(WebUtils.PPMS_ABLEHNEN_KNOPF_PATH, ablehnen)
         .mit("#ppms_cm_agree-to-all, button.ppms_cm_agree-to-all", zustimmen);

      WebUtils.schliesseEinwilligungsOverlay(seite.alsWebDriver(), "Kreditkarte", 1L);

      assertEquals(1, ablehnen.klicks);
      assertEquals(0, zustimmen.klicks, "„Alle zustimmen“ darf nie geklickt werden");
      assertFalse(sichtbaresOverlay.sichtbar);
      assertEquals(0, seite.skripte, "nach erfolgreicher Ablehnung kein JavaScript");
   }

   @Test
   void ohneSichtbaresOverlayPassiertNichts() throws Exception {
      Element ablehnen = new Element(true);
      Seite seite = new Seite()
         .mit(WebUtils.PPMS_OVERLAY_PATH, new Element(false))
         .mit(WebUtils.PPMS_ABLEHNEN_KNOPF_PATH, ablehnen);

      WebUtils.schliesseEinwilligungsOverlay(seite.alsWebDriver(), "Kreditkarte", 0L);

      assertEquals(0, ablehnen.klicks);
      assertEquals(0, seite.skripte);
   }

   @Test
   void ohneAblehnenKnopfWirdDasOverlayPerJavaScriptAusgeblendet() throws Exception {
      Element overlay = new Element(true);
      Element zustimmen = new Element(true);
      Seite seite = new Seite()
         .mit(WebUtils.PPMS_OVERLAY_PATH, overlay)
         .mit("#ppms_cm_agree-to-all, button.ppms_cm_agree-to-all", zustimmen);

      WebUtils.schliesseEinwilligungsOverlay(seite.alsWebDriver(), "Kreditkarte", 0L);

      assertEquals(1, seite.skripte);
      assertEquals(0, zustimmen.klicks);
      assertFalse(overlay.sichtbar);
   }

   @Test
   void selektorenNennenAblehnenUndKeinenZustimmenKnopf() {
      assertTrue(WebUtils.PPMS_ABLEHNEN_KNOPF_PATH.contains("#ppms_cm_reject-all"));
      assertFalse(WebUtils.PPMS_ABLEHNEN_KNOPF_PATH.contains("agree"));
      assertEquals(5L, WebUtils.PPMS_WART_SECONDS);
   }
}
