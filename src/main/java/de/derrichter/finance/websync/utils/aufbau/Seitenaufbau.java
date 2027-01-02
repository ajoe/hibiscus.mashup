/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): beschreibt den Aufbau einer Bankseite (Elemente, Kennungen, Beschriftungen) ohne persönliche Inhalte.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.DomText;
import org.htmlunit.html.HtmlPage;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/**
 * Eine Zeile je Element, eingerückt nach Tiefe. Behälter ohne Aussage fallen weg, gleich aufgebaute Nachbarn (Umsatzzeilen) stehen nur einmal da.
 * Eingaben des Nutzers werden gar nicht erst gelesen.
 */
public final class Seitenaufbau {
   private static final int MAX_ELEMENTE = 8000;
   private static final int MAX_DATENZEILEN = 3;
   private static final int MAX_BESCHRIFTUNGEN = 40;
   private static final int MAX_KLASSEN = 3;

   /** Liefert Adresse, Titel und Elemente der ganzen Seite, auch aus Shadow-DOM und Rahmen, ohne das Fenster zu wechseln. */
   static final String JS_ELEMENTE = """
      var aus = [], grenze = arguments[0], doc = document;
      try { if (window.top.document.body) { doc = window.top.document; } } catch (fremderRahmen) { }
      var weg = /^(script|style|noscript|template|link|meta|head|base)$/;
      var merkmale = /^(id|class|name|type|role|href|action|for|placeholder|title|alt|autocomplete|aria-label|data-.*)$/;
      function sichtbar(e) { return e.checkVisibility ? e.checkVisibility({visibilityProperty: true}) : e.getClientRects().length > 0; }
      function geh(e, tiefe) {
         var art = String(e.localName);
         if (aus.length >= grenze || weg.test(art)) { return; }
         var m = {}, text = '';
         Element.prototype.getAttributeNames.call(e).forEach(function(n) {
            if (merkmale.test(n)) { m[n] = String(Element.prototype.getAttribute.call(e, n)).slice(0, 300); }
         });
         if (art === 'input' && /^(submit|button|reset)$/.test(m.type)) { text = e.getAttribute('value') || ''; }
         if (art !== 'textarea') { e.childNodes.forEach(function(k) { if (k.nodeType === 3) { text += ' ' + k.data; } }); }
         aus.push([tiefe, art, sichtbar(e), m, text.trim().slice(0, 300)]);
         if (art === 'svg') { return; }
         if (e.shadowRoot) {
            aus.push([tiefe + 1, '#shadow', true, {}, '']);
            Array.from(e.shadowRoot.children).forEach(function(k) { geh(k, tiefe + 2); });
         }
         if (art === 'iframe') {
            var innen = null;
            try { innen = e.contentDocument && e.contentDocument.body; } catch (gesperrt) { }
            if (innen) { geh(innen, tiefe + 1); } else { aus.push([tiefe + 1, '#fremde-seite', true, {}, '']); }
         }
         Array.from(e.children).forEach(function(k) { geh(k, tiefe + 1); });
      }
      if (doc.body) { geh(doc.body, 0); }
      return {adresse: doc.location.href, titel: doc.title, elemente: aus};
      """;

   private static final Set<String> IMMER = Set.of(
      "a", "button", "dialog", "footer", "form", "h1", "h2", "h3", "h4", "h5", "h6", "header", "iframe", "input", "label", "li", "main", "nav", "ol", "option", "select", "table", "tbody", "td",
      "textarea", "th", "thead", "tr", "ul", "#shadow", "#fremde-seite"
   );
   private static final List<String> TEXTMERKMALE = List.of("aria-label", "title", "placeholder", "alt");
   private static final List<String> KENNUNGSMERKMALE = List.of("name", "type", "role", "for", "autocomplete");

   private final Anonym anonym;

   /** Ein Element mit seinem eigenen Text (ohne den der Kinder). */
   record Element(String art, boolean sichtbar, Map<String, String> merkmale, String text, List<Element> kinder) {
      Element(String art, boolean sichtbar, Map<String, String> merkmale, String text) {
         this(art, sichtbar, merkmale, text, new ArrayList<>());
      }
   }

   /** Die Zeilen eines Elements samt Kindern und wie oft sie hintereinander vorkommen. */
   private record Block(List<String> zeilen, int anzahl) {
      /** Element samt Klassen, aber ohne Texte: daran ist eine weitere Zeile derselben Liste zu erkennen. */
      String sorte() {
         return zeilen.get(0).split("[ #\\[]", 2)[0];
      }

      boolean hatDaten() {
         return zeilen.stream().anyMatch(zeile -> zeile.contains("#,##") || zeile.contains("#.##") || zeile.contains("TT.MM") || zeile.contains("JJJJ-MM"));
      }
   }

   public Seitenaufbau(Anonym anonym) {
      this.anonym = anonym;
   }

   /** Beschreibt die Seite, die der Browser gerade zeigt, mit höchstens {@code maxZeichen} Zeichen. */
   @SuppressWarnings("unchecked")
   public String von(WebDriver browser, int maxZeichen) {
      Map<String, Object> seite = (Map<String, Object>)((JavascriptExecutor)browser).executeScript(JS_ELEMENTE, MAX_ELEMENTE);
      if (seite == null) {
         return "Seite nicht lesbar";
      }
      List<Element> pfad = new ArrayList<>();
      for (List<Object> zeile : (List<List<Object>>)seite.get("elemente")) {
         int tiefe = ((Number)zeile.get(0)).intValue();
         Element element = new Element((String)zeile.get(1), Boolean.TRUE.equals(zeile.get(2)), (Map<String, String>)zeile.get(3), (String)zeile.get(4));
         pfad.subList(tiefe, pfad.size()).clear();
         if (tiefe > 0) {
            pfad.get(tiefe - 1).kinder().add(element);
         }
         pfad.add(element);
      }
      return beschreibe(String.valueOf(seite.get("adresse")), String.valueOf(seite.get("titel")), pfad.isEmpty() ? null : pfad.get(0), maxZeichen);
   }

   /** Beschreibt eine Seite von HtmlUnit. */
   public String von(HtmlPage seite, int maxZeichen) {
      return beschreibe(String.valueOf(seite.getUrl()), seite.getTitleText(), seite.getBody() == null ? null : element(seite.getBody()), maxZeichen);
   }

   private static Element element(DomElement knoten) {
      Map<String, String> merkmale = new LinkedHashMap<>();
      knoten.getAttributesMap().values().stream().filter(merkmal -> !"value".equals(merkmal.getName())).forEach(
         merkmal -> merkmale.put(merkmal.getName(), merkmal.getValue())
      );
      String art = knoten.getLocalName();
      StringBuilder text = new StringBuilder();
      if ("input".equals(art) && knoten.getAttribute("type").matches("submit|button|reset")) {
         text.append(knoten.getAttribute("value"));
      }
      for (DomNode kind : knoten.getChildNodes()) {
         if (kind instanceof DomText eigenerText && !"textarea".equals(art)) {
            text.append(' ').append(eigenerText.getData());
         }
      }
      Element element = new Element(art, knoten.isDisplayed(), merkmale, text.toString().trim());
      for (DomElement kind : knoten.getChildElements()) {
         if (!kind.getLocalName().matches("script|style|noscript|template|link|meta")) {
            element.kinder().add(element(kind));
         }
      }
      return element;
   }

   String beschreibe(String adresse, String titel, Element wurzel, int maxZeichen) {
      if (wurzel == null) {
         return "Seite " + this.anonym.adresse(adresse) + " ist leer";
      }
      merke(wurzel);
      String kopf = "Seite " + this.anonym.adresse(adresse) + " „" + this.anonym.text(titel) + "“\n";
      String ergebnis = kopf + String.join("\n", zeilen(wurzel, true, true));
      if (ergebnis.length() > maxZeichen) {
         ergebnis = kopf + "(ohne unsichtbare Elemente)\n" + String.join("\n", zeilen(wurzel, true, false));
      }
      return ergebnis.length() > maxZeichen ? ergebnis.substring(0, maxZeichen) + "\n… gekürzt" : ergebnis;
   }

   private void merke(Element element) {
      this.anonym.merke(element.text());
      element.kinder().forEach(this::merke);
   }

   private List<String> zeilen(Element element, boolean elternSichtbar, boolean mitUnsichtbaren) {
      List<String> ergebnis = new ArrayList<>();
      for (Block block : bloecke(element, elternSichtbar, mitUnsichtbaren)) {
         ergebnis.addAll(block.zeilen());
      }
      return ergebnis;
   }

   /** Ein Block für das Element; hat es keine Aussage, die Blöcke seiner Kinder. */
   private List<Block> bloecke(Element element, boolean elternSichtbar, boolean mitUnsichtbaren) {
      if (!element.sichtbar() && !mitUnsichtbaren) {
         return List.of();
      }
      List<Block> kinder = new ArrayList<>();
      element.kinder().forEach(kind -> kinder.addAll(bloecke(kind, element.sichtbar(), mitUnsichtbaren)));
      List<Block> verdichtet = verdichte(kinder);
      if (!hatAussage(element)) {
         return verdichtet;
      }
      List<String> zeilen = new ArrayList<>();
      zeilen.add(zeile(element) + (elternSichtbar && !element.sichtbar() ? " (unsichtbar)" : ""));
      verdichtet.forEach(block -> block.zeilen().forEach(zeile -> zeilen.add(" " + zeile)));
      return List.of(new Block(zeilen, 1));
   }

   private static List<Block> verdichte(List<Block> bloecke) {
      List<Block> gezaehlt = new ArrayList<>();
      for (Block block : bloecke) {
         Block voriger = gezaehlt.isEmpty() ? null : gezaehlt.get(gezaehlt.size() - 1);
         if (voriger != null && voriger.zeilen().equals(block.zeilen())) {
            gezaehlt.set(gezaehlt.size() - 1, new Block(block.zeilen(), voriger.anzahl() + block.anzahl()));
         } else {
            gezaehlt.add(block);
         }
      }

      List<Block> ergebnis = new ArrayList<>();
      int i = 0;
      while (i < gezaehlt.size()) {
         String sorte = gezaehlt.get(i).sorte();
         int ende = i;
         int daten = 0;
         int beschriftungen = 0;
         int weitere = 0;
         while (ende < gezaehlt.size() && gezaehlt.get(ende).sorte().equals(sorte)) {
            Block block = gezaehlt.get(ende++);
            // Umsatzzeilen gleichen sich, bei Menüs und Knöpfen fehlt sonst womöglich der gesuchte
            boolean gezeigt = block.hatDaten() ? ++daten <= MAX_DATENZEILEN : ++beschriftungen <= MAX_BESCHRIFTUNGEN;
            if (gezeigt) {
               ergebnis.add(new Block(mitAnzahl(block), 1));
            } else {
               weitere += block.anzahl();
            }
         }
         if (weitere > 0) {
            ergebnis.add(new Block(List.of("… " + weitere + " weitere " + sorte), 1));
         }
         i = ende;
      }
      return ergebnis;
   }

   private static List<String> mitAnzahl(Block block) {
      if (block.anzahl() == 1) {
         return block.zeilen();
      }
      List<String> zeilen = new ArrayList<>(block.zeilen());
      zeilen.set(0, zeilen.get(0) + " (" + block.anzahl() + "x)");
      return zeilen;
   }

   private static boolean hatAussage(Element element) {
      Map<String, String> merkmale = element.merkmale();
      return !element.text().isBlank() || IMMER.contains(element.art()) || element.art().contains("-") || merkmale.containsKey("id") || merkmale.containsKey("role")
         || merkmale.containsKey("aria-label") || merkmale.keySet().stream().anyMatch(name -> name.startsWith("data-"))
         || merkmale.containsKey("class") && element.kinder().size() > 1;
   }

   String zeile(Element element) {
      Map<String, String> merkmale = element.merkmale();
      StringBuilder zeile = new StringBuilder(element.art());
      String klassen = merkmale.getOrDefault("class", "").trim();
      if (!klassen.isEmpty()) {
         List.of(klassen.split("\\s+")).stream().limit(MAX_KLASSEN).forEach(klasse -> zeile.append('.').append(this.anonym.kennung(klasse)));
      }
      if (!merkmale.getOrDefault("id", "").isBlank()) {
         zeile.append('#').append(this.anonym.kennung(merkmale.get("id")));
      }
      merkmale.forEach((name, wert) -> {
         if (name.startsWith("data-")) {
            zeile.append('[').append(this.anonym.kennung(name)).append(name.matches("data-(test|qa|cy|automation|e2e).*") ? "=" + this.anonym.kennung(wert) : "").append(']');
         }
      });
      KENNUNGSMERKMALE.stream().filter(merkmale::containsKey).forEach(name -> zeile.append('[' + name + "=" + this.anonym.kennung(merkmale.get(name)) + "]"));
      for (String name : List.of("href", "action")) {
         if (merkmale.containsKey(name)) {
            String ziel = merkmale.get(name);
            zeile.append('[' + name + "=" + (ziel.matches("(?i)(javascript|data|blob|mailto|tel):.*") ? ziel.split(":", 2)[0] + ":" : this.anonym.adresse(ziel)) + "]");
         }
      }
      TEXTMERKMALE.stream().filter(merkmale::containsKey).forEach(name -> zeile.append('[' + name + "=" + this.anonym.text(merkmale.get(name)) + "]"));
      if (!element.text().isBlank()) {
         zeile.append(" „").append(this.anonym.text(element.text())).append('“');
      }
      return zeile.toString();
   }
}
