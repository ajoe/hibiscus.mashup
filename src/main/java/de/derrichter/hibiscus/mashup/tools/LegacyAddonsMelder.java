/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.13): meldet die früheren Add-ons „hibiscus.scripting.*“, die seit dem Fork nicht mehr nötig
 * sind und mit ihren älteren Bibliotheken im gemeinsamen Jameica-Classloader die dieses Plugins
 * verdecken können. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.tools;

import de.willuhn.jameica.plugin.Version;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Bis hibiscus.mashup 0.9.48 kamen Selenium, HtmlUnit und POI aus eigenen Add-on-Plugins
 * (hibiscus.scripting.selenium, hibiscus.scripting.htmlunit, hibiscus.scripting.poi und weitere).
 * In diesem Fork steckt alles in lib/ des Plugins; die Add-ons werden nicht mehr gebraucht.
 *
 * Sind sie noch installiert, liegen dieselben Klassen zweimal im gemeinsamen Jameica-Classloader und
 * es kann die ältere Fassung aus dem Add-on gewinnen (README, „Voraussetzungen“). Dieses Plugin meldet
 * die Funde deshalb beim Start im Log und zeigt sie im Diagnose-Bericht an (Issue #19).
 *
 * Entfernt werden sie weiterhin von Hand (Datei -> Einstellungen -> Plugins): Anders als beim früheren
 * Plugin finance.websync ({@link LegacyWebsyncRemover}) gehören die Add-ons einem anderen Anbieter und
 * enthalten keine Duplikate der Plugin-Klassen – ein automatischer Löschvorgang wäre hier zu viel.
 */
public final class LegacyAddonsMelder {

   /** Namensanfang aller früheren Add-ons. */
   public static final String ADDON_PRAEFIX = "hibiscus.scripting.";

   /**
    * Add-ons mit Bibliotheken, die dieselben Klassen enthalten wie die dieses Plugins. Sie können dessen
    * neuere Fassungen verdecken; bei den übrigen Add-ons ist eine Deinstallation nur Platz sparend.
    */
   static final List<String> VERSCHATTEND = Collections.unmodifiableList(
      Arrays.asList(ADDON_PRAEFIX + "selenium", ADDON_PRAEFIX + "htmlunit", ADDON_PRAEFIX + "poi")
   );

   private LegacyAddonsMelder() {
   }

   /**
    * Sucht die Add-ons in den Plugin-Ordnern von Jameica (zuerst der Benutzer-Ordner). Über die
    * Ordner – und nicht über die von Jameica geladenen Manifeste – werden auch Add-ons gefunden, die
    * Jameica nicht lädt oder die zum Löschen vorgemerkt sind.
    *
    * @return Name -> Version (leerer String, wenn nicht ermittelbar), nach Namen sortiert; leer, wenn
    *    kein Add-on gefunden wurde
    */
   public static Map<String, String> findAddons() {
      Map<String, String> gefunden = new TreeMap<>();

      for (File wurzel : pluginOrdner()) {
         File[] kinder = wurzel.listFiles();
         if (kinder == null) {
            continue;
         }

         for (File ordner : kinder) {
            String name = ordner.getName();
            File manifest = new File(ordner, "plugin.xml");
            if (name.startsWith(ADDON_PRAEFIX) && manifest.isFile() && !gefunden.containsKey(name)) {
               Version version = LegacyWebsyncRemover.readVersion(manifest);
               gefunden.put(name, version == null ? "" : version.toString());
            }
         }
      }

      return gefunden;
   }

   /**
    * Schreibt die gefundenen Add-ons ins Log: WARN, wenn eines davon die Bibliotheken dieses Plugins
    * verdecken kann, sonst nur INFO.
    */
   public static void meldeIfInstalled() {
      Map<String, String> addons = findAddons();
      if (addons.isEmpty()) {
         return;
      }

      String text = hinweisText(addons);
      if (hatVerschattende(addons.keySet())) {
         Logger.warn(text);
      } else {
         Logger.info(text);
      }
   }

   /** Eine Zeile für den Diagnose-Bericht: die Add-ons mit Version oder „keine“. */
   public static String diagnoseZeile(Map<String, String> addons) {
      return addons.isEmpty() ? "keine" : textDerAddons(addons);
   }

   /** Empfehlung für Log und Diagnose-Bericht, einzeilig. */
   static String hinweisText(Map<String, String> addons) {
      StringBuilder text = new StringBuilder("Hibiscus Mashup: nicht mehr nötige Add-ons installiert: ")
        .append(textDerAddons(addons))
        .append(". ");

      if (hatVerschattende(addons.keySet())) {
         text.append("Sie enthalten ältere Fassungen derselben Bibliotheken, die im gemeinsamen ")
           .append("Jameica-Classloader vor denen dieses Plugins verwendet werden können. ");
      }

      text.append("Bitte über „Datei -> Einstellungen -> Plugins“ deinstallieren und Jameica neu starten.");
      return text.toString();
   }

   static boolean hatVerschattende(Collection<String> namen) {
      for (String name : namen) {
         if (VERSCHATTEND.contains(name)) {
            return true;
         }
      }

      return false;
   }

   private static String textDerAddons(Map<String, String> addons) {
      List<String> teile = new ArrayList<>();
      for (Map.Entry<String, String> eintrag : addons.entrySet()) {
         teile.add(eintrag.getValue() == null || eintrag.getValue().isEmpty()
           ? eintrag.getKey()
           : eintrag.getKey() + " " + eintrag.getValue());
      }

      return String.join(", ", teile);
   }

   /** Benutzer- und System-Plugin-Verzeichnis von Jameica; nicht existierende Ordner fallen weg. */
   private static List<File> pluginOrdner() {
      List<File> ordner = new ArrayList<>();
      for (File kandidat : Arrays.asList(Application.getConfig().getUserPluginDir(), Application.getConfig().getSystemPluginDir())) {
         if (kandidat != null && kandidat.isDirectory()) {
            ordner.add(kandidat);
         }
      }

      return ordner;
   }
}
