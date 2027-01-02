/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Signaturschlüssel (Ed25519) für die API von Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Schlüssel mit Zugriff auf Konten nimmt Revolut nur an, wenn jede Anfrage signiert ist. Das Schlüsselpaar erzeugt das Plugin selbst; Revolut
 * bekommt nur den öffentlichen Teil.
 *
 * @param privat privater Schlüssel, PKCS#8 in Base64
 * @param oeffentlich öffentlicher Schlüssel, X.509 in Base64
 */
public record Signaturschluessel(String privat, String oeffentlich) {
   private static final String VERFAHREN = "Ed25519";
   private static final String TRENNER = ":";
   private static final int PEM_ZEILE = 64;

   public static Signaturschluessel neu() throws GeneralSecurityException {
      KeyPair paar = KeyPairGenerator.getInstance(VERFAHREN).generateKeyPair();
      Base64.Encoder base64 = Base64.getEncoder();
      return new Signaturschluessel(base64.encodeToString(paar.getPrivate().getEncoded()), base64.encodeToString(paar.getPublic().getEncoded()));
   }

   /** Beide Teile in einem Text, so liegen sie verschlüsselt im Wallet von Hibiscus. */
   public String alsText() {
      return this.privat + TRENNER + this.oeffentlich;
   }

   public static Signaturschluessel ausText(String text) {
      String[] teile = text.split(TRENNER, 2);
      return new Signaturschluessel(teile[0], teile[1]);
   }

   /** Der öffentliche Schlüssel so, wie ihn die API-Konsole von Revolut erwartet. */
   public String oeffentlichAlsPem() {
      String zeilen = Base64.getMimeEncoder(PEM_ZEILE, new byte[]{'\n'}).encodeToString(Base64.getDecoder().decode(this.oeffentlich));
      return "-----BEGIN PUBLIC KEY-----\n" + zeilen + "\n-----END PUBLIC KEY-----\n";
   }

   /**
    * Signiert Zeitstempel, Methode, Pfad ab {@code /api}, Abfrage ohne Fragezeichen und Inhalt, ohne Trennzeichen aneinandergehängt.
    *
    * @param zeitstempel Millisekunden seit 1970, derselbe Wert wie im Kopf {@code Revolut-Api-Timestamp}
    * @param abfrage kodiert wie in der Adresse, leer ohne Abfrage
    */
   String signiere(String zeitstempel, String methode, String pfad, String abfrage) throws GeneralSecurityException {
      PrivateKey schluessel = KeyFactory.getInstance(VERFAHREN).generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(this.privat)));
      Signature signatur = Signature.getInstance(VERFAHREN);
      signatur.initSign(schluessel);
      signatur.update((zeitstempel + methode + pfad + abfrage).getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(signatur.sign());
   }

   /** Der private Schlüssel darf nicht über ein Protokoll nach außen gelangen. */
   @Override
   public String toString() {
      return "Signaturschluessel[" + this.oeffentlich + "]";
   }
}
