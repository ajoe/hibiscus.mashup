/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest die neuen Seiten des easybank-Tagesgelds (früher Barclays). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.barclays;

import de.derrichter.finance.websync.utils.StringCharUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.DomText;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlOption;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlSelect;

/**
 * Online-Banking für Tages- und Festgeld unter tagesgeld.easybank.de (Issue #35). Der Aufbau der Umsatzliste ist aus
 * dem öffentlichen Stylesheet der Bank erschlossen (umsatzliste, umsatz-item, kontofilter, btn-logout), nicht an einem
 * echten Konto gesehen. Was nicht passt, wird deshalb als Fehler gemeldet und nie geraten; {@link #aufbau} beschreibt
 * die Seite dafür ohne persönliche Daten.
 */
final class NeueTagesgeldSeite {
   private static final Pattern DATUM = Pattern.compile("\\b(\\d{2})\\.(\\d{2})\\.(\\d{4})\\b");
   private static final Pattern BETRAG = Pattern.compile("[+-]?[\\d.]+,\\d{2}-?");
   private static final Pattern KEINE_UMSAETZE = Pattern.compile("keine (?:Umsätze|Buchungen)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern WEITER = Pattern.compile("weiter|nächste|next", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern WORT = Pattern.compile("\\p{L}+");
   private static final Pattern WORTFOLGE = Pattern.compile("X(?: X)+");
   private static final int MAX_ZEICHEN = 4000;
   /** Überschriften und Knöpfe, die in der Beschreibung der Seite lesbar bleiben; alles andere wird zu X. */
   private static final Set<String> BEKANNT = Set.of(
      "abmelden", "betrag", "buchung", "buchungsdatum", "buchungstag", "buchungstext", "datum", "eur", "festgeld", "festgeldkonto", "gesamt", "guthaben",
      "iban", "im", "keine", "konto", "kontostand", "saldo", "suchen", "tagesgeld", "tagesgeldkonto", "umsatz", "umsätze", "valuta", "verfügbar",
      "verwendungszweck", "weiter", "wert", "wertstellung", "zeitraum", "zins", "zinsen", "zurück", "gewählten"
   );

   private NeueTagesgeldSeite() {
   }

   /** Text des Saldos oder null. Steht der Saldo mehrfach da (Zinskampagne), gilt die Summe unter „gesamt“. */
   static String saldo(HtmlPage seite) {
      List<String> salden = betraege(seite, "//*[@class='saldo text-nowrap']");
      if (salden.stream().distinct().count() == 1) {
         return salden.get(0);
      }
      List<String> gesamt = betraege(seite, "//*[" + klasse("saldo") + " and (" + klasse("gesamt") + " or ancestor::*[" + klasse("gesamtbetrag") + "])]");
      if (gesamt.isEmpty()) {
         gesamt = salden.isEmpty() ? betraege(seite, "//*[" + klasse("saldo") + "]") : salden;
      }
      return gesamt.stream().distinct().count() == 1 ? gesamt.get(0) : null;
   }

   private static List<String> betraege(HtmlPage seite, String xpath) {
      List<String> gefunden = new ArrayList<>();
      for (Object element : seite.getByXPath(xpath)) {
         Matcher betrag = BETRAG.matcher(ohneAbstand(text((DomNode)element)));
         if (betrag.find()) {
            gefunden.add(betrag.group());
         }
      }
      return gefunden;
   }

   /**
    * Trägt den Zeitraum ein und liefert den Knopf, der die Suche startet. Die Auswahl „Zeitraum“ wird auf den ersten
    * Eintrag gestellt: Das macht sonst ein Skript der Seite, das HtmlUnit nicht ausführt (JavaScript-Modul).
    */
   static HtmlElement setzeZeitraum(HtmlPage seite, String von, String bis) throws Exception {
      HtmlInput start = seite.getElementByName("uf[start_date]");
      HtmlInput ende = seite.getElementByName("uf[end_date]");
      if (seite.getElementById("duration_field") instanceof HtmlSelect auswahl && auswahl.getOptionSize() > 0) {
         HtmlOption ohneAuswahl = auswahl.getOption(0);
         auswahl.setSelectedAttribute(ohneAuswahl, true);
      }
      setze(start, von);
      setze(ende, bis);
      HtmlElement knopf = seite.getFirstByXPath("//button[" + klasse("btn-finder") + "]");
      if (knopf == null && start.getEnclosingForm() != null) {
         knopf = start.getEnclosingForm().getFirstByXPath(".//button[not(@type) or translate(@type,'SUBMIT','submit')='submit'] | .//input[@type='submit']");
      }
      if (knopf == null) {
         throw new Exception("Suchen-Knopf der Umsatzsuche nicht gefunden");
      }
      return knopf;
   }

   private static void setze(HtmlInput feld, String datum) {
      String[] teile = datum.split("\\.");
      feld.setValue("date".equalsIgnoreCase(feld.getTypeAttribute()) ? teile[2] + "-" + teile[1] + "-" + teile[0] : datum);
   }

   static boolean hatUmsatzliste(HtmlPage seite) {
      return seite.getFirstByXPath("//*[" + klasse("umsatz-item") + " and not(" + klasse("umsatzliste-head") + ")]") != null;
   }

   static boolean meldetKeineUmsaetze(HtmlPage seite) {
      return !hatUmsatzliste(seite) && KEINE_UMSAETZE.matcher(text(seite.getBody())).find();
   }

   /** Gebuchte Umsätze als „Buchung;Valuta;Verwendungszweck;Betrag;abgerechnet“, wie sie das Original aus der Tabelle bildet. */
   static List<String> umsaetze(HtmlPage seite) throws Exception {
      DomElement kopf = seite.getFirstByXPath("//*[" + klasse("umsatzliste-head") + "]");
      List<String> titel = new ArrayList<>();
      if (kopf != null) {
         kopf.getChildElements().forEach(spalte -> titel.add(text(spalte)));
      }
      List<String> zeilen = new ArrayList<>();
      String gruppe = null;
      for (Object element : seite.getByXPath("//*[" + klasse("umsatz-item") + " or " + klasse("header-date") + "]")) {
         DomElement eintrag = (DomElement)element;
         if (!hatKlasse(eintrag, "umsatz-item")) {
            gruppe = datum(text(eintrag));
         } else if (!hatKlasse(eintrag, "umsatzliste-head")) {
            Umsatz umsatz = lies(eintrag, titel, gruppe);
            if (umsatz.gebucht()) {
               zeilen.add(umsatz.zeile());
            }
         }
      }
      return zeilen;
   }

   private record Umsatz(String buchung, String valuta, String zweck, String betrag) {
      boolean gebucht() {
         return buchung != null;
      }

      String zeile() {
         return buchung + ";" + valuta + ";" + zweck + ";" + betrag + ";abgerechnet";
      }
   }

   private static Umsatz lies(DomElement eintrag, List<String> titel, String gruppe) throws Exception {
      String buchung = null;
      String valuta = null;
      String betrag = null;
      boolean buchungLeer = false;
      List<String> zweck = new ArrayList<>();
      int nummer = 0;
      for (DomElement spalte : eintrag.getChildElements()) {
         DomElement beschriftung = spalte.getFirstByXPath(".//label | .//*[" + klasse("label") + "]");
         String name = (beschriftung != null ? text(beschriftung) : nummer < titel.size() ? titel.get(nummer) : "").toLowerCase(Locale.GERMAN);
         String wert = StringCharUtils.shrinkString(textOhne(spalte, beschriftung));
         String tag = DATUM.matcher(wert).matches() ? wert : null;
         nummer++;
         if (hatKlasse(spalte, "betrag") || name.contains("betrag")) {
            betrag = ohneAbstand(wert).replaceAll("€|EUR", "");
         } else if (name.contains("valuta") || name.contains("wert")) {
            valuta = tag;
         } else if (tag != null) {
            if (buchung == null) {
               buchung = tag;
            } else if (valuta == null) {
               valuta = tag;
            }
         } else if (wert.isEmpty()) {
            buchungLeer |= name.contains("buchung") || name.contains("datum");
         } else if (!name.contains("saldo")) {
            zweck.add(wert);
         }
      }
      if (betrag == null || !BETRAG.matcher(betrag).matches()) {
         throw new Exception("Ein Umsatz in der Liste hat keinen lesbaren Betrag");
      }
      if (buchung == null && !buchungLeer) {
         buchung = gruppe != null ? gruppe : valuta;
         if (buchung == null) {
            throw new Exception("Ein Umsatz in der Liste hat kein lesbares Datum");
         }
      }
      // Semikolon und Anführungszeichen trennen in der Weiterverarbeitung die Spalten
      String text = StringCharUtils.shrinkString(String.join(" ", zweck).replace("Überweisung", "").replace(';', ',').replace("\"", ""));
      return new Umsatz(buchung, valuta != null ? valuta : buchung, text, betrag);
   }

   private static String datum(String text) {
      Matcher datum = DATUM.matcher(text);
      return datum.find() ? datum.group() : null;
   }

   /** Verweis auf die nächste Seite der Umsatzliste oder null auf der letzten. */
   static HtmlAnchor naechsteSeite(HtmlPage seite, int aktuelle) {
      HtmlAnchor weiter = null;
      for (Object element : seite.getByXPath("//*[contains(@class,'pagination')]//a[@href]")) {
         HtmlAnchor verweis = (HtmlAnchor)element;
         String beschriftung = text(verweis);
         if ("true".equals(verweis.getAttribute("aria-disabled")) || hatKlasse(verweis, "disabled") || verweis.getHrefAttribute().startsWith("#")) {
            continue;
         }
         if (beschriftung.equals(String.valueOf(aktuelle + 1))) {
            return verweis;
         }
         if (WEITER.matcher(beschriftung + " " + verweis.getAttribute("aria-label") + " " + verweis.getAttribute("title")).find()) {
            weiter = verweis;
         }
      }
      return weiter;
   }

   /** Knopf oder Verweis zum Abmelden oder null. */
   static HtmlElement abmeldeKnopf(HtmlPage seite) {
      HtmlElement knopf = seite.getFirstByXPath("//input[@value='abmelden']");
      if (knopf == null) {
         String bedienbar = "(self::a or self::button or self::input)";
         knopf = seite.getFirstByXPath("//*[" + bedienbar + " and ancestor-or-self::*[" + klasse("btn-logout") + "]]");
      }
      if (knopf == null) {
         knopf = seite.getFirstByXPath("//*[(self::a or self::button) and translate(normalize-space(.),'ABDELMN','abdelmn')='abmelden']");
      }
      return knopf;
   }

   static boolean istAbgemeldet(HtmlPage seite) {
      return hatKlasse(seite.getBody(), "logout-page") || hatKlasse(seite.getBody(), "login-page");
   }

   /** Elemente des Hauptteils mit Klassen, Feldnamen und Link-Pfaden (ohne Parameter); Ziffern als #, Wörter außer bekannten Überschriften als X. */
   static String aufbau(HtmlPage seite) {
      DomElement haupt = seite.getElementById("bob");
      StringBuilder ergebnis = new StringBuilder(MAX_ZEICHEN);
      beschreibe(haupt != null ? haupt : seite.getBody(), ergebnis);
      String text = StringCharUtils.shrinkString(ergebnis.toString());
      return text.length() > MAX_ZEICHEN ? text.substring(0, MAX_ZEICHEN) + " …" : text;
   }

   private static void beschreibe(DomNode knoten, StringBuilder ergebnis) {
      if (knoten instanceof DomText) {
         ergebnis.append(anonym(knoten.getTextContent())).append(' ');
      } else if (knoten instanceof DomElement element && !Set.of("script", "style", "svg", "option").contains(element.getTagName())) {
         ergebnis.append('<').append(element.getTagName());
         for (String merkmal : List.of("id", "class", "name", "type")) {
            if (element.hasAttribute(merkmal)) {
               ergebnis.append(' ').append(merkmal).append('=').append(element.getAttribute(merkmal).replaceAll("\\d", "#"));
            }
         }
         if (element.hasAttribute("href")) {
            ergebnis.append(" href=").append(element.getAttribute("href").replaceAll("[?#].*", "").replaceAll("[^/]*\\d[^/]*", "#"));
         }
         ergebnis.append("> ");
         knoten.getChildren().forEach(kind -> beschreibe(kind, ergebnis));
      }
   }

   private static String anonym(String text) {
      String ohneWoerter = WORT.matcher(text.replaceAll("\\s+", " ")).replaceAll(
         wort -> BEKANNT.contains(wort.group().toLowerCase(Locale.GERMAN)) ? wort.group() : "X"
      );
      return WORTFOLGE.matcher(ohneWoerter).replaceAll("X").replaceAll("\\d+", "#").trim();
   }

   private static String text(DomNode knoten) {
      return StringCharUtils.shrinkString(textOhne(knoten, null));
   }

   /** Alle Texte mit Leerzeichen dazwischen, sonst klebten Angaben aus benachbarten Elementen aneinander. */
   private static String textOhne(DomNode knoten, DomNode ausgelassen) {
      if (knoten.equals(ausgelassen)) {
         return "";
      }
      if (knoten instanceof DomText) {
         return knoten.getTextContent().replace('\u00a0', ' ');
      }
      StringBuilder text = new StringBuilder();
      knoten.getChildren().forEach(kind -> text.append(textOhne(kind, ausgelassen)).append(' '));
      return text.toString();
   }

   private static String ohneAbstand(String text) {
      return text.replaceAll("\\s", "").replaceAll("[\u2212\u2013]", "-");
   }

   private static String klasse(String name) {
      return "contains(concat(' ',normalize-space(@class),' '),' " + name + " ')";
   }

   private static boolean hatKlasse(DomElement element, String name) {
      return List.of(element.getAttribute("class").trim().split("\\s+")).contains(name);
   }
}
