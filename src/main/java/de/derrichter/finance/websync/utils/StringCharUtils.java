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
import java.util.Base64.Decoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.text.StringEscapeUtils;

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
