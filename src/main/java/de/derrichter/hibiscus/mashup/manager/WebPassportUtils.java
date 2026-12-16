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

import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Hashtable;
import java.util.Properties;

public final class WebPassportUtils {
   public static final int LOG_NONE = 0;
   public static final int LOG_ERR = 1;
   public static final int LOG_WARN = 2;
   public static final int LOG_INFO = 3;
   public static final int LOG_DEBUG = 4;
   public static final int LOG_DEBUG2 = 5;
   public static final int LOG_INTERN = 6;
   private static Hashtable<ThreadGroup, Properties> configs;
   private static char[] base64table = new char[]{
      'A',
      'B',
      'C',
      'D',
      'E',
      'F',
      'G',
      'H',
      'I',
      'J',
      'K',
      'L',
      'M',
      'N',
      'O',
      'P',
      'Q',
      'R',
      'S',
      'T',
      'U',
      'V',
      'W',
      'X',
      'Y',
      'Z',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      'g',
      'h',
      'i',
      'j',
      'k',
      'l',
      'm',
      'n',
      'o',
      'p',
      'q',
      'r',
      's',
      't',
      'u',
      'v',
      'w',
      'x',
      'y',
      'z',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      '+',
      '/'
   };

   private static void initDataStructures() {
      configs = new Hashtable<>();
   }

   private WebPassportUtils() {
   }

   public static synchronized void init(Properties props) throws Exception {
      try {
         initThread(props);
         Logger.info("This is " + version());
      } catch (Exception e) {
         throw new Exception("*** error while initializing WebMashup for Hibiscus", e);
      }
   }

   public static synchronized void initThread(Properties props) throws Exception {
      ThreadGroup threadgroup = Thread.currentThread().getThreadGroup();

      try {
         Properties config = new Properties();
         if (props != null) {
            config.putAll(props);
         }

         synchronized (configs) {
            configs.put(threadgroup, config);
         }

         Logger.debug("initialized WebMashup for thread group " + threadgroup.getName());
      } catch (Exception ex) {
         throw new Exception("*** could not init WebMashup for thread group " + threadgroup.getName(), ex);
      }
   }

   public static synchronized void doneThread() throws NumberFormatException, Exception {
      Logger.debug("removing all data for current thread");
      ThreadGroup group = Thread.currentThread().getThreadGroup();
      configs.remove(group);
   }

   public static String getParam(String st, String def) throws Exception {
      Properties config = getParams();
      if (config == null) {
         throw new Exception("EXCMSG_THREAD_NOTINIT");
      } else {
         return config.getProperty(st, def);
      }
   }

   public static Properties getParams() {
      new Properties();
      ThreadGroup threadgroup = Thread.currentThread().getThreadGroup();
      synchronized (configs) {
         return configs.get(threadgroup);
      }
   }

   public static String getParam(String st) throws Exception {
      return getParam(st, null);
   }

   public static String getNameForBLZ(String blz) {
      String result = WebPassportUtilsInternal.getBLZData(blz);
      return WebPassportUtilsInternal.getNthToken(result, 1);
   }

   public static String getBICForBLZ(String blz) {
      String data = WebPassportUtilsInternal.getBLZData(blz);
      return WebPassportUtilsInternal.getNthToken(data, 3);
   }

   public static String getIBANForKonto(Konto k) throws RemoteException {
      String konto = k.getKontonummer();
      if (k.getUnterkonto() != null
         && k.getUnterkonto().length() > 0
         && k.getUnterkonto().matches("[0-9]{1,8}")
         && k.getKontonummer().length() + k.getUnterkonto().length() <= 10) {
         konto = konto + k.getUnterkonto();
      }

      String zeros = "0000000000";
      String filledKonto = zeros.substring(0, 10 - konto.length()) + konto;
      StringBuffer sb = new StringBuffer();
      sb.append(k.getBLZ());
      sb.append(filledKonto);
      sb.append("1314");
      sb.append("00");
      BigInteger mod = new BigInteger(sb.toString()).mod(new BigInteger("97"));
      String checksum = String.valueOf(98 - mod.intValue());
      if (checksum.length() < 2) {
         checksum = "0" + checksum;
      }

      StringBuffer result = new StringBuffer();
      result.append("DE");
      result.append(checksum);
      result.append(k.getBLZ());
      result.append(filledKonto);
      return result.toString();
   }

   public static String getWebHostForBLZ(String blz) {
      String data = WebPassportUtilsInternal.getBLZData(blz);
      return WebPassportUtilsInternal.getNthToken(data, 5);
   }

   public static String getPinTanWebURLForBLZ(String blz) {
      String data = WebPassportUtilsInternal.getBLZData(blz);
      return WebPassportUtilsInternal.getNthToken(data, 6);
   }

   public static void setParam(String key, String value) throws Exception {
      Properties config = getParams();
      if (config == null) {
         throw new Exception("EXCMSG_THREAD_NOTINIT");
      }

      synchronized (config) {
         if (value != null) {
            config.setProperty(key, value);
         } else {
            config.remove(key);
         }
      }
   }

   public static String data2hex(byte[] data) {
      StringBuffer ret = new StringBuffer();

      for (int i = 0; i < data.length; i++) {
         String st = Integer.toHexString(data[i]);
         if (st.length() == 1) {
            st = '0' + st;
         }

         st = st.substring(st.length() - 2);
         ret.append(st).append(" ");
      }

      return ret.toString();
   }

   public static String date2StringLocal(Date date) throws Exception {
      try {
         return DateFormat.getDateInstance(3).format(date);
      } catch (Exception e) {
         throw new Exception(date.toString());
      }
   }

   public static Date string2DateLocal(String date) throws Exception {
      try {
         return DateFormat.getDateInstance(3).parse(date);
      } catch (Exception e) {
         throw new Exception(date);
      }
   }

   public static String time2StringLocal(Date date) throws Exception {
      try {
         return DateFormat.getTimeInstance(3).format(date);
      } catch (Exception e) {
         throw new Exception(date.toString());
      }
   }

   public static Date string2TimeLocal(String date) throws Exception {
      try {
         return DateFormat.getTimeInstance(3).parse(date);
      } catch (Exception e) {
         throw new Exception(date);
      }
   }

   public static String datetime2StringLocal(Date date) throws Exception {
      try {
         return DateFormat.getDateTimeInstance(3, 3).format(date);
      } catch (Exception e) {
         throw new Exception(date.toString());
      }
   }

   public static Date strings2DateTimeLocal(String date, String time) throws Exception {
      try {
         Date ret;
         if (time != null) {
            ret = DateFormat.getDateTimeInstance(3, 3).parse(date + " " + time);
         } else {
            ret = DateFormat.getDateInstance(3).parse(date);
         }

         return ret;
      } catch (Exception e) {
         throw new Exception(date + " / " + time);
      }
   }

   public static String date2StringISO(Date date) {
      return new SimpleDateFormat("yyyy-MM-dd").format(date);
   }

   public static Date string2DateISO(String st) throws Exception {
      try {
         return new SimpleDateFormat("yyyy-MM-dd").parse(st);
      } catch (ParseException e) {
         throw new Exception(st);
      }
   }

   public static String time2StringISO(Date date) {
      return new SimpleDateFormat("HH:mm:ss").format(date);
   }

   public static Date string2TimeISO(String st) throws Exception {
      try {
         return new SimpleDateFormat("HH:mm:ss").parse(st);
      } catch (ParseException e) {
         throw new Exception(st);
      }
   }

   public static String datetime2StringISO(Date date) {
      return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
   }

   public static Date strings2DateTimeISO(String date, String time) throws Exception {
      if (date == null) {
         throw new Exception("*** date must not be null");
      }

      try {
         Date result;
         if (time != null) {
            result = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(date + " " + time);
         } else {
            result = new SimpleDateFormat("yyyy-MM-dd").parse(date);
         }

         return result;
      } catch (ParseException e) {
         throw new Exception(date + " / " + time);
      }
   }

   public static String encodeBase64(byte[] x) throws Exception {
      try {
         int origSize = x.length;
         if (origSize % 3 != 0) {
            byte[] temp = new byte[(origSize / 3 + 1) * 3];
            System.arraycopy(x, 0, temp, 0, origSize);
            x = temp;
         }

         StringBuffer ret = new StringBuffer();

         for (int readPos = 0; readPos < x.length << 3; readPos += 6) {
            int modulus = readPos & 7;
            if (readPos >> 3 < origSize) {
               int value;
               if (modulus <= 2) {
                  value = x[readPos >> 3] >> 2 - modulus & 63;
               } else {
                  value = x[readPos >> 3] << modulus - 2 & 63 | x[(readPos >> 3) + 1] >> 10 - modulus & (1 << modulus - 2) - 1;
               }

               ret.append(base64table[value]);
            } else {
               ret.append('=');
            }
         }

         return ret.toString();
      } catch (Exception ex) {
         throw new Exception("EXCMSG_UTIL_ENCB64" + ex);
      }
   }

   public static byte[] decodeBase64(String st) throws Exception {
      try {
         byte[] source = st.getBytes();
         byte[] ret = new byte[st.length()];
         int retlen = 0;
         int needFromFirst = 6;
         int needFromSecond = 2;
         boolean abort = false;
         int byteCounter = 0;
         int[] values = new int[2];

         for (int readPos = 0; readPos < source.length; readPos++) {
            values[0] = 0;
            values[1] = 0;

            for (int step = 0; step < 2; step++) {
               int value = 0;

               while (readPos + step < source.length) {
                  value = source[readPos + step];
                  if (value >= 48 && value <= 57 || value >= 65 && value <= 90 || value >= 97 && value <= 122 || value == 43 || value == 47 || value == 61) {
                     break;
                  }

                  readPos++;
               }

               if ((value < 48 || value > 57) && (value < 65 || value > 90) && (value < 97 || value > 122) && value != 43 && value != 47) {
                  abort = true;
                  break;
               }

               if ((char)value == '/') {
                  value = 63;
               } else if ((char)value == '+') {
                  value = 62;
               } else if ((char)value <= '9') {
                  value = 52 + value - 48;
               } else if ((char)value <= 'Z') {
                  value -= 65;
               } else {
                  value = 26 + value - 97;
               }

               if (step == 0) {
                  values[0] = value << 8 - needFromFirst & 0xFF;
               } else {
                  values[1] = value >> 6 - needFromSecond & 0xFF;
               }
            }

            if (abort) {
               break;
            }

            ret[retlen++] = (byte)(values[0] | values[1]);
            if ((byteCounter & 3) == 2) {
               readPos++;
               byteCounter++;
               needFromFirst = 6;
               needFromSecond = 2;
            } else {
               needFromFirst = 6 - needFromSecond;
               needFromSecond = 8 - needFromFirst;
            }

            byteCounter++;
         }

         byte[] ret2 = new byte[retlen];
         System.arraycopy(ret, 0, ret2, 0, retlen);
         return ret2;
      } catch (Exception ex) {
         throw new Exception("EXCMSG_UTIL_DECB64" + ex);
      }
   }

   public static BigDecimal string2BigDecimal(String st) {
      BigDecimal result = new BigDecimal(st);
      result = result.setScale(2, RoundingMode.HALF_EVEN); // Fork 1.0.10: Ergebnis von setScale wurde verworfen (BigDecimal ist unveränderlich)
      return result;
   }

   public static String bigDecimal2String(BigDecimal value) {
      DecimalFormat format = new DecimalFormat("0.00");
      DecimalFormatSymbols symbols = format.getDecimalFormatSymbols();
      symbols.setDecimalSeparator('.');
      format.setDecimalFormatSymbols(symbols);
      format.setDecimalSeparatorAlwaysShown(true);
      return format.format(value);
   }

   @Deprecated
   public static double string2Value(String st) {
      return Double.parseDouble(st);
   }

   @Deprecated
   public static String value2String(double value) {
      DecimalFormat format = new DecimalFormat("0.00");
      DecimalFormatSymbols symbols = format.getDecimalFormatSymbols();
      symbols.setDecimalSeparator('.');
      format.setDecimalFormatSymbols(symbols);
      format.setDecimalSeparatorAlwaysShown(true);
      return format.format(value);
   }

   public static String version() {
      return "WebSync4Java-1.0.0";
   }

   static {
      initDataStructures();
   }
}
