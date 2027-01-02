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

import com.opencsv.CSVParserBuilder;
import de.willuhn.logging.Logger;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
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
import java.util.Set;
import java.util.Base64.Decoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class StringCharUtils {
   /** Fork 1.0.25: Land und Länge der IBAN, Werte unverändert aus isIbanCountryStructure */
   private static final Set<String> IBAN_LAENGEN = Set.of(
      "AD24", "AE23", "AL28", "AO25", "AT20", "AZ28", "BA20", "BE16", "BF27", "BG22", "BH22", "BI16", "BJ28", "BR29", "CF27",
      "CG27", "CH21", "CI28", "CM27", "CR19", "CV25", "CY28", "CZ24", "DE22", "DK18", "DO28", "DZ24", "EE20", "EG27", "ES24",
      "FI18", "FO18", "FR27", "GA27", "GB22", "GE22", "GI23", "GL18", "GR27", "GT28", "HR21", "HU28", "IE22", "IL23", "IR26",
      "IS26", "IT27", "JO30", "KW30", "KZ20", "LB28", "LI21", "LT20", "LU20", "LV21", "MC27", "MD24", "ME22", "MG27", "MK19",
      "ML28", "MR27", "MT31", "MU30", "MZ25", "NL18", "NO15", "PK24", "PL28", "PS29", "PT25", "QA29", "RO24", "RS22", "SA24",
      "SC31", "SE24", "SI19", "SK24", "SM27", "SN28", "ST25", "TL23", "TN24", "TR26", "UA29", "VG24", "XK20"
   );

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
      return TextUmwandlung.unescapeHtml4(contentStringToParse); // Fork 1.0.25: statt commons-text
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
      return checkString.length() >= 2 && IBAN_LAENGEN.contains(checkString.substring(0, 2) + checkString.length()); // Fork 1.0.25: Tabelle statt 88 Abfragen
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
