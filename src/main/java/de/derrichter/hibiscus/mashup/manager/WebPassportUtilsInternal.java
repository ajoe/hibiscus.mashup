/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.manager;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Properties;

public class WebPassportUtilsInternal {
   public static Properties blzs;

   public static String bigDecimal2String(BigDecimal value) {
      DecimalFormat format = new DecimalFormat("0.##");
      DecimalFormatSymbols symbols = format.getDecimalFormatSymbols();
      symbols.setDecimalSeparator('.');
      format.setDecimalFormatSymbols(symbols);
      format.setDecimalSeparatorAlwaysShown(false);
      return format.format(value);
   }

   public static String getBLZData(String blz) {
      return blz != null ? blzs.getProperty(blz, "|||||") : "|||||";
   }

   public static String getNthToken(String st, int idx) {
      String[] parts = st.split("\\|");
      String ret = null;
      if (idx - 1 < parts.length) {
         ret = parts[idx - 1];
      } else {
         ret = "";
      }

      return ret;
   }

   public static String getAlgForBLZ(String blz) {
      String data = getBLZData(blz);
      return getNthToken(data, 4);
   }

   public static long string2Long(String st, long factor) {
      BigDecimal result = new BigDecimal(st);
      result = result.multiply(new BigDecimal(factor));
      return result.longValue();
   }

   public static String withCounter(String st, int idx) {
      return st + (idx != 0 ? "_" + Integer.toString(idx + 1) : "");
   }

   public static String[] getNextRelativePathElem(String currentPath, String targetPath) {
      String[] ret = null;
      if (targetPath.startsWith(currentPath + ".")) {
         ret = new String[2];
         String subPath = targetPath.substring(currentPath.length() + 1);
         int dotPosi = subPath.indexOf(46);
         if (dotPosi == -1) {
            dotPosi = subPath.length();
         }

         String nextPath = subPath.substring(0, dotPosi);
         String nextName = nextPath;
         int underscorePosi = nextPath.lastIndexOf(95);
         if (underscorePosi != -1) {
            nextName = nextPath.substring(0, underscorePosi);
         }

         ret[0] = nextName;
         ret[1] = nextPath;
      }

      return ret;
   }

   public static int getPosiOfNextDelimiter(String st, int posi) {
      int len = st.length();
      boolean quoting = false;

      while (posi < len) {
         char ch = st.charAt(posi);
         if (!quoting) {
            if (ch == '?') {
               quoting = true;
            } else if (ch == '@') {
               int endpos = st.indexOf(64, posi + 1);
               String binlen_st = st.substring(posi + 1, endpos);
               int binlen = Integer.parseInt(binlen_st);
               posi += binlen_st.length() + 1 + binlen;
            } else if (ch == '\'' || ch == '+' || ch == ':') {
               break;
            }
         } else {
            quoting = false;
         }

         posi++;
      }

      return posi;
   }

   public static String ba2string(byte[] ba) {
      StringBuffer ret = new StringBuffer();

      for (int i = 0; i < ba.length; i++) {
         int x = ba[i];
         if (x < 0) {
            x += 256;
         }

         String st = Integer.toString(x, 16);
         if (st.length() == 1) {
            st = "0" + st;
         }

         ret.append(st + " ");
      }

      return ret.toString();
   }

   public static String stripLeadingZeroes(String st) {
      String ret = null;
      if (st != null) {
         int start = 0;
         int l = st.length();

         while (start < l && st.charAt(start) == '0') {
            start++;
         }

         ret = st.substring(start);
      }

      return ret;
   }
}
