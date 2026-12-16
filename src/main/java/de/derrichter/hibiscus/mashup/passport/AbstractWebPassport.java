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
package de.derrichter.hibiscus.mashup.passport;

import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.willuhn.logging.Logger;
import java.io.PrintWriter;
import java.io.Serializable;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Hashtable;
import java.util.Properties;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.apache.commons.lang3.exception.ExceptionUtils;

public abstract class AbstractWebPassport implements WebPassportInternal, Serializable {
   private static final long serialVersionUID = -5025570376094481980L;
   private String paramHeader;
   private String blz;
   private String bic;
   private String host;
   private String userid;
   private String customerid;
   private Hashtable<String, Object> persistentData = new Hashtable<>();
   protected static final boolean FOR_SAVE = true;
   protected static final boolean FOR_LOAD = false;

   public AbstractWebPassport(Object init) {
      this.setClientData("init", init);
   }

   protected boolean askForMissingData(boolean needBLZ, boolean needBIC, boolean needHost, boolean needPort, boolean needUserId, boolean needCustomerId) {
      boolean dataChanged = false;
      if (needBLZ && (this.getBLZ() == null || this.getBLZ().length() == 0)) {
         StringBuffer sb = new StringBuffer("00000000");
         this.setBLZ(sb.toString());
         dataChanged = true;
      }

      if (needBIC && (this.getBIC() == null || this.getBLZ().length() == 0)) {
         StringBuffer sb = new StringBuffer("CSC123XXX");
         this.setBLZ(sb.toString());
         dataChanged = true;
      }

      if (needHost && (this.getHost() == null || this.getHost().length() == 0)) {
         StringBuffer sb = new StringBuffer("https://webservice.beispiel.de");
         this.setHost(sb.toString());
         dataChanged = true;
      }

      if (needUserId && (this.getUserId() == null || this.getUserId().length() == 0)) {
         StringBuffer sb = new StringBuffer("Anmeldekennung");
         this.setUserId(sb.toString());
         dataChanged = true;
      }

      if (needCustomerId && (this.getStoredCustomerId() == null || this.getStoredCustomerId().length() == 0)) {
         StringBuffer sb = new StringBuffer("Kundennummer");
         this.setCustomerId(sb.toString());
         dataChanged = true;
      }

      return dataChanged;
   }

   @Override
   public final String getBLZ() {
      return this.blz;
   }

   @Override
   public final String getBIC() {
      return this.bic;
   }

   @Override
   public String getHost() {
      return this.host;
   }

   @Override
   public String getUserId() {
      return this.userid;
   }

   @Override
   public final String getCustomerId(int idx) {
      return this.getUserId();
   }

   @Override
   public String getCustomerId() {
      return this.customerid != null && this.customerid.length() != 0 ? this.customerid : this.getUserId();
   }

   public String getStoredCustomerId() {
      return this.customerid;
   }

   @Override
   public final String getInstName() {
      return "Bankname ueber getInstName";
   }

   @Override
   public final void setBLZ(String blz) {
      this.blz = blz;
   }

   @Override
   public final void setBIC(String bic) {
      this.bic = bic;
   }

   @Override
   public final void setHost(String host) {
      this.host = host;
   }

   @Override
   public final void setUserId(String userid) {
      this.userid = userid;
   }

   @Override
   public final void setCustomerId(String customerid) {
      this.customerid = customerid;
   }

   public static WebPassport getInstance(String name, Object init) throws Exception {
      if (name == null) {
         throw new NullPointerException("name of passport implementation must NOT be null");
      }

      String className = "de.derrichter.hibiscus.mashup.passport.WebPassport" + name;
      Logger.debug("MashupLog: AbstractWebPassport: className = " + className);

      try {
         if (init == null) {
            init = name;
         }

         Logger.debug("MashupLog: AbstractWebPassport: creating new instance of a " + name + " passport");
         Logger.debug("creating new instance of a " + name + " passport");
         Class<?> cl = Class.forName(className);
         Logger.debug("MashupLog: AbstractWebPassport: Class.forName erstellt: " + cl);
         Constructor<?> con = cl.getConstructor(Object.class);
         Logger.debug("MashupLog: AbstractWebPassport: Contructor von Class.forName erstellt: " + con);
         WebPassport p = (WebPassport)con.newInstance(init);
         Logger.debug("MashupLog: AbstractWebPassport: WebPassport-Instance von Contructor erstellt: " + p);
         return p;
      } catch (ClassNotFoundException e) {
         throw new Exception("*** No passport implementation '" + name + "' found - there must be a class " + className);
      } catch (InvocationTargetException ite) {
         Logger.debug("MashupLog: InvocationTargetException: " + ExceptionUtils.getStackTrace(ite));
         Throwable cause = ite.getCause();
         if (cause instanceof Exception) {
            throw (Exception)cause;
         } else {
            throw new Exception("EXCMSG_PASSPORT_INST" + name + "\t" + ite);
         }
      } catch (Exception e) {
         Logger.debug("MashupLog: hier mal die Meldung: " + ExceptionUtils.getStackTrace(e));
         throw new Exception("EXCMSG_PASSPORT_INST" + name + "\t" + e);
      }
   }

   public static WebPassport getInstance(Object init) throws Exception {
      String passportName = WebPassportUtils.getParam("client.passport.default");
      if (passportName == null) {
         Logger.debug("MashupLog: Fehler in AbstractWebPassport: getInstance -> passportName=nix");
         throw new Exception("'EXCMSG_NODEFPASS')");
      } else {
         return getInstance(passportName, init);
      }
   }

   public static WebPassport getInstance(String name) throws Exception {
      return getInstance(name, null);
   }

   public static WebPassport getInstance() throws Exception {
      return getInstance((Object)null);
   }

   @Override
   public void close() {
      // Fork 1.0.10: rief sich selbst auf (StackOverflowError, z. B. über WebPassportPinTanWeb.close -> super.close);
      // hier gibt es nichts zu schließen
   }

   protected SecretKey calculatePassportKey(boolean forSaving) throws Exception {
      try {
         StringBuffer passphrase = new StringBuffer("123456789");
         if (passphrase.length() == 0) {
            throw new Exception("EXCMSG_PASSZERO");
         }

         SecretKeyFactory fac = SecretKeyFactory.getInstance("PBEWithMD5AndDES");
         PBEKeySpec keyspec = new PBEKeySpec(passphrase.toString().toCharArray());
         SecretKey passportKey = fac.generateSecret(keyspec);
         keyspec.clearPassword();
         return passportKey;
      } catch (Exception ex) {
         StringWriter sw = new StringWriter();
         ex.printStackTrace(new PrintWriter(sw));
         Logger.error("MashupPassport saveChanges:\n" + sw.toString());
         throw new Exception("EXCMSG_PASSPORT_KEYCALCERR" + ex);
      }
   }

   @Override
   public Properties getParamSegmentNames() {
      return new Properties();
   }

   public Properties getJobRestrictions(String specname) {
      int versionPos = specname.length() - 1;

      char ch;
      while ((ch = specname.charAt(versionPos)) >= '0' && ch <= '9') {
         versionPos--;
      }

      return this.getJobRestrictions(specname.substring(0, versionPos + 1), specname.substring(versionPos + 1));
   }

   public Properties getJobRestrictions(String gvname, String version) {
      return new Properties();
   }

   @Override
   public void setPersistentData(String id, Object o) {
      if (o != null) {
         this.persistentData.put(id, o);
      } else {
         this.persistentData.remove(id);
      }
   }

   @Override
   public Object getPersistentData(String id) {
      return this.persistentData.get(id);
   }

   @Override
   public void changePassphrase() throws Exception {
      this.resetPassphrase();
      this.saveChanges();
   }

   @Override
   public final void setClientData(String id, Object o) {
      this.setPersistentData("client_" + id, o);
   }

   @Override
   public final Object getClientData(String id) {
      return this.getPersistentData("client_" + id);
   }

   @Override
   public boolean isAnonymous() {
      return false;
   }

   protected void setParamHeader(String paramHeader) {
      this.paramHeader = paramHeader;
   }

   protected String getParamHeader() {
      return this.paramHeader;
   }

   public void setProfileMethod(String method) throws Exception {
      throw new Exception("*** overriding security profiles in passports not possible");
   }

   public void setProfileVersion(String version) throws Exception {
      throw new Exception("*** overriding security profiles in passports not possible");
   }

   public static byte[] checkForCryptDataSize(byte[] buffer, int size) {
      byte[] result = buffer;
      if (buffer.length != size) {
         if (buffer.length > size) {
            int diff = buffer.length - size;
            boolean ok = true;

            for (int i = 0; i < diff; i++) {
               if (buffer[i] != 0) {
                  ok = false;
               }
            }

            if (ok) {
               result = new byte[size];
               System.arraycopy(buffer, diff, result, 0, size);
            }
         } else if (buffer.length < size) {
            int diff = size - buffer.length;
            result = new byte[size];
            Arrays.fill(result, (byte)0);
            System.arraycopy(buffer, 0, result, diff, buffer.length);
         }
      }

      return result;
   }
}
