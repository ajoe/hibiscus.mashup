/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.utils;

import java.io.File;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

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
}
