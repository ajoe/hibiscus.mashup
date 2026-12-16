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

import com.opencsv.CSVParserBuilder;
import de.willuhn.logging.Logger;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvValidationException;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Base64.Decoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.htmlunit.html.HtmlRadioButtonInput;

public class StringCharUtils {

   public static String shrinkWhitespaces(String item) {
      item = item.trim();
      item = item.replaceAll("^ +", "");
      item = item.replaceAll(" +", " ");
      return item.replaceAll(" +$", "");
   }

   public static String shrinkString(String item) {
      if (isNullOrEmpty(item)) {
         item = "";
      }

      item = item.trim();
      item = item.replaceAll("\\s+", " ");
      item = item.replaceAll("\\t\\n\\x0B\\f\\r", "");
      return item.replaceAll("\u0080", "");
   }

   public static boolean isNullOrEmpty(String str) {
      return str == null || str.length() == 0;
   }

   public static boolean isNullOrEmptyOrNothing(String str) {
      return str == null || str.length() == 0 || str.matches("\\s+");
   }

   public static String HEXtoChar(String original) {
      String StringfromHEX = original.replaceAll("\\\\", "").replaceAll("x1E9E", "ß");
      StringfromHEX = StringfromHEX.replaceAll("&#x20;", " ");
      StringfromHEX = StringfromHEX.replaceAll("x20", " ");
      StringfromHEX = StringfromHEX.replaceAll("&#x21;", "!");
      StringfromHEX = StringfromHEX.replaceAll("x21", "!");
      StringfromHEX = StringfromHEX.replaceAll("&#x2c;", ",");
      StringfromHEX = StringfromHEX.replaceAll("x2c", ",");
      StringfromHEX = StringfromHEX.replaceAll("&#x2d;", "-");
      StringfromHEX = StringfromHEX.replaceAll("x2d", "-");
      StringfromHEX = StringfromHEX.replaceAll("&#x2e;", ".");
      StringfromHEX = StringfromHEX.replaceAll("x2e", ".");
      StringfromHEX = StringfromHEX.replaceAll("&#xC4;", "Ä");
      StringfromHEX = StringfromHEX.replaceAll("xC4", "Ä");
      StringfromHEX = StringfromHEX.replaceAll("&#xE4;", "ä");
      StringfromHEX = StringfromHEX.replaceAll("xE4", "ä");
      StringfromHEX = StringfromHEX.replaceAll("&#xD6;", "Ö");
      StringfromHEX = StringfromHEX.replaceAll("xD6", "Ö");
      StringfromHEX = StringfromHEX.replaceAll("&#xF6;", "ö");
      StringfromHEX = StringfromHEX.replaceAll("xF6", "ö");
      StringfromHEX = StringfromHEX.replaceAll("&#xDC;", "Ü");
      StringfromHEX = StringfromHEX.replaceAll("xDC", "Ü");
      StringfromHEX = StringfromHEX.replaceAll("&#xFC;", "ü");
      StringfromHEX = StringfromHEX.replaceAll("xFC", "ü");
      StringfromHEX = StringfromHEX.replaceAll("&#xDF;", "ß");
      StringfromHEX = StringfromHEX.replaceAll("xDF", "ß");
      StringfromHEX = StringfromHEX.replaceAll("&#x1e9e;", "ß");
      return StringfromHEX.replaceAll("x1e9e", "ß");
   }

   public static String OctaltoChar(String original) {
      String stringfromHEX = original;
      stringfromHEX = stringfromHEX.replaceAll("\\\\212", String.valueOf('\u008a'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\213", String.valueOf('\u008b'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\214", String.valueOf('\u008c'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\216", String.valueOf('\u008e'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\231", String.valueOf('\u0099'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\232", String.valueOf('\u009a'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\233", String.valueOf('\u009b'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\236", String.valueOf('\u009e'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\237", String.valueOf('\u009f'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\241", String.valueOf('¡'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\242", String.valueOf('¢'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\243", String.valueOf('£'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\244", String.valueOf('¤'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\245", String.valueOf('¥'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\247", String.valueOf('§'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\251", String.valueOf('©'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\253", String.valueOf('«'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\256", String.valueOf('®'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\260", String.valueOf('°'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\265", String.valueOf('µ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\273", String.valueOf('»'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\274", String.valueOf('¼'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\275", String.valueOf('½'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\276", String.valueOf('¾'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\277", String.valueOf('¿'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\300", String.valueOf('À'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\301", String.valueOf('Á'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\302", String.valueOf('Â'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\303", String.valueOf('Ã'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\304", String.valueOf('Ä'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\305", String.valueOf('Å'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\306", String.valueOf('Æ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\307", String.valueOf('Ç'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\310", String.valueOf('È'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\311", String.valueOf('É'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\312", String.valueOf('Ê'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\313", String.valueOf('Ë'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\314", String.valueOf('Ì'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\315", String.valueOf('Í'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\316", String.valueOf('Î'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\317", String.valueOf('Ï'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\320", String.valueOf('Ð'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\321", String.valueOf('Ñ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\322", String.valueOf('Ò'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\323", String.valueOf('Ó'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\324", String.valueOf('Ô'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\325", String.valueOf('Õ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\326", String.valueOf('Ö'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\330", String.valueOf('Ø'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\331", String.valueOf('Ù'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\332", String.valueOf('Ú'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\333", String.valueOf('Û'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\334", String.valueOf('Ü'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\335", String.valueOf('Ý'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\336", String.valueOf('Þ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\337", String.valueOf('ß'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\340", String.valueOf('à'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\341", String.valueOf('á'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\342", String.valueOf('â'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\343", String.valueOf('ã'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\344", String.valueOf('ä'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\345", String.valueOf('å'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\346", String.valueOf('æ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\347", String.valueOf('ç'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\350", String.valueOf('è'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\351", String.valueOf('é'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\352", String.valueOf('ê'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\353", String.valueOf('ë'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\354", String.valueOf('ì'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\355", String.valueOf('í'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\356", String.valueOf('î'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\357", String.valueOf('ï'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\360", String.valueOf('ð'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\361", String.valueOf('ñ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\362", String.valueOf('ò'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\363", String.valueOf('ó'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\364", String.valueOf('ô'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\365", String.valueOf('õ'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\366", String.valueOf('ö'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\367", String.valueOf('÷'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\370", String.valueOf('ø'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\371", String.valueOf('ù'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\372", String.valueOf('ú'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\373", String.valueOf('û'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\374", String.valueOf('ü'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\375", String.valueOf('ý'));
      stringfromHEX = stringfromHEX.replaceAll("\\\\376", String.valueOf('þ'));
      return stringfromHEX.replaceAll("\\\\377", String.valueOf('ÿ'));
   }

   public static List<String> getCurrencys() {
      List<String> iso4217 = new ArrayList<>();
      iso4217.add("AED");
      iso4217.add("AFN");
      iso4217.add("ALL");
      iso4217.add("AMD");
      iso4217.add("ANG");
      iso4217.add("AOA");
      iso4217.add("ARS");
      iso4217.add("AUD");
      iso4217.add("AWG");
      iso4217.add("AZN");
      iso4217.add("BAM");
      iso4217.add("BBD");
      iso4217.add("BDT");
      iso4217.add("BGN");
      iso4217.add("BHD");
      iso4217.add("BIF");
      iso4217.add("BMD");
      iso4217.add("BND");
      iso4217.add("BOB");
      iso4217.add("BOV");
      iso4217.add("BRL");
      iso4217.add("BSD");
      iso4217.add("BTN");
      iso4217.add("BWP");
      iso4217.add("BYN");
      iso4217.add("BYR");
      iso4217.add("BZD");
      iso4217.add("CAD");
      iso4217.add("CDF");
      iso4217.add("CHE");
      iso4217.add("CHF");
      iso4217.add("CHW");
      iso4217.add("CLF");
      iso4217.add("CLP");
      iso4217.add("CNY");
      iso4217.add("COP");
      iso4217.add("COU");
      iso4217.add("CRC");
      iso4217.add("CUC");
      iso4217.add("CUP");
      iso4217.add("CVE");
      iso4217.add("CZK");
      iso4217.add("DJF");
      iso4217.add("DKK");
      iso4217.add("DOP");
      iso4217.add("DZD");
      iso4217.add("EGP");
      iso4217.add("ERN");
      iso4217.add("ETB");
      iso4217.add("EUR");
      iso4217.add("FJD");
      iso4217.add("FKP");
      iso4217.add("GBP");
      iso4217.add("GEL");
      iso4217.add("GHS");
      iso4217.add("GIP");
      iso4217.add("GMD");
      iso4217.add("GNF");
      iso4217.add("GTQ");
      iso4217.add("GYD");
      iso4217.add("HKD");
      iso4217.add("HNL");
      iso4217.add("HRK");
      iso4217.add("HTG");
      iso4217.add("HUF");
      iso4217.add("IDR");
      iso4217.add("ILS");
      iso4217.add("INR");
      iso4217.add("IQD");
      iso4217.add("IRR");
      iso4217.add("ISK");
      iso4217.add("JMD");
      iso4217.add("JOD");
      iso4217.add("JPY");
      iso4217.add("KES");
      iso4217.add("KGS");
      iso4217.add("KHR");
      iso4217.add("KMF");
      iso4217.add("KPW");
      iso4217.add("KRW");
      iso4217.add("KWD");
      iso4217.add("KYD");
      iso4217.add("KZT");
      iso4217.add("LAK");
      iso4217.add("LBP");
      iso4217.add("LKR");
      iso4217.add("LRD");
      iso4217.add("LSL");
      iso4217.add("LYD");
      iso4217.add("MAD");
      iso4217.add("MDL");
      iso4217.add("MGA");
      iso4217.add("MKD");
      iso4217.add("MMK");
      iso4217.add("MNT");
      iso4217.add("MOP");
      iso4217.add("MRU");
      iso4217.add("MUR");
      iso4217.add("MVR");
      iso4217.add("MWK");
      iso4217.add("MXN");
      iso4217.add("MXV");
      iso4217.add("MYR");
      iso4217.add("MZN");
      iso4217.add("NAD");
      iso4217.add("NGN");
      iso4217.add("NIO");
      iso4217.add("NOK");
      iso4217.add("NPR");
      iso4217.add("NZD");
      iso4217.add("OMR");
      iso4217.add("PAB");
      iso4217.add("PEN");
      iso4217.add("PGK");
      iso4217.add("PHP");
      iso4217.add("PKR");
      iso4217.add("PLN");
      iso4217.add("PYG");
      iso4217.add("QAR");
      iso4217.add("RON");
      iso4217.add("RSD");
      iso4217.add("RUB");
      iso4217.add("RWF");
      iso4217.add("SAR");
      iso4217.add("SBD");
      iso4217.add("SCR");
      iso4217.add("SDG");
      iso4217.add("SEK");
      iso4217.add("SGD");
      iso4217.add("SHP");
      iso4217.add("SLL");
      iso4217.add("SOS");
      iso4217.add("SRD");
      iso4217.add("SSP");
      iso4217.add("STN");
      iso4217.add("SVC");
      iso4217.add("SYP");
      iso4217.add("SZL");
      iso4217.add("THB");
      iso4217.add("TJS");
      iso4217.add("TMT");
      iso4217.add("TND");
      iso4217.add("TOP");
      iso4217.add("TRY");
      iso4217.add("TTD");
      iso4217.add("TWD");
      iso4217.add("TZS");
      iso4217.add("UAH");
      iso4217.add("UGX");
      iso4217.add("USD");
      iso4217.add("UYI");
      iso4217.add("UYU");
      iso4217.add("UZS");
      iso4217.add("VEF");
      iso4217.add("VND");
      iso4217.add("VUV");
      iso4217.add("WST");
      iso4217.add("XAF");
      iso4217.add("XCD");
      iso4217.add("XOF");
      iso4217.add("XPF");
      iso4217.add("XSU");
      iso4217.add("YER");
      iso4217.add("ZAR");
      iso4217.add("ZMW");
      iso4217.add("ZWL");
      return iso4217;
   }

   public static String parseAndFormatAmount(String unformatedAmount) throws Exception {
      String getLogMethod = "[StringCharUtils:formatAmount] ";
      String formatedAmount = unformatedAmount.replaceAll("\\<.*?\\>", "");
      formatedAmount = formatedAmount.replaceAll("[^0-9-.,]+", "");
      formatedAmount = shrinkString(formatedAmount);
      if (formatedAmount.trim().endsWith("-")) {
         formatedAmount = "-" + formatedAmount.replace("-", "");
      }

      if ((formatedAmount.length() > 4 || formatedAmount.contains("-")) && (formatedAmount.length() > 5 || !formatedAmount.contains("-"))) {
         if (formatedAmount.length() > 4) {
            String lastChar = formatedAmount.substring(formatedAmount.length() - 4);
            String restChar = formatedAmount.substring(0, formatedAmount.length() - 4);
            if (!lastChar.contains(",") && !lastChar.contains(".")) {
               restChar = restChar.replaceAll(",", "");
            } else {
               if (!lastChar.contains(",") && lastChar.startsWith(".")) {
                  lastChar = lastChar.replaceAll("\\.", "");
               }

               lastChar = lastChar.replaceAll(",", ".");
               restChar = restChar.replaceAll(",", "").replaceAll("\\.", "");
            }

            formatedAmount = restChar + lastChar;
         }
      } else {
         formatedAmount = formatedAmount.replaceAll(",", ".");
      }

      Logger.debug(getLogMethod + "formatAmount-Method in: " + unformatedAmount + " | out: " + formatedAmount);
      return formatedAmount.trim();
   }

   public static String getSubString(String text, int idxStart, int idxEnd) {
      if (isNullOrEmpty(text)) {
         return "";
      } else if (idxStart == -1) {
         return "";
      } else if (idxStart >= 0 && idxEnd > idxStart) {
         return text.substring(idxStart, idxEnd);
      } else {
         return idxStart >= 0 && idxEnd == -1 ? text.substring(idxStart) : "fail";
      }
   }

   public static double mathRound(double value, int places) {
      if (places < 0) {
         throw new IllegalArgumentException();
      }

      long factor = (long)Math.pow(10.0, places);
      value *= factor;
      long tmp = Math.round(value);
      return (double)tmp / factor;
   }

   public static InputStream base64ImagetoInputStream(String base64String) throws Exception {
      String base64Text = base64String.replaceFirst("^.*,", "").trim();
      Logger.trace("[WebSync:StringCharUtils] base64Text: " + base64Text);
      String imageType = base64String.substring(base64String.indexOf("/") + 1, base64String.indexOf(";"));
      Logger.trace("[WebSync:StringCharUtils] imageType: " + imageType);
      BufferedImage bufferedImage = null;
      Decoder decoder = Base64.getDecoder();
      byte[] imageByte = decoder.decode(base64Text);
      ByteArrayInputStream bis = new ByteArrayInputStream(imageByte);
      bufferedImage = ImageIO.read(bis);
      bis.close();
      ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
      ImageIO.write(bufferedImage, imageType, outputStream);
      InputStream imageInputStream = new ByteArrayInputStream(outputStream.toByteArray());
      outputStream.close();
      return imageInputStream;
   }

   public static ArrayList<HtmlRadioButtonInput> deepCopyArrayListWithHtmlRadioButtonInputs(ArrayList<HtmlRadioButtonInput> orig) throws Exception {
      ArrayList copy = new ArrayList();

      for (int i = 0; i < orig.size(); i++) {
         copy.add(orig.get(i).cloneNode(true));
      }

      return copy;
   }

   public static ArrayList<?> deepCopyArrayList(ArrayList<?> orig) throws Exception {
      ArrayList copy = new ArrayList();

      for (int i = 0; i < orig.size(); i++) {
         copy.add(deepCopyObject(orig.get(i)));
      }

      return copy;
   }

   public static ArrayList<ArrayList> deepCopyMatrixArrayList(ArrayList<ArrayList> orig) throws Exception {
      ArrayList copy = new ArrayList();

      for (int i = 0; i < orig.size(); i++) {
         copy.add(new ArrayList());

         for (int j = 0; j < orig.get(i).size(); j++) {
            ((ArrayList)copy.get(i)).add(deepCopyObject(orig.get(i).get(j)));
         }
      }

      return copy;
   }

   public static Object deepCopyObject(Object oldObj) throws Exception {
      ObjectOutputStream oos = null;
      ObjectInputStream ois = null;

      try {
         ByteArrayOutputStream bos = new ByteArrayOutputStream();
         oos = new ObjectOutputStream(bos);
         oos.writeObject(oldObj);
         oos.flush();
         ByteArrayInputStream bin = new ByteArrayInputStream(bos.toByteArray());
         ois = new ObjectInputStream(bin);
         return ois.readObject();
      } catch (Exception error) {
         throw new Exception("Exception in ObjectCloner: " + ExceptionUtils.getStackTrace(error));
      } finally {
         oos.close();
         ois.close();
      }
   }

   public static boolean equalLists(ArrayList<?> one, ArrayList<?> two) {
      if (one == null && two == null) {
         return true;
      } else {
         return (one != null || two == null) && (one == null || two != null) && one.size() == two.size() ? one.equals(two) : false;
      }
   }

   public static String formatedArrayListForLog(ArrayList logArray) {
      DecimalFormat df = new DecimalFormat("0000");
      String logListe = new String();

      for (int i = 0; i < logArray.size(); i++) {
         try {
            logListe = logListe + "\n" + "| " + df.format(i) + " |  " + shrinkString(logArray.get(i).toString());
         } catch (NullPointerException error) {
            logListe = "\n" + logListe + "| " + df.format(i) + " |  ArrayListObject #" + i + " is NULL!";
         }
      }

      return logListe;
   }

   public static String[] csvfile2array(Reader dataString, char strDelimiter) {
      CSVReader reader = new CSVReaderBuilder(dataString).withCSVParser(new CSVParserBuilder().withQuoteChar('"').withSeparator(strDelimiter).build()).build();
      String[] nextLine = null;

      try {
         while ((nextLine = reader.readNext()) != null) {
            System.out.println(nextLine[0] + nextLine[1] + "etc...");
         }
      } catch (IOException e) {
         e.printStackTrace();
      } catch (CsvValidationException error) {
         error.printStackTrace();
      }

      return nextLine;
   }

   public static String readFile(String fileLoc) throws IOException {
      FileReader fr = new FileReader(fileLoc);
      BufferedReader br = new BufferedReader(fr);
      String data = br.readLine();
      StringBuffer buff = new StringBuffer();

      while (data != null) {
         buff.append(data + System.getProperty("line.separator"));
         data = br.readLine();
      }

      br.close();
      fr.close();
      return buff.toString();
   }

   public static String[][] data2matrixArray(String dataString, char strQuote, char strSeparator) throws Exception {
      Logger.debug("[WebSync:StringCharUtils] Funktion data2matrixArray wurde aufgerufen ...");
      String[][] matrixStringArray = null;

      try {
         Reader readerdata = new StringReader(dataString);
         CSVReader datareader = new CSVReaderBuilder(readerdata)
            .withCSVParser(new CSVParserBuilder().withQuoteChar(strQuote).withSeparator(strSeparator).build())
            .build();
         List<String[]> matrixDataArray = datareader.readAll();
         Logger.debug("[WebSync:StringCharUtils] matrixDataArray: " + matrixDataArray);

         try {
            matrixStringArray = new String[matrixDataArray.size()][];

            for (int arrayrowcount = 0; arrayrowcount < matrixDataArray.size(); arrayrowcount++) {
               String[] nextLine = matrixDataArray.get(arrayrowcount);
               Logger.trace(
                  "[WebSync:StringCharUtils] DataReader-NextLine Nr. " + arrayrowcount + " enthält das String-Array: " + Arrays.toString(nextLine)
               );
               matrixStringArray[arrayrowcount] = new String[nextLine.length];

               for (int arraycolumncount = 0; arraycolumncount < nextLine.length; arraycolumncount++) {
                  matrixStringArray[arrayrowcount][arraycolumncount] = nextLine[arraycolumncount];
               }
            }

            datareader.close();
            return matrixStringArray;
         } catch (Exception e) {
            throw new Exception(
               "[WebSync:StringCharUtils] Fehler beim Zusammenfügen der Zeilen des Kontoabrufs in ein Matrix-Array: " + ExceptionUtils.getStackTrace(e)
            );
         }
      } catch (Exception error) {
         throw new Exception("[WebSync:StringCharUtils] Allgemeiner Fehler beim Umwandeln des Kontoabrufs in ein Array: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String extractUrl(String text) {
      String containedUrl = null;
      String urlRegex = "((https?|ftp|gopher|telnet|file):((//)|(\\\\))+[\\w\\d:#@%/;$()~_?\\+-=\\\\\\.&]*)";
      Pattern pattern = Pattern.compile(urlRegex, 2);
      Matcher urlMatcher = pattern.matcher(text);

      while (urlMatcher.find()) {
         containedUrl = text.substring(urlMatcher.start(0), urlMatcher.end(0));
      }

      return containedUrl;
   }

   public static List<String> extractUrls(String text) {
      List<String> containedUrls = new ArrayList<>();
      String urlRegex = "((https?|ftp|gopher|telnet|file):((//)|(\\\\))+[\\w\\d:#@%/;$()~_?\\+-=\\\\\\.&]*)";
      Pattern pattern = Pattern.compile(urlRegex, 2);
      Matcher urlMatcher = pattern.matcher(text);

      while (urlMatcher.find()) {
         containedUrls.add(text.substring(urlMatcher.start(0), urlMatcher.end(0)));
      }

      return containedUrls;
   }

   public static String formMessageText(String logIdent, String contentStringToParse) throws Exception {
      String getLogMethod = "[StringCharUtils:formErrorMessage] ";

      try {
         Logger.trace(logIdent + getLogMethod + "ErrorText (unformatiert): " + contentStringToParse);
         String formErrorText = unescapeHtml4(contentStringToParse);
         formErrorText = formErrorText.replace("\n×", "").replace("x\n", "").replace(" x \n", "").replace("×\n", "").replace("\nOK", "");
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = shrinkString(formErrorText);
         Logger.debug(logIdent + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String unescapeHtml4(String contentStringToParse) {
      contentStringToParse = contentStringToParse.replace("&AMP;", "&amp;");
      contentStringToParse = contentStringToParse.replace("&ACUTE;", "&acute;");
      contentStringToParse = contentStringToParse.replace("&AUML;", "&auml;");
      contentStringToParse = contentStringToParse.replace("&OUML;", "&ouml;");
      contentStringToParse = contentStringToParse.replace("&UUML;", "&uuml;");
      contentStringToParse = contentStringToParse.replace("&LOWCAST;", "&lowast;");
      contentStringToParse = contentStringToParse.replace("&MINUS;", "&minus;");
      contentStringToParse = contentStringToParse.replace("&SIM;", "&sim;");
      contentStringToParse = contentStringToParse.replace("&PLUS;", "&plus;");
      contentStringToParse = contentStringToParse.replace("&QUEST;", "&quest;");
      return StringEscapeUtils.unescapeHtml4(contentStringToParse);
   }

   public static String replaceDoubleQuotesInDoubleQuotes(String dataString, String delimiter) throws Exception {
      dataString = dataString.replace("\";\"*", "\";\"\\*");
      dataString = dataString.replace("*\";\"", "\\*\";\"");
      dataString = dataString.replace("\";\"+", "\";\"\\+");
      dataString = dataString.replace("+\";\"", "\\+\";\"");
      dataString = dataString.replace("\"*", "'*");
      dataString = dataString.replace("*\"", "*'");
      dataString = dataString.replace("\"+", "'+");
      dataString = dataString.replace("+\"", "+'");
      Pattern pattern = Pattern.compile("(\\\"\\\")(?:[^\\n\\r\\t\\f" + delimiter + "\\\"])");
      Matcher matcher = pattern.matcher(dataString);

      for (boolean moreOccurences = matcher.find(); moreOccurences; moreOccurences = matcher.find()) {
         String origString = matcher.group();
         String replString = origString.replaceAll("\"\"", "\"'");
         dataString = dataString.replaceAll(origString, replString);
      }

      pattern = Pattern.compile("(?:[^\\n\\r\\t\\f\\\"" + delimiter + "])(\\\")(?:[^\\n\\r\\t\\f" + delimiter + "\\\"])");
      matcher = pattern.matcher(dataString);

      for (boolean flag = matcher.find(); flag; flag = matcher.find()) {
         String origString = matcher.group();
         String replString = origString.replaceAll("\"", "'");
         dataString = dataString.replaceAll(origString, replString);
      }

      pattern = Pattern.compile("(?:[^\\n\\r\\t\\f\\\"" + delimiter + "])(\\\"\\\")");
      matcher = pattern.matcher(dataString);

      for (boolean flag2 = matcher.find(); flag2; flag2 = matcher.find()) {
         String origString = matcher.group();
         String replString = origString.replaceAll("\"\"", "'\"");
         dataString = dataString.replaceAll(origString, replString);
      }

      return dataString;
   }

   public static String createMD5Hash(String identString) throws NoSuchAlgorithmException, Exception {
      MessageDigest HashAlgorithm = MessageDigest.getInstance("MD5");
      HashAlgorithm.reset();
      HashAlgorithm.update(identString.getBytes());
      byte[] digest = HashAlgorithm.digest();
      StringBuffer stringBuffer = new StringBuffer();

      for (int i = 0; i < digest.length; i++) {
         stringBuffer.append(Integer.toString((digest[i] & 255) + 256, 16).substring(1));
      }

      Logger.debug("[WebSync:StringCharUtils] createMD5Hash digested: " + java.util.Arrays.toString(digest)); // Fork 1.0.10: Array statt seiner Adresse ins Log
      Logger.debug("[WebSync:StringCharUtils] createMD5Hash digested(hex): " + stringBuffer.toString());
      return stringBuffer.toString();
   }

   public static boolean isIbanCountryStructure(String getString) {
      String checkString = shrinkString(getString);
      if (checkString.length() == 27 && checkString.startsWith("EG")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("AL")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("DZ")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("AD")) {
         return true;
      } else if (checkString.length() == 25 && checkString.startsWith("AO")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("AZ")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("BH")) {
         return true;
      } else if (checkString.length() == 16 && checkString.startsWith("BE")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("BJ")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("BA")) {
         return true;
      } else if (checkString.length() == 29 && checkString.startsWith("BR")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("VG")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("BG")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("BF")) {
         return true;
      } else if (checkString.length() == 16 && checkString.startsWith("BI")) {
         return true;
      } else if (checkString.length() == 19 && checkString.startsWith("CR")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("CI")) {
         return true;
      } else if (checkString.length() == 18 && checkString.startsWith("DK")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("DE")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("DO")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("EE")) {
         return true;
      } else if (checkString.length() == 18 && checkString.startsWith("FO")) {
         return true;
      } else if (checkString.length() == 18 && checkString.startsWith("FI")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("FR")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("GA")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("GE")) {
         return true;
      } else if (checkString.length() == 23 && checkString.startsWith("GI")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("GR")) {
         return true;
      } else if (checkString.length() == 18 && checkString.startsWith("GL")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("GT")) {
         return true;
      } else if (checkString.length() == 26 && checkString.startsWith("IR")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("IE")) {
         return true;
      } else if (checkString.length() == 26 && checkString.startsWith("IS")) {
         return true;
      } else if (checkString.length() == 23 && checkString.startsWith("IL")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("IT")) {
         return true;
      } else if (checkString.length() == 30 && checkString.startsWith("JO")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("CM")) {
         return true;
      } else if (checkString.length() == 25 && checkString.startsWith("CV")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("KZ")) {
         return true;
      } else if (checkString.length() == 29 && checkString.startsWith("QA")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("CG")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("XK")) {
         return true;
      } else if (checkString.length() == 21 && checkString.startsWith("HR")) {
         return true;
      } else if (checkString.length() == 30 && checkString.startsWith("KW")) {
         return true;
      } else if (checkString.length() == 21 && checkString.startsWith("LV")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("LB")) {
         return true;
      } else if (checkString.length() == 21 && checkString.startsWith("LI")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("LT")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("LU")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("MG")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("ML")) {
         return true;
      } else if (checkString.length() == 31 && checkString.startsWith("MT")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("MR")) {
         return true;
      } else if (checkString.length() == 30 && checkString.startsWith("MU")) {
         return true;
      } else if (checkString.length() == 19 && checkString.startsWith("MK")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("MD")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("MC")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("ME")) {
         return true;
      } else if (checkString.length() == 25 && checkString.startsWith("MZ")) {
         return true;
      } else if (checkString.length() == 18 && checkString.startsWith("NL")) {
         return true;
      } else if (checkString.length() == 15 && checkString.startsWith("NO")) {
         return true;
      } else if (checkString.length() == 20 && checkString.startsWith("AT")) {
         return true;
      } else if (checkString.length() == 23 && checkString.startsWith("TL")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("PK")) {
         return true;
      } else if (checkString.length() == 29 && checkString.startsWith("PS")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("PL")) {
         return true;
      } else if (checkString.length() == 25 && checkString.startsWith("PT")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("RO")) {
         return true;
      } else if (checkString.length() == 27 && checkString.startsWith("SM")) {
         return true;
      } else if (checkString.length() == 25 && checkString.startsWith("ST")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("SA")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("SE")) {
         return true;
      } else if (checkString.length() == 21 && checkString.startsWith("CH")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("SN")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("RS")) {
         return true;
      } else if (checkString.length() == 31 && checkString.startsWith("SC")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("SK")) {
         return true;
      } else if (checkString.length() == 19 && checkString.startsWith("SI")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("ES")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("CZ")) {
         return true;
      } else if (checkString.length() == 24 && checkString.startsWith("TN")) {
         return true;
      } else if (checkString.length() == 26 && checkString.startsWith("TR")) {
         return true;
      } else if (checkString.length() == 29 && checkString.startsWith("UA")) {
         return true;
      } else if (checkString.length() == 28 && checkString.startsWith("HU")) {
         return true;
      } else if (checkString.length() == 23 && checkString.startsWith("AE")) {
         return true;
      } else if (checkString.length() == 22 && checkString.startsWith("GB")) {
         return true;
      } else {
         return checkString.length() == 28 && checkString.startsWith("CY") ? true : checkString.length() == 27 && checkString.startsWith("CF");
      }
   }

   public static String ibanAddSpaces(String value) {
      int length = value.length();
      int lastPossibleBlock = length - 4;
      StringBuilder sb = new StringBuilder(length + (length - 1) / 4);

      int i;
      for (i = 0; i < lastPossibleBlock; i += 4) {
         sb.append(value, i, i + 4);
         sb.append(' ');
      }

      sb.append(value, i, length);
      return sb.toString();
   }

   public static String banknumAddSpacesLikeIBAN(String value) {
      int pos = value.length();
      String newNumb = value.substring(pos - 2, pos);
      pos -= 2;

      for (int i = pos - 4; i > -4; i -= 4) {
         if (i < 0) {
            i = 0;
         }

         newNumb = value.substring(i, pos) + " " + newNumb;
         pos = i;
         if (i <= 0) {
            break;
         }
      }

      return newNumb;
   }

   public static String banknumAddCharLikeIBAN(String value, String chr) {
      int pos = value.length();
      String newNumb = value.substring(pos - 2, pos);
      pos -= 2;

      for (int i = pos - 4; i > -4; i -= 4) {
         if (i < 0) {
            i = 0;
         }

         newNumb = value.substring(i, pos) + chr + newNumb;
         pos = i;
         if (i <= 0) {
            break;
         }
      }

      return newNumb;
   }

   public static String creditCardAddSpaces(String value) {
      String newNumb = "";

      for (int i = 0; i < 16; i += 4) {
         int pos = i + 4;
         newNumb = newNumb + value.substring(i, pos);
         if (i >= 16) {
            break;
         }

         if (pos < 16) {
            newNumb = newNumb + " ";
         }
      }

      return newNumb;
   }

   protected static void searchAndReplaceInBinaryData(byte[] data, String firstChar, String pattern, Charset charset, String newString) {
      byte[] replacements = newString.getBytes(charset);
      byte[] first = firstChar.getBytes(charset);
      Pattern test = Pattern.compile(pattern);

      for (int i = 0; i < data.length - replacements.length; i++) {
         if (data[i] == first[0] && data[i + 1] == first[1] && data[i + 2] == first[2] && data[i + 3] == first[3]) {
            String text = new String(data, i, replacements.length, charset);
            if (test.matcher(text).matches()) {
               System.arraycopy(replacements, 0, data, i, replacements.length);
               i += replacements.length;
            }
         }
      }
   }

   public static class ArrayListStringComparator implements Comparator {
      @Override
      public int compare(Object obj1, Object obj2) {
         if (obj1 instanceof String && obj2 instanceof String) {
            String string1 = (String)obj1;
            String string2 = (String)obj2;
            return string1.compareTo(string2);
         } else {
            throw new ClassCastException("compared objects must be instances of String");
         }
      }
   }

   public static class MatrixArrayListDateComparator implements Comparator {
      @Override
      public int compare(Object obj1, Object obj2) {
         if (obj1 instanceof ArrayList && obj2 instanceof ArrayList) {
            Date date1 = (Date)((ArrayList)obj1).get(0);
            Date date2 = (Date)((ArrayList)obj2).get(0);
            return date2.compareTo(date1);
         } else {
            throw new ClassCastException("compared objects must be instances of ArrayList");
         }
      }
   }
}
