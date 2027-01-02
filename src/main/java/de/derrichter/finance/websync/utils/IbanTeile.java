/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: kleine Hilfen rund um iban-commons, das ab 1.0.8 OBanToo ersetzt (Issue #14).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import de.speedbanking.iban.Iban;
import java.util.Collection;

/**
 * Liefert BLZ und Kontonummer aus einer {@link Iban} so, wie es der Code bisher von OBanToo kannte.
 *
 * <ul>
 * <li>Die Kontonummer kommt ohne führende Nullen zurück, wie bei {@code de.jost_net.OBanToo.SEPA.IBAN#getKonto()}
 * ({@code DE89370400440532013000} ergibt {@code 532013000}, nicht {@code 0532013000}).</li>
 * <li>Die BLZ ist die Bankkennung ohne Filialnummer, wie bei {@code IBAN#getBLZ()}.</li>
 * </ul>
 */
public final class IbanTeile {

   private IbanTeile() {
   }

   /** true, wenn sich aus der IBAN Bankkennung und Kontonummer entnehmen lassen (ersetzt {@code getBankIdentifierLength() != null}). */
   public static boolean hatBankUndKonto(Iban iban) {
      return iban != null && !istLeer(iban.getBankCode()) && !istLeer(iban.getAccountNumber());
   }

   /** Bankkennung (in Deutschland die BLZ), ohne Filialnummer. */
   public static String blz(Iban iban) {
      return iban.getBankCode();
   }

   /** Kontonummer ohne führende Nullen; besteht sie nur aus Nullen, bleibt eine „0“. */
   public static String konto(Iban iban) {
      String konto = iban.getAccountNumber();
      return konto == null ? null : konto.replaceFirst("^0+(?!$)", "");
   }

   /**
    * Kontonummer als Vorschlag für den Kontoassistenten (Fork 1.0.27): die letzten 10 Ziffern einer vollständigen,
    * gültigen deutschen IBAN mit einer der angegebenen BLZ, sonst {@code null}. Leerschritte in der IBAN stören nicht.
    */
   public static String kontonummerVorschlag(String eingabe, Collection<?> blz) {
      String iban = eingabe == null ? "" : eingabe.replaceAll("\\s+", "");
      if (!iban.matches("DE\\d{20}") || !blz.contains(iban.substring(4, 12)) || !NummernPruefung.istGueltigeIban(iban)) {
         return null;
      }

      return iban.substring(12);
   }

   private static boolean istLeer(String text) {
      return text == null || text.isEmpty();
   }
}
