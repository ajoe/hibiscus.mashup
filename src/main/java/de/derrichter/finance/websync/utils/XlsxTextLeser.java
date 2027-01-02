/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest das erste Arbeitsblatt einer .xlsx-Auswertung ohne die großen
 * Excel-Bibliotheken, also ohne Apache POI (seit 1.0.25 nicht mehr im Plugin). Eine .xlsx ist ein ZIP-Paket mit XML-Teilen; gelesen werden mit Mitteln des JDK
 * (java.util.zip und StAX) genau die Teile, die für den Text des ersten Blatts nötig sind. Die
 * Zelltexte entsprechen Cell.toString() von Apache POI, denn genau diesen Text verarbeiten die
 * Institute weiter – verglichen in XlsxTextLeserTest und XlsxBankauszugTest. Datumswerte
 * gibt ExcelDatum aus; Apache POI wird nicht mehr gebraucht.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * Liest das erste Arbeitsblatt einer .xlsx ohne die großen Excel-Bibliotheken. Der Text einer Zelle
 * entspricht {@code Cell.toString()} von Apache POI, weil die Institute genau diesen Text
 * weiterverarbeiten:
 * <ul>
 * <li>eine Formel liefert ihren Formeltext, nicht das Ergebnis,</li>
 * <li>ein Wahrheitswert liefert {@code TRUE} oder {@code FALSE},</li>
 * <li>eine Fehlerzelle liefert ihren Fehlertext (z. B. {@code #DIV/0!}),</li>
 * <li>eine leere Zelle liefert einen leeren Text,</li>
 * <li>eine Zahl mit Datumsformat liefert den Datumstext ihres Formats (z. B. {@code 05.12.2026}),</li>
 * <li>jede andere Zahl liefert ihren Wert ohne aufgefüllte Nachkommastellen ({@code -1234.56},
 * {@code 99.5}).</li>
 * </ul>
 * Eine Zelle, die in der Datei fehlt, fehlt auch hier – sie rückt nicht nach, genau wie bei Apache
 * POI. Gezählt wird nur das eigentliche Blatt ({@code <sheetData>}); Kopfzeilen-Wiederholungen und
 * Kommentare bleiben unberücksichtigt.
 */
public class XlsxTextLeser {

   /** Namensraum der Beziehungs-Attribute (r:id). */
   private static final String NS_R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

   private static final Pattern MASKIERT = Pattern.compile("_x([0-9A-Fa-f]{4})_");

   private XlsxTextLeser() {
      /* nur statische Methoden */
   }

   /**
    * Gibt die Zellentexte des ersten Arbeitsblatts zurück, Zeile für Zeile.
    *
    * @param datei
    *           die .xlsx-Datei
    * @return eine Liste pro gelesener Zeile mit den Texten der vorhandenen Zellen, in Spaltenreihenfolge
    * @throws IOException
    *            bei einer unlesbaren Datei oder wenn sie keine Arbeitsmappe im .xlsx-Format ist
    */
   public static List<List<String>> getZellen(File datei) throws IOException {
      try (ZipFile zip = new ZipFile(datei)) {
         String blatt = erstesArbeitsblatt(zip);
         List<String> wortliste = liesWortliste(zip);
         Formate formate = liesFormate(zip);
         formate.ab1904 = zaehltAb1904(zip); // Fork 1.0.25
         return liesBlatt(zip, blatt, wortliste, formate);
      } catch (XMLStreamException e) {
         throw new IOException("Die Auswertung ließ sich nicht als .xlsx lesen: " + e.getMessage(), e);
      }
   }

   // --------------------------------------------------------------------------------------------
   // Welches Blatt ist das erste?
   // --------------------------------------------------------------------------------------------

   /**
    * Name des XML-Teils mit dem ersten Arbeitsblatt, so wie die Mappe es selbst angibt: das erste
    * {@code <sheet>}-Element in xl/workbook.xml und die dazugehörige Beziehung.
    */
   private static String erstesArbeitsblatt(ZipFile zip) throws IOException, XMLStreamException {
      String blattname = null;
      String beziehungsId = null;

      ZipEntry eintrag = eintrag(zip, "xl/workbook.xml");
      if (eintrag != null) {
         XMLStreamReader leser = oeffne(zip, eintrag);
         try {
            while (leser.hasNext()) {
               leser.next();
               if (startElement(leser, "sheet")) {
                  blattname = attribut(leser, "name");
                  beziehungsId = beziehungId(leser);
                  break;
               }
            }
         } finally {
            leser.close();
         }
      }

      if (beziehungsId == null) {
         // So beschreibt die Datei selbst das Blatt. POI nimmt in diesem Fall ebenso das erste Blatt.
         Logger.warn("[WebSync:XlsxTextLeser] keine Blatt-Angabe in xl/workbook.xml – es wird "
            + "xl/worksheets/sheet1.xml gelesen");
         return "xl/worksheets/sheet1.xml";
      }

      Map<String, String> beziehungen = new HashMap<>();
      eintrag = eintrag(zip, "xl/_rels/workbook.xml.rels");
      if (eintrag != null) {
         XMLStreamReader leser = oeffne(zip, eintrag);
         try {
            while (leser.hasNext()) {
               leser.next();
               if (startElement(leser, "Relationship")) {
                  String id = attribut(leser, "Id");
                  String ziel = attribut(leser, "Target");
                  if (id != null && ziel != null && !beziehungen.containsKey(id)) {
                     beziehungen.put(id, ziel);
                  }
               }
            }
         } finally {
            leser.close();
         }
      }

      String ziel = beziehungen.get(beziehungsId);
      if (ziel == null) {
         throw new IOException("Das erste Arbeitsblatt \"" + blattname
            + "\" wird in der Auswertung nicht aufgelöst (" + beziehungsId + ")");
      }

      String teil = teilname("xl", ziel);
      if (eintrag(zip, teil) == null) {
         throw new IOException("Das erste Arbeitsblatt \"" + blattname + "\" fehlt in der Auswertung (" + teil + ")");
      }
      return teil;
   }

   /** Ob die Mappe ihre Datumswerte ab 1904 statt ab 1900 zählt (Fork 1.0.25; Excel für Mac hat das lange so gespeichert). */
   private static boolean zaehltAb1904(ZipFile zip) throws IOException, XMLStreamException {
      ZipEntry eintrag = eintrag(zip, "xl/workbook.xml");
      if (eintrag == null) {
         return false;
      }
      XMLStreamReader leser = oeffne(zip, eintrag);
      try {
         while (leser.hasNext()) {
            leser.next();
            if (startElement(leser, "workbookPr")) {
               String ab1904 = attribut(leser, "date1904");
               return "1".equals(ab1904) || "true".equals(ab1904);
            }
         }
         return false;
      } finally {
         leser.close();
      }
   }

   /** Ziel einer Beziehung (z. B. "worksheets/sheet1.xml") als Pfad im ZIP ("xl/worksheets/sheet1.xml"). */
   private static String teilname(String ordner, String ziel) {
      List<String> teile = new ArrayList<>();
      if (!ziel.startsWith("/")) {
         for (String teil : ordner.split("/")) {
            if (!teil.isEmpty()) {
               teile.add(teil);
            }
         }
      }

      for (String teil : ziel.replace('\\', '/').split("/")) {
         if (teil.equals("..")) {
            if (!teile.isEmpty()) {
               teile.remove(teile.size() - 1);
            }
         } else if (!teil.isEmpty() && !teil.equals(".")) {
            teile.add(teil);
         }
      }
      return String.join("/", teile);
   }

   // --------------------------------------------------------------------------------------------
   // Gemeinsame Texte (sharedStrings.xml) und Zellformate (styles.xml)
   // --------------------------------------------------------------------------------------------

   /**
    * Die gemeinsamen Texte aus xl/sharedStrings.xml; der Listenindex steht in der Zelle. Die Texte
    * können aus mehreren {@code <t>}-Stücken bestehen (aufgeteilter Text); Aussprache-Hinweise
    * ({@code <rPh>}) gehören nicht dazu.
    */
   private static List<String> liesWortliste(ZipFile zip) throws IOException, XMLStreamException {
      List<String> worte = new ArrayList<>();

      ZipEntry eintrag = eintrag(zip, "xl/sharedStrings.xml");
      if (eintrag == null) {
         return worte; // eine Mappe ohne gemeinsame Texte ist erlaubt
      }

      XMLStreamReader leser = oeffne(zip, eintrag);
      try {
         while (leser.hasNext()) {
            leser.next();
            if (startElement(leser, "si")) {
               worte.add(stuecktext(leser, "si"));
            }
         }
      } finally {
         leser.close();
      }
      return worte;
   }

   /** Die Zellformate der Mappe: für jedes {@code <xf>} in {@code <cellXfs>} dessen Formatnummer. */
   private static Formate liesFormate(ZipFile zip) throws IOException, XMLStreamException {
      Formate formate = new Formate();

      ZipEntry eintrag = eintrag(zip, "xl/styles.xml");
      if (eintrag == null) {
         return formate; // ohne Formate ist alles "General"
      }

      XMLStreamReader leser = oeffne(zip, eintrag);
      try {
         int inZellformaten = 0; // größer 0, während <cellXfs> gelesen wird
         while (leser.hasNext()) {
            leser.next();
            if (startElement(leser, "numFmt")) {
               String nummer = attribut(leser, "numFmtId");
               String kette = attribut(leser, "formatCode");
               if (nummer != null && kette != null) {
                  try {
                     formate.eigene.put(Integer.valueOf(nummer.trim()), kette);
                  } catch (NumberFormatException e) {
                     Logger.warn("[WebSync:XlsxTextLeser] undekierter Formatindex in styles.xml: " + nummer);
                  }
               }
            } else if (startElement(leser, "cellXfs")) {
               inZellformaten++;
            } else if (inZellformaten > 0 && startElement(leser, "xf")) {
               String nummer = attribut(leser, "numFmtId");
               formate.zellen.add(nummer == null ? Integer.valueOf(0) : Integer.valueOf(nummer.trim()));
            } else if (endElement(leser, "cellXfs")) {
               inZellformaten--;
            }
         }
      } catch (NumberFormatException e) {
         throw new IOException("Die Zellformate der Auswertung sind undekierbar", e);
      } finally {
         leser.close();
      }
      return formate;
   }

   /** Die Formate einer Mappe: die Zellformatliste {@code <cellXfs>} und die zusätzlichen Formate. */
   private static class Formate {
      /** Formatnummern in derselben Reihenfolge wie die Liste – eine Zelle wählt darin über "s". */
      final List<Integer> zellen = new ArrayList<>();

      /** Zusätzliche Formate aus {@code <numFmts>} nach ihrer Nummer. */
      final Map<Integer, String> eigene = new HashMap<>();

      /** Datumswerte zählen ab 1904 statt ab 1900. */
      boolean ab1904;

      /** Formatnummer des Zellformats mit dem gegebenen Index; "General", wenn es das nicht gibt. */
      int nummer(int index) {
         return index >= 0 && index < zellen.size() ? zellen.get(index).intValue() : 0;
      }

      /** Formatkette zur Formatnummer, "General", wenn die Datei für sie kein Format nennt. */
      String kette(int formatnummer) {
         String kette = eigene.get(Integer.valueOf(formatnummer));
         if (kette != null) {
            return kette;
         }
         return ExcelDatum.eingebautesFormat(formatnummer);
      }
   }

   // --------------------------------------------------------------------------------------------
   // Das Blatt selbst
   // --------------------------------------------------------------------------------------------

   private static List<List<String>> liesBlatt(ZipFile zip, String teil, List<String> wortliste, Formate formate)
      throws IOException, XMLStreamException {
      ZipEntry eintrag = eintrag(zip, teil);
      if (eintrag == null) {
         throw new IOException("In der Auswertung fehlt das Arbeitsblatt (" + teil + ")");
      }

      // Zeilen und Zellen nach ihrer Nummer: so entsteht dieselbe Reihenfolge wie bei Apache POI,
      // auch wenn eine Datei Zeilen oder Zellen in anderer Reihenfolge oder doppelt enthalten sollte.
      TreeMap<Integer, TreeMap<Integer, String>> zeilen = new TreeMap<>();

      XMLStreamReader leser = oeffne(zip, eintrag);
      try {
         int letzteZeilennummer = -1;
         boolean inSheetData = false;
         TreeMap<Integer, String> aktuelleZeile = null;

         while (leser.hasNext()) {
            int ereignis = leser.next();
            String name = name(leser);

            if (ereignis == XMLStreamConstants.START_ELEMENT) {
               if (name.equals("sheetData")) {
                  inSheetData = true;
               } else if (name.equals("row") && inSheetData) {
                  letzteZeilennummer = zeilennummer(leser, letzteZeilennummer);
                  aktuelleZeile = new TreeMap<>();
                  zeilen.put(Integer.valueOf(letzteZeilennummer), aktuelleZeile);
               } else if (name.equals("c") && aktuelleZeile != null) {
                  String bezug = attribut(leser, "r");
                  String text = liesZellText(leser, wortliste, formate);
                  int spalte = spaltennummer(bezug);
                  if (spalte < 0) {
                     // Ohne Bezugsangabe hilft die Reihenfolge in der Datei weiter.
                     spalte = aktuelleZeile.isEmpty() ? 0 : aktuelleZeile.lastKey().intValue() + 1;
                  }
                  aktuelleZeile.put(Integer.valueOf(spalte), text);
               }
            } else if (ereignis == XMLStreamConstants.END_ELEMENT && name.equals("sheetData")) {
               inSheetData = false;
            }
         }
      } finally {
         leser.close();
      }

      List<List<String>> blatt = new ArrayList<>();
      for (TreeMap<Integer, String> zeile : zeilen.values()) {
         blatt.add(new ArrayList<>(zeile.values()));
      }
      return blatt;
   }

   /**
    * Text einer Zelle: liest {@code <c>} bis zu seinem Ende zusammen und gibt den Text zurück, den
    * Apache POI für diese Zelle liefern würde. Der Leser steht danach hinter der Zelle.
    */
   private static String liesZellText(XMLStreamReader leser, List<String> wortliste, Formate formate)
      throws XMLStreamException {
      String bezug = attribut(leser, "r");
      String typ = attribut(leser, "t");
      int stil = 0;
      String stilText = attribut(leser, "s");
      if (stilText != null) {
         try {
            stil = Integer.parseInt(stilText.trim());
         } catch (NumberFormatException e) {
            Logger.warn("[WebSync:XlsxTextLeser] undekierter Zellformat-Index in Zelle " + bezug + ": " + stilText);
         }
      }

      String wert = null;
      String formel = null;
      String formelArt = null;

      while (leser.hasNext()) {
         int ereignis = leser.next();
         String name = name(leser);
         if (ereignis == XMLStreamConstants.START_ELEMENT) {
            if (name.equals("f")) {
               formelArt = attribut(leser, "t");
               formel = leser.getElementText();
            } else if (name.equals("v")) {
               wert = leser.getElementText();
            } else if (name.equals("is")) {
               wert = stuecktext(leser, "is");
            }
         } else if (ereignis == XMLStreamConstants.END_ELEMENT && name.equals("c")) {
            break;
         }
      }

      return zelltext(bezug, typ, stil, wert, formel, formelArt, wortliste, formate);
   }

   /**
    * Text einer Zelle aus ihren Teilen, entsprechend {@code Cell.toString()} von Apache POI.
    *
    * @param bezug
    *           die Zelladresse (nur für Meldungen)
    * @param typ
    *           der Typvermerk {@code t} der Zelle, ohne Vermerk null
    * @param stil
    *           der Index des Zellformats, wie die Zelle ihn in {@code s} angibt
    * @param wert
    *           der gespeicherte Wert der Zelle (bei "s" die Nummer des gemeinsamen Texts)
    * @param formel
    *           der Formeltext der Zelle, wenn sie eine Formel hat
    * @param formelArt
    *           die Art der Formel ("shared" bei einer mitgelieferten Formel)
    */
   private static String zelltext(String bezug, String typ, int stil, String wert, String formel, String formelArt,
      List<String> wortliste, Formate formate) {
      if (formel != null && !formel.isEmpty()) {
         // Apache POI liefert den Formeltext, nicht das Ergebnis.
         return formel;
      }
      if (formel != null && "shared".equals(formelArt)) {
         // Eine mitgelieferte Formel hat ihren Text nur bei der ersten Zelle der Gruppe. Apache POI
         // rechnet sie in die Bezüge dieser Zelle um; das geschieht hier nicht, weil Kontoauszüge
         // solche Formeln nicht enthalten. Gelesen wird der gespeicherte Wert.
         Logger.warn("[WebSync:XlsxTextLeser] mitgelieferte Formel in Zelle " + bezug
            + " – gelesen wird der gespeicherte Wert");
      }

      if (typ == null) {
         return zahlOderLeer(stil, wert, formate);
      }
      switch (typ) {
         case "s" :
            return gemeinsameText(wert, wortliste);
         case "inlineStr" :
            return entschluesselt(wert);
         case "b" :
            return bool(wert);
         case "str" :
            return entschluesselt(wert);
         case "e" : // Fehlertext, zum Beispiel #DIV/0!
         case "d" :
            // Datum als Text nach ISO 8601 – Apache POI kann damit nicht umgehen und wirft. Da solche
            // Dateien in Kontoauszügen nicht vorkommen, wird hier der Text genommen.
            return wert == null ? "" : wert;
         default :
            return zahlOderLeer(stil, wert, formate);
      }
   }

   /** Wie Apache POI: ohne {@code <v>} ist die Zelle leer, mit leerem {@code <v>} steht dort die Null (Fork 1.0.25). */
   private static String zahlOderLeer(int stil, String wert, Formate formate) {
      if (wert == null) {
         return "";
      }
      return zahl(stil, wert.isEmpty() ? "0" : wert, formate);
   }

   /** Löst maskierte Zeichen auf, zum Beispiel {@code _x000D_} für einen Wagenrücklauf (Fork 1.0.25). */
   private static String entschluesselt(String text) {
      if (text == null) {
         return "";
      }
      return MASKIERT.matcher(text).replaceAll(treffer -> Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(treffer.group(1), 16))));
   }

   /** Wahrheitswert als Text, so wie Apache POI ihn schreibt. */
   private static String bool(String wert) {
      return wert != null && !wert.isEmpty() && wert.charAt(0) == '1' ? "TRUE" : "FALSE";
   }

   /** Gemeinsamen Text zu seiner Nummer. */
   private static String gemeinsameText(String wert, List<String> wortliste) {
      if (wert == null) {
         return "";
      }

      int nummer;
      try {
         nummer = (int) Double.parseDouble(wert.trim());
      } catch (NumberFormatException e) {
         throw new IllegalStateException("In der Auswertung steht anstelle einer Textnummer: " + wert, e);
      }

      if (nummer < 0 || nummer >= wortliste.size()) {
         throw new IllegalStateException(
            "In der Auswertung verweist eine Zelle auf Text Nummer " + nummer + ", den es nicht gibt");
      }
      return entschluesselt(wortliste.get(nummer));
   }

   /** Zahl mit ihrem Zellformat: ein Datumsformat ergibt den Datumstext, sonst der reine Wert. */
   private static String zahl(int stil, String wert, Formate formate) {
      final double zahl;
      try {
         zahl = Double.parseDouble(wert.trim());
      } catch (NumberFormatException e) {
         // Apache POI wirft an dieser Stelle ebenfalls – die Auswertung ist nicht lesbar.
         throw new IllegalStateException("In der Auswertung steht keine Zahl: " + wert, e);
      }

      // Als Datum gilt eine Zahl nur, wenn sie eines sein kann. Negative Zahlen bleiben deshalb ihr reiner Wert.
      return ExcelDatum.text(zahl, formate.kette(formate.nummer(stil)), formate.ab1904).orElseGet(() -> Double.toString(zahl));
   }

   // --------------------------------------------------------------------------------------------
   // Kleinigkeiten
   // --------------------------------------------------------------------------------------------

   /**
    * Liest ein Element bis zu seinem Ende und fügt die Texte seiner {@code <t>}-Kinder aneinander –
    * für gemeinsame Texte ({@code <si>}) und Texte in der Zelle ({@code <is>}). Aussprache-Hinweise
    * ({@code <rPh>}) werden übersprungen.
    */
   private static String stuecktext(XMLStreamReader leser, String ende) throws XMLStreamException {
      StringBuilder text = new StringBuilder();
      int aussprache = 0;

      while (leser.hasNext()) {
         int ereignis = leser.next();
         String name = name(leser);
         if (ereignis == XMLStreamConstants.START_ELEMENT) {
            if (name.equals("rPh")) {
               aussprache++;
            } else if (name.equals("t") && aussprache == 0) {
               text.append(leser.getElementText());
            }
         } else if (ereignis == XMLStreamConstants.END_ELEMENT) {
            if (name.equals("rPh") && aussprache > 0) {
               aussprache--;
            } else if (name.equals(ende) && aussprache == 0) {
               break;
            }
         }
      }
      return text.toString();
   }

   private static XMLStreamReader oeffne(ZipFile zip, ZipEntry eintrag) throws IOException, XMLStreamException {
      // Die Auswertungen kommen von fremden Rechnern: keine DTD und keine äußeren Dateien. Die Fabrik wird hier
      // angelegt (nicht in einem Feld), damit die XXE-Prüfung von FindSecBugs die Einstellungen sieht.
      XMLInputFactory fabrik = XMLInputFactory.newFactory();
      fabrik.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
      fabrik.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
      InputStream in = zip.getInputStream(eintrag);
      try {
         return fabrik.createXMLStreamReader(in);
      } catch (XMLStreamException e) {
         try {
            in.close();
         } catch (IOException abschliessen) {
            e.addSuppressed(abschliessen);
         }
         throw e;
      }
   }

   /** Eintrag im ZIP, nachlässig gegenüber einem führenden Schrägstrich und der Großschreibung. */
   private static ZipEntry eintrag(ZipFile zip, String teil) {
      ZipEntry eintrag = zip.getEntry(teil);
      if (eintrag != null) {
         return eintrag;
      }
      eintrag = zip.getEntry(teil.startsWith("/") ? teil.substring(1) : "/" + teil);
      if (eintrag != null) {
         return eintrag;
      }
      for (Enumeration<? extends ZipEntry> alle = zip.entries(); alle.hasMoreElements();) {
         ZipEntry anderer = alle.nextElement();
         if (anderer.getName().replaceFirst("^/", "").equalsIgnoreCase(teil)) {
            return anderer;
         }
      }
      return null;
   }

   /** wahr, wenn der Leser auf dem Anfang des Elements mit dem gegebenen Namen steht. */
   private static boolean startElement(XMLStreamReader leser, String name) {
      return leser.getEventType() == XMLStreamConstants.START_ELEMENT && name.equals(name(leser));
   }

   /** wahr, wenn der Leser auf dem Ende des Elements mit dem gegebenen Namen steht. */
   private static boolean endElement(XMLStreamReader leser, String name) {
      return leser.getEventType() == XMLStreamConstants.END_ELEMENT && name.equals(name(leser));
   }

   /**
    * Name des aktuellen Elements ohne Namensraum. StAX erlaubt den Aufruf nur bei Element-Ereignissen
    * und wirft bei allen anderen – damit die Vergleiche überall gleich laufen, gibt es für sie einen
    * leeren Text.
    */
   private static String name(XMLStreamReader leser) {
      int ereignis = leser.getEventType();
      if (ereignis != XMLStreamConstants.START_ELEMENT && ereignis != XMLStreamConstants.END_ELEMENT) {
         return "";
      }
      String name = leser.getLocalName();
      return name == null ? "" : name;
   }

   /** Attributwert ohne Namensraum. */
   private static String attribut(XMLStreamReader leser, String name) {
      return leser.getAttributeValue(null, name);
   }

   /** r:id eines Elements, gleichgültig mit welchem Präfix die Datei den Namensraum bindet. */
   private static String beziehungId(XMLStreamReader leser) {
      String id = leser.getAttributeValue(NS_R, "id");
      if (id != null) {
         return id;
      }
      for (int i = 0; i < leser.getAttributeCount(); i++) {
         if (leser.getAttributeLocalName(i).equals("id")) {
            return leser.getAttributeValue(i);
         }
      }
      return null;
   }

   /** Zeilennummer aus dem r-Attribut der Zeile; ohne Angabe die Zeile nach der letzten gelesenen. */
   private static int zeilennummer(XMLStreamReader leser, int letzteZeilennummer) {
      String bezug = attribut(leser, "r");
      if (bezug == null) {
         return letzteZeilennummer + 1;
      }
      try {
         return Integer.parseInt(bezug.replaceAll("[^0-9]", ""));
      } catch (NumberFormatException e) {
         return letzteZeilennummer + 1;
      }
   }

   /** Spaltennummer eines Zellbezugs ("C5" -> 2); ohne Buchstaben -1. */
   private static int spaltennummer(String bezug) {
      if (bezug == null) {
         return -1;
      }
      int spalte = 0;
      boolean buchstaben = false;
      for (int i = 0; i < bezug.length(); i++) {
         char zeichen = Character.toUpperCase(bezug.charAt(i));
         if (zeichen >= 'A' && zeichen <= 'Z') {
            spalte = spalte * 26 + (zeichen - 'A' + 1);
            buchstaben = true;
         } else {
            break;
         }
      }
      return buchstaben ? spalte - 1 : -1;
   }
}
