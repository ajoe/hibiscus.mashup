/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: erzeugt die Ausgangslisten (Baselines) für SpotBugs, PMD und CPD aus den Berichten
 * eines Builds. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe docs/LICENSE-Sebastian-Richter-Projekt.md und docs/URHEBER-Sebastian-Richter-Projekt.md).
 *
 * Aufruf (im Projektordner, siehe qualitaet/README.md):
 *   mvn verify -Pbaseline-neu
 *   java qualitaet/BaselineErzeugen.java
 * Liest target/spotbugsXml.xml, target/pmd.xml und target/cpd.xml und schreibt
 * qualitaet/spotbugs-baseline.xml, qualitaet/pmd-baseline.properties und qualitaet/cpd-baseline.txt.
 * Fehlt ein Bericht, bleibt die zugehörige Baseline unverändert.
 */

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class BaselineErzeugen {

   public static void main(String[] args) throws Exception {
      Path target = Path.of("target");
      Path qualitaet = Path.of("qualitaet");
      String datum = LocalDate.now().toString();

      Path spotbugs = target.resolve("spotbugsXml.xml");
      if (Files.exists(spotbugs)) {
         int n = spotbugsBaseline(spotbugs, qualitaet.resolve("spotbugs-baseline.xml"), datum);
         System.out.println("spotbugs-baseline.xml: " + n + " Einträge");
      } else {
         System.out.println("target/spotbugsXml.xml fehlt – SpotBugs-Baseline unverändert");
      }

      Path pmd = target.resolve("pmd.xml");
      if (Files.exists(pmd)) {
         int n = pmdBaseline(pmd, qualitaet.resolve("pmd-baseline.properties"), datum);
         System.out.println("pmd-baseline.properties: " + n + " Klassen");
      } else {
         System.out.println("target/pmd.xml fehlt – PMD-Baseline unverändert");
      }

      Path cpd = target.resolve("cpd.xml");
      if (Files.exists(cpd)) {
         int n = cpdBaseline(cpd, qualitaet.resolve("cpd-baseline.txt"), datum);
         System.out.println("cpd-baseline.txt: " + n + " Gruppen");
      } else {
         System.out.println("target/cpd.xml fehlt – CPD-Baseline unverändert");
      }
   }

   /**
    * SpotBugs-Filter (FindBugsFilter): je Fund eine Zeile mit Klasse, Methode bzw. Feld und Fehlerart –
    * ohne Zeilennummern, damit Änderungen an anderer Stelle der Datei nichts verschieben. Ein neuer Fund
    * derselben Art in derselben Methode fällt dadurch nicht auf; jeder andere schon.
    */
   static int spotbugsBaseline(Path quelle, Path ziel, String datum) throws Exception {
      Document doc = lesen(quelle);
      Set<String> zeilen = new TreeSet<>();
      for (Element bug : kinder(doc.getDocumentElement(), "BugInstance")) {
         String klasse = erstesAttribut(bug, "Class", "classname");
         String methode = erstesAttribut(bug, "Method", "name");
         String feld = erstesAttribut(bug, "Field", "name");
         StringBuilder z = new StringBuilder("  <Match><Class name=\"").append(xml(klasse)).append("\"/>");
         if (methode != null) {
            z.append("<Method name=\"").append(xml(methode)).append("\"/>");
         } else if (feld != null) {
            z.append("<Field name=\"").append(xml(feld)).append("\"/>");
         }
         z.append("<Bug pattern=\"").append(xml(bug.getAttribute("type"))).append("\"/></Match>");
         zeilen.add(z.toString());
      }
      StringBuilder sb = new StringBuilder();
      sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
      sb.append("<!-- Neu im Fork (1.0.10): Funde von SpotBugs/FindSecBugs im rekonstruierten Code, Stand ")
         .append(datum).append(".\n")
         .append("     Sie brechen den Build nicht ab (Klasse + Methode/Feld + Fehlerart, ohne Zeilennummern).\n")
         .append("     Erzeugt mit qualitaet/BaselineErzeugen.java, siehe qualitaet/README.md.\n")
         .append("     Nur kürzen (wenn Funde behoben sind), nie von Hand ergänzen. -->\n");
      sb.append("<FindBugsFilter xmlns=\"https://github.com/spotbugs/filter/3.0.0\">\n");
      zeilen.forEach(z -> sb.append(z).append('\n'));
      sb.append("</FindBugsFilter>\n");
      Files.writeString(ziel, sb.toString(), StandardCharsets.UTF_8);
      return zeilen.size();
   }

   /** maven-pmd-plugin: je Zeile „voll.qualifizierte.Klasse=Regel1,Regel2“. */
   static int pmdBaseline(Path quelle, Path ziel, String datum) throws Exception {
      Document doc = lesen(quelle);
      Map<String, Set<String>> regeln = new TreeMap<>();
      for (Element datei : kinder(doc.getDocumentElement(), "file")) {
         for (Element v : kinder(datei, "violation")) {
            String klasse = v.getAttribute("class");
            String paket = v.getAttribute("package");
            String schluessel = klasse.isEmpty() ? klasseAusPfad(datei.getAttribute("name")) : (paket.isEmpty() ? klasse : paket + "." + klasse);
            regeln.computeIfAbsent(schluessel, k -> new TreeSet<>()).add(v.getAttribute("rule"));
         }
      }
      StringBuilder sb = new StringBuilder();
      sb.append("# Neu im Fork (1.0.10): Funde von PMD im rekonstruierten Code, Stand ").append(datum).append(".\n");
      sb.append("# Je Klasse die Regeln, die dort den Build nicht abbrechen. Erzeugt mit qualitaet/BaselineErzeugen.java,\n");
      sb.append("# siehe qualitaet/README.md. Nur kürzen (wenn Funde behoben sind), nie von Hand ergänzen.\n");
      regeln.forEach((k, v) -> sb.append(k).append('=').append(String.join(",", v)).append('\n'));
      Files.writeString(ziel, sb.toString(), StandardCharsets.UTF_8);
      return regeln.size();
   }

   /** maven-pmd-plugin (cpd-check): je Zeile die Klassen einer Duplizierung, durch Kommas getrennt. */
   static int cpdBaseline(Path quelle, Path ziel, String datum) throws Exception {
      Document doc = lesen(quelle);
      Set<String> gruppen = new TreeSet<>();
      for (Element dup : kinder(doc.getDocumentElement(), "duplication")) {
         Set<String> klassen = new TreeSet<>();
         for (Element datei : kinder(dup, "file")) {
            klassen.add(klasseAusPfad(datei.getAttribute("path")));
         }
         gruppen.add(String.join(",", klassen));
      }
      StringBuilder sb = new StringBuilder();
      sb.append("# Neu im Fork (1.0.10): kopierter Code (CPD, ab 100 Tokens) im rekonstruierten Code, Stand ").append(datum).append(".\n");
      sb.append("# Je Zeile eine Gruppe von Klassen mit gleichem Code; sie bricht den Build nicht ab.\n");
      sb.append("# Erzeugt mit qualitaet/BaselineErzeugen.java, siehe qualitaet/README.md.\n");
      gruppen.forEach(g -> sb.append(g).append('\n'));
      Files.writeString(ziel, sb.toString(), StandardCharsets.UTF_8);
      return gruppen.size();
   }

   private static Document lesen(Path datei) throws Exception {
      DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
      f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      f.setNamespaceAware(false);
      try (var in = Files.newInputStream(datei)) {
         return f.newDocumentBuilder().parse(in);
      } catch (IOException e) {
         throw new IOException("kann " + datei + " nicht lesen", e);
      }
   }

   private static List<Element> kinder(Element eltern, String name) {
      List<Element> liste = new ArrayList<>();
      NodeList nl = eltern.getChildNodes();
      for (int i = 0; i < nl.getLength(); i++) {
         Node n = nl.item(i);
         if (n instanceof Element e && name.equals(e.getTagName())) {
            liste.add(e);
         }
      }
      return liste;
   }

   private static String erstesAttribut(Element bug, String name, String attribut) {
      List<Element> k = kinder(bug, name);
      return k.isEmpty() || !k.get(0).hasAttribute(attribut) ? null : k.get(0).getAttribute(attribut);
   }

   /** Pfad einer Quelldatei → voll qualifizierter Klassenname (für PMD/CPD-Ausnahmen). */
   static String klasseAusPfad(String pfad) {
      String p = pfad.replace('\\', '/');
      int i = p.indexOf("/src/main/java/");
      if (i >= 0) {
         p = p.substring(i + "/src/main/java/".length());
      }
      if (p.endsWith(".java")) {
         p = p.substring(0, p.length() - 5);
      }
      return p.replace('/', '.');
   }

   private static String xml(String s) {
      return s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
   }
}
