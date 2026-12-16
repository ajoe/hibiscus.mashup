/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.utils;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;
import org.htmlunit.html.HtmlPage;

public class SysUtils {
   public static final String SUPPORT_TEMP_PATH = System.getProperty("java.io.tmpdir") + File.separator + "finance.websync.supportpack" + File.separator;

   public static Date getDate(int year, int month, int day) throws ParseException {
      Calendar cal = Calendar.getInstance();
      cal.set(1, year);
      cal.set(2, month);
      cal.set(5, day);
      Date dateRepresentation = cal.getTime();
      DateFormat formatter = new SimpleDateFormat("dd.MM.yyyy");
      return formatter.parse(formatter.format(dateRepresentation));
   }

   public static int getWeekDay(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(7);
   }

   public static int getDay(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(5);
   }

   public static int getMonth(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(2);
   }

   public static int getYear(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(1);
   }

   public static int getHour(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(10);
   }

   public static int getMinutes(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(12);
   }

   public static int getSeconds(Date time) {
      Calendar cal = Calendar.getInstance();
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      return cal.get(13);
   }

   public static Date setHour(Date time, int hours) {
      System.out.println("Entwickler's Datum-Check [date for cal]: " + String.valueOf(time));
      Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"));
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      System.out.println("Entwickler's Datum-Check [cal toSetHour Time]: " + String.valueOf(cal));
      cal.set(11, hours);
      System.out.println("Entwickler's Datum-Check [cal Time after set Hour]: " + String.valueOf(cal));
      Date dateRepresentation = cal.getTime();
      System.out.println("Entwickler's Datum-Check [dateRepresentation from cal]: " + String.valueOf(dateRepresentation));
      return dateRepresentation;
   }

   public static Date setMinutes(Date time, int minutes) {
      System.out.println("Entwickler's Datum-Check [date for cal]: " + String.valueOf(time));
      Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"));
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      System.out.println("Entwickler's Datum-Check [cal toSetMinutes Time]: " + String.valueOf(cal));
      cal.set(12, minutes);
      System.out.println("Entwickler's Datum-Check [cal Time after set Minutes]: " + String.valueOf(cal));
      Date dateRepresentation = cal.getTime();
      System.out.println("Entwickler's Datum-Check [dateRepresentation from cal]: " + String.valueOf(dateRepresentation));
      return dateRepresentation;
   }

   public static Date setSeconds(Date time, int seconds) {
      System.out.println("Entwickler's Datum-Check [date for cal]: " + String.valueOf(time));
      Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"));
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      System.out.println("Entwickler's Datum-Check [cal toSetSeconds Time]: " + String.valueOf(cal));
      cal.set(13, seconds);
      System.out.println("Entwickler's Datum-Check [cal Time after set Seconds]: " + String.valueOf(cal));
      Date dateRepresentation = cal.getTime();
      System.out.println("Entwickler's Datum-Check [dateRepresentation from cal]: " + String.valueOf(dateRepresentation));
      return dateRepresentation;
   }

   public static Date setDateTimeToZero(Date time) {
      System.out.println("Entwickler's Datum-Check [date for cal]: " + String.valueOf(time));
      Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Berlin"));
      Date givenDate = new Date(time.getTime());
      cal.setTime(givenDate);
      System.out.println("Entwickler's Datum-Check [cal toSetSeconds Time]: " + String.valueOf(cal));
      cal.set(13, 0);
      cal.set(12, 0);
      cal.set(10, 0);
      System.out.println("Entwickler's Datum-Check [cal Time after set Seconds]: " + String.valueOf(cal));
      Date dateRepresentation = cal.getTime();
      System.out.println("Entwickler's Datum-Check [dateRepresentation from cal]: " + String.valueOf(dateRepresentation));
      return dateRepresentation;
   }

   public static Double getDoubleFromZahl(String s) {
      return Double.parseDouble(s.replace(".", "").replace(",", "."));
   }

   public static String[] parse(String line) {
      if (line != null && line.length() != 0) {
         List<String> out = new ArrayList<>();
         String rest = line.trim();
         int lastpos = 0;

         while (rest.length() > 0) {
            if (rest.length() < 28) {
               out.add(rest);
               rest = "";
            } else {
               int pos = rest.indexOf(32, lastpos + 1);
               boolean zulang = pos > 27 || pos == -1; // Fork 1.0.10: war pos > 28, Zeilen bis 28 statt 27 Zeichen
               if (lastpos == 0 && zulang) {
                  out.add(rest.substring(0, 27));
                  rest = rest.substring(27).trim();
               } else if (!zulang) {
                  lastpos = pos;
               } else {
                  out.add(rest.substring(0, lastpos));
                  rest = rest.substring(lastpos + 1).trim();
                  lastpos = 0;
               }
            }
         }

         return out.toArray(new String[0]);
      } else {
         return new String[0];
      }
   }

   public static void writePage(HtmlPage page, String s) throws Exception {
      BufferedWriter out = new BufferedWriter(new FileWriter("/tmp/" + s + ".txt"));
      out.write(page.getUrl() + "\n");
      out.write("===============================================\n");
      out.write(page.asNormalizedText() + "\n");
      out.write("===============================================\n");
      out.close();
      out = new BufferedWriter(new FileWriter("/tmp/" + s + ".xml"));
      out.write(page.asXml());
      out.close();
   }
}
