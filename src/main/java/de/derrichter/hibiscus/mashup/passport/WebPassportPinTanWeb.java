/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.passport;

import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.CipherOutputStream;
import javax.crypto.SecretKey;
import javax.crypto.spec.PBEParameterSpec;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class WebPassportPinTanWeb extends AbstractPinTanWebPassport {
   private static final long serialVersionUID = 1606811919800511456L;
   private String filename;
   private SecretKey passportKey;
   private static final byte[] CIPHER_SALT = new byte[]{38, 25, 56, -89, -103, -68, -15, 85};

   public WebPassportPinTanWeb(Object init, int dummy) {
      super(init);
   }

   public WebPassportPinTanWeb(Object initObject) throws Exception {
      this(initObject, 0);

      try {
         String header = "client.passport.PinTanWeb.";
         String fname = WebPassportUtils.getParam(header + "filename");
         if (fname == null) {
            Logger.debug("hier mal die Meldung: client.passport.PinTanWeb.filename must not be null");
         }

         boolean init = WebPassportUtils.getParam(header + "init", "1").equals("1");
         if (fname == null) {
            throw new NullPointerException("client.passport.PinTanWeb.filename must not be null");
         }

         Logger.debug("loading passport data from file (filename):  " + fname);
         this.setFileName(fname);
         if (init) {
            Logger.debug("loading data from file " + fname);
            if (!new File(fname).canRead()) {
               Logger.warn("have to create new passport file");
               this.askForMissingData(true, true, true, true, true, true);
               this.saveChanges();
            }

            ObjectInputStream o = null;

            try {
               int retries = Integer.parseInt(WebPassportUtils.getParam("client.retries.passphrase", "3"));

               do {
                  if (this.passportKey == null) {
                     this.passportKey = this.calculatePassportKey(false);
                  }

                  PBEParameterSpec paramspec = new PBEParameterSpec(CIPHER_SALT, 987);
                  Cipher cipher = Cipher.getInstance("PBEWithMD5AndDES");
                  cipher.init(2, this.passportKey, paramspec);
                  o = null;

                  try {
                     o = new ObjectInputStream(new CipherInputStream(new FileInputStream(fname), cipher));
                  } catch (StreamCorruptedException e) {
                     this.passportKey = null;
                     if (--retries <= 0) {
                        throw new Exception("InvalidPassphraseException");
                     }
                  }
               } while (o == null);

               this.setBLZ((String)o.readObject());
               this.setBIC((String)o.readObject());
               this.setHost((String)o.readObject());
               this.setUserId((String)o.readObject());
               this.setCustomerId((String)o.readObject());
            } catch (Exception e) {
               throw new Exception("*** loading of passport file failed ***", e);
            }

            try {
               o.close();
            } catch (Exception e) {
               Logger.error(e.getMessage());
            }
         }
      } catch (Exception error) {
         throw new Exception("Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public String getFileName() {
      return this.filename;
   }

   public void setFileName(String filename) {
      this.filename = filename;
   }

   @Override
   public void resetPassphrase() {
      this.passportKey = null;
   }

   @Override
   public void saveChanges() throws Exception {
      try {
         Logger.debug("WebPassportPinTanWeb (saveChanges) - Step - done");
         if (this.passportKey == null) {
            this.passportKey = this.calculatePassportKey(true);
         }

         Logger.debug("WebPassportPinTanWeb (saveChanges) - Step 0 done");
         PBEParameterSpec paramspec = new PBEParameterSpec(CIPHER_SALT, 987);
         Cipher cipher = Cipher.getInstance("PBEWithMD5AndDES");
         cipher.init(1, this.passportKey, paramspec);
         Logger.debug("WebPassportPinTanWeb (saveChanges) - Step 1 done");
         File passportfile = new File(this.getFileName());
         Logger.debug("MashupPassport-File Dateiname des MashupPassport der nun auf der Festplatte gespeichert werden soll: " + passportfile.toString());
         File directory = passportfile.getAbsoluteFile().getParentFile();
         String prefix = passportfile.getName() + "_";
         File tempfile = File.createTempFile(prefix, "", directory);
         Logger.debug("WebPassportPinTanWeb (saveChanges) - Step 2 done");
         ObjectOutputStream o = new ObjectOutputStream(new CipherOutputStream(new FileOutputStream(tempfile), cipher));
         o.writeObject(this.getBLZ());
         o.writeObject(this.getBIC());
         o.writeObject(this.getHost());
         o.writeObject(this.getUserId());
         o.writeObject(this.getCustomerId());
         Logger.debug("WebPassportPinTanWeb (saveChanges) - Step 3 done");
         o.close();
         passportfile.delete();
         tempfile.renameTo(passportfile);
      } catch (Exception error) {
         throw new Exception("*** saving of passport file failed ***" + ExceptionUtils.getStackTrace(error));
      }
   }

   @Override
   public byte[] hash(byte[] data) {
      return data;
   }

   @Override
   public byte[][] encrypt(byte[] plainMsg) throws Exception {
      try {
         int padLength = plainMsg[plainMsg.length - 1];
         byte[] encrypted = new String(plainMsg, 0, plainMsg.length - padLength, "ISO-8859-1").getBytes("ISO-8859-1");
         return new byte[][]{new byte[8], encrypted};
      } catch (Exception ex) {
         throw new Exception("*** encrypting message failed", ex);
      }
   }

   @Override
   public byte[] decrypt(byte[] cryptedKey, byte[] cryptedMsg) throws Exception {
      try {
         return new String(new String(cryptedMsg, "ISO-8859-1") + '\u0001').getBytes("ISO-8859-1");
      } catch (Exception ex) {
         throw new Exception("*** decrypting of message failed", ex);
      }
   }

   @Override
   public void close() {
      super.close();
      this.passportKey = null;
   }
}
