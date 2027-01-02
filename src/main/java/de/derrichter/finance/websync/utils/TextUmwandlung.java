/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Wandelt HTML-Zeichen wie &auml; um und bricht Text um, ersetzt commons-text. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ersatz für die zwei Funktionen, die das Plugin aus commons-text brauchte (seit 1.0.25), mit gleichem Ergebnis. Es sind bewusst nur
 * die Namen aus HTML 4 bekannt: Mit weiteren (etwa &amp;apos; oder &amp;plus;) sähen Umsatztexte anders aus als die schon gespeicherten.
 */
public final class TextUmwandlung {

   /** Namen der Zeichen 160 bis 255, der Reihe nach. */
   private static final String LATIN1 =
      "nbsp iexcl cent pound curren yen brvbar sect uml copy ordf laquo not shy reg macr deg plusmn sup2 sup3 acute "
      + "micro para middot cedil sup1 ordm raquo frac14 frac12 frac34 iquest Agrave Aacute Acirc Atilde Auml Aring "
      + "AElig Ccedil Egrave Eacute Ecirc Euml Igrave Iacute Icirc Iuml ETH Ntilde Ograve Oacute Ocirc Otilde Ouml "
      + "times Oslash Ugrave Uacute Ucirc Uuml Yacute THORN szlig agrave aacute acirc atilde auml aring aelig ccedil "
      + "egrave eacute ecirc euml igrave iacute icirc iuml eth ntilde ograve oacute ocirc otilde ouml divide oslash "
      + "ugrave uacute ucirc uuml yacute thorn yuml";

   /** Übrige Namen, jeweils mit der Nummer des Zeichens. */
   private static final String WEITERE =
      "quot 34 amp 38 lt 60 gt 62 OElig 338 oelig 339 Scaron 352 scaron 353 Yuml 376 fnof 402 circ 710 tilde 732 "
      + "Alpha 913 Beta 914 Gamma 915 Delta 916 Epsilon 917 Zeta 918 Eta 919 Theta 920 Iota 921 Kappa 922 Lambda 923 Mu "
      + "924 Nu 925 Xi 926 Omicron 927 Pi 928 Rho 929 Sigma 931 Tau 932 Upsilon 933 Phi 934 Chi 935 Psi 936 Omega 937 "
      + "alpha 945 beta 946 gamma 947 delta 948 epsilon 949 zeta 950 eta 951 theta 952 iota 953 kappa 954 lambda 955 mu "
      + "956 nu 957 xi 958 omicron 959 pi 960 rho 961 sigmaf 962 sigma 963 tau 964 upsilon 965 phi 966 chi 967 psi 968 "
      + "omega 969 thetasym 977 upsih 978 piv 982 ensp 8194 emsp 8195 thinsp 8201 zwnj 8204 zwj 8205 lrm 8206 rlm 8207 "
      + "ndash 8211 mdash 8212 lsquo 8216 rsquo 8217 sbquo 8218 ldquo 8220 rdquo 8221 bdquo 8222 dagger 8224 Dagger "
      + "8225 bull 8226 hellip 8230 permil 8240 prime 8242 Prime 8243 lsaquo 8249 rsaquo 8250 oline 8254 frasl 8260 "
      + "euro 8364 image 8465 weierp 8472 real 8476 trade 8482 alefsym 8501 larr 8592 uarr 8593 rarr 8594 darr 8595 "
      + "harr 8596 crarr 8629 lArr 8656 uArr 8657 rArr 8658 dArr 8659 hArr 8660 forall 8704 part 8706 exist 8707 empty "
      + "8709 nabla 8711 isin 8712 notin 8713 ni 8715 prod 8719 sum 8721 minus 8722 lowast 8727 radic 8730 prop 8733 "
      + "infin 8734 ang 8736 and 8743 or 8744 cap 8745 cup 8746 int 8747 there4 8756 sim 8764 cong 8773 asymp 8776 ne "
      + "8800 equiv 8801 le 8804 ge 8805 sub 8834 sup 8835 nsub 8836 sube 8838 supe 8839 oplus 8853 otimes 8855 perp "
      + "8869 sdot 8901 lceil 8968 rceil 8969 lfloor 8970 rfloor 8971 lang 9001 rang 9002 loz 9674 spades 9824 clubs "
      + "9827 hearts 9829 diams 9830";

   private static final Map<String, String> ZEICHEN = zeichen();

   /** Dezimal (&amp;#228;), hexadezimal (&amp;#xE4;) oder mit Namen (&amp;auml;). */
   private static final Pattern HTML_ZEICHEN = Pattern.compile("&(?:#([0-9]+)|#[xX]([0-9a-fA-F]+)|([a-zA-Z][a-zA-Z0-9]*));");

   private TextUmwandlung() {
   }

   private static Map<String, String> zeichen() {
      Map<String, String> zeichen = new HashMap<>();
      int nummer = 160;
      for (String name : LATIN1.split(" ")) {
         zeichen.put(name, Character.toString(nummer++));
      }
      String[] weitere = WEITERE.split(" ");
      for (int i = 0; i < weitere.length; i += 2) {
         zeichen.put(weitere[i], Character.toString(Integer.parseInt(weitere[i + 1])));
      }
      return zeichen;
   }

   /**
    * Wandelt HTML-Zeichen in Text um, wie StringEscapeUtils.unescapeHtml4. Unbekanntes bleibt stehen.
    *
    * @param text
    *            der Text, darf null sein
    * @return der umgewandelte Text, null bei null
    */
   public static String unescapeHtml4(String text) {
      if (text == null) {
         return null;
      }
      return HTML_ZEICHEN.matcher(text).replaceAll(fund -> {
         String ersatz;
         if (fund.group(3) != null) {
            ersatz = ZEICHEN.get(fund.group(3));
         } else if (fund.group(1) != null) {
            ersatz = zeichenMitNummer(fund.group(1), 10);
         } else {
            ersatz = zeichenMitNummer(fund.group(2), 16);
         }
         return Matcher.quoteReplacement(ersatz != null ? ersatz : fund.group());
      });
   }

   private static String zeichenMitNummer(String nummer, int basis) {
      try {
         int zeichen = Integer.parseInt(nummer, basis);
         return Character.isValidCodePoint(zeichen) ? Character.toString(zeichen) : null;
      } catch (NumberFormatException zuGross) {
         return null;
      }
   }

   /**
    * Bricht Text an Leerzeichen um, wie WordUtils.wrap. Leerzeichen am Anfang einer Zeile entfallen, vorhandene Zeilenumbrüche
    * zählen als normale Zeichen.
    *
    * @param text
    *            der Text, darf null sein
    * @param breite
    *            höchste Zahl der Zeichen je Zeile, mindestens 1
    * @param zeilenende
    *            der einzufügende Zeilenumbruch
    * @param langeWorteTeilen
    *            true: Worte, die nicht in eine Zeile passen, werden geteilt; false: sie bleiben ganz und ragen darüber hinaus
    * @return der umgebrochene Text, null bei null
    */
   public static String umbrechen(String text, int breite, String zeilenende, boolean langeWorteTeilen) {
      if (text == null) {
         return null;
      }
      int zeilenbreite = Math.max(1, breite);
      StringBuilder ergebnis = new StringBuilder();
      int anfang = 0;
      while (anfang < text.length()) {
         if (text.charAt(anfang) == ' ') {
            anfang++;
            continue;
         }
         if (text.length() - anfang <= zeilenbreite) {
            break;
         }
         int leerzeichen = text.lastIndexOf(' ', anfang + zeilenbreite);
         if (leerzeichen < anfang && !langeWorteTeilen) {
            leerzeichen = text.indexOf(' ', anfang + zeilenbreite);
            if (leerzeichen < 0) {
               break;
            }
         }
         int ende = leerzeichen < anfang ? anfang + zeilenbreite : leerzeichen;
         ergebnis.append(text, anfang, ende).append(zeilenende);
         anfang = leerzeichen < anfang ? ende : ende + 1;
      }
      return ergebnis.append(text, anfang, text.length()).toString();
   }
}
