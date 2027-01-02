/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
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
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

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
 *
 * Fork 1.0.20: Andere Plugins können ein Add-on noch verlangen (z. B. SyncusGnampfus und
 * hibiscus.syncNorthTommy das Add-on hibiscus.scripting.htmlunit). Zum Deinstallieren wird deshalb nur
 * geraten, was kein installiertes Plugin mehr verlangt (docs/Alte-Add-ons-Abhaengigkeiten.md).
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
    * Fork 1.0.20: Sucht die installierten Plugins, die eines der Add-ons als Pflicht verlangen. Die
    * Add-ons selbst zählen nicht mit (chromedriver verlangt z. B. selenium, beide sind überflüssig).
    *
    * @param addons Namen der gefundenen Add-ons
    * @return Add-on -> Namen der Plugins, die es verlangen; Add-ons ohne solche Plugins fehlen
    */
   public static Map<String, Collection<String>> findVerlangt(Collection<String> addons) {
      return findVerlangt(addons, pluginOrdner());
   }

   static Map<String, Collection<String>> findVerlangt(Collection<String> addons, List<File> wurzeln) {
      Map<String, Collection<String>> verlangt = new TreeMap<>();
      if (addons.isEmpty()) {
         return verlangt;
      }

      for (File wurzel : wurzeln) {
         File[] kinder = wurzel.listFiles();
         if (kinder == null) {
            continue;
         }

         for (File ordner : kinder) {
            File manifest = new File(ordner, "plugin.xml");
            if (ordner.getName().startsWith(ADDON_PRAEFIX) || !manifest.isFile()) {
               continue;
            }

            for (String addon : pflichtAddons(manifest)) {
               if (addons.contains(addon)) {
                  verlangt.computeIfAbsent(addon, name -> new TreeSet<>()).add(ordner.getName());
               }
            }
         }
      }

      return verlangt;
   }

   /**
    * Add-ons, die eine plugin.xml als Pflicht verlangt; ohne Angabe von „required“ gilt in Jameica Pflicht.
    * Nicht über Manifest/Dependency von Jameica: Dependency.isRequired() braucht ein laufendes Jameica.
    */
   private static List<String> pflichtAddons(File pluginXml) {
      List<String> namen = new ArrayList<>();
      try {
         DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
         factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
         factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
         NodeList imports = factory.newDocumentBuilder().parse(pluginXml).getElementsByTagName("import");

         for (int i = 0; i < imports.getLength(); i++) {
            Element eintrag = (Element)imports.item(i);
            String name = eintrag.getAttribute("plugin");
            String required = eintrag.getAttribute("required");
            if (name.startsWith(ADDON_PRAEFIX) && (required.isEmpty() || Boolean.parseBoolean(required))) {
               namen.add(name);
            }
         }
      } catch (IOException | ParserConfigurationException | SAXException e) {
         Logger.debug("Abhängigkeiten aus " + pluginXml + " nicht lesbar: " + e.getMessage());
      }

      return namen;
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

      String text = hinweisText(addons, findVerlangt(addons.keySet()));
      if (hatVerschattende(addons.keySet())) {
         Logger.warn(text);
      } else {
         Logger.info(text);
      }
   }

   /** Eine Zeile für den Diagnose-Bericht: die Add-ons mit Version und den Plugins, die sie verlangen, oder „keine“. */
   public static String diagnoseZeile(Map<String, String> addons, Map<String, Collection<String>> verlangt) {
      return addons.isEmpty() ? "keine" : textDerAddons(addons, verlangt);
   }

   /** Empfehlung für das Log, einzeilig. Fork 1.0.20: getrennt nach entbehrlichen und noch verlangten Add-ons. */
   static String hinweisText(Map<String, String> addons, Map<String, Collection<String>> verlangt) {
      Map<String, String> entbehrlich = new TreeMap<>(addons);
      entbehrlich.keySet().removeAll(verlangt.keySet());
      Map<String, String> benoetigt = new TreeMap<>(addons);
      benoetigt.keySet().retainAll(verlangt.keySet());

      StringBuilder text = new StringBuilder("Hibiscus.Mashup: ");
      if (!entbehrlich.isEmpty()) {
         text.append("nicht mehr nötige Add-ons installiert: ")
           .append(textDerAddons(entbehrlich, verlangt))
           .append(". Bitte über „Datei -> Einstellungen -> Plugins“ deinstallieren und Jameica neu starten. ");
      }

      if (!benoetigt.isEmpty()) {
         text.append("Add-ons, die andere Plugins noch verlangen: ")
           .append(textDerAddons(benoetigt, verlangt))
           .append(". Bitte installiert lassen, solange Sie diese Plugins nutzen; Hibiscus.Mashup selbst braucht sie nicht. ");
      }

      if (hatVerschattende(addons.keySet())) {
         text.append("Add-ons mit Selenium, HtmlUnit oder POI enthalten ältere Fassungen derselben Bibliotheken, die im ")
           .append("gemeinsamen Jameica-Classloader vor denen dieses Plugins verwendet werden können.");
      }

      return text.toString().trim();
   }

   static boolean hatVerschattende(Collection<String> namen) {
      for (String name : namen) {
         if (VERSCHATTEND.contains(name)) {
            return true;
         }
      }

      return false;
   }

   private static String textDerAddons(Map<String, String> addons, Map<String, Collection<String>> verlangt) {
      List<String> teile = new ArrayList<>();
      for (Map.Entry<String, String> eintrag : addons.entrySet()) {
         String teil = eintrag.getValue() == null || eintrag.getValue().isEmpty()
           ? eintrag.getKey()
           : eintrag.getKey() + " " + eintrag.getValue();
         Collection<String> plugins = verlangt.get(eintrag.getKey());
         teile.add(plugins == null ? teil : teil + " (verlangt von " + String.join(", ", plugins) + ")");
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
