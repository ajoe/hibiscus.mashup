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
package de.derrichter.hibiscus.mashup.server;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.rmi.RemoteException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.util.Date;

public class DBSupportH2Impl extends AbstractDBSupportImpl {
   private static final long serialVersionUID = -5956443204738547538L;

   public DBSupportH2Impl() {
      Logger.info("switching dbservice to uppercase");
      System.setProperty(MashupDBServiceImpl.class.getName() + ".uppercase", "true");

      try {
         Class<?> c = Application.getClassLoader().load("org.h2.engine.Constants");
         Method m = c.getMethod("getVersion", (Class<?>[])null);
         Logger.info("h2 version: " + m.invoke(null, (Object[])null));
      } catch (Throwable t) {
         Logger.warn("unable to determine h2 version");
      }
   }

   @Override
   public String getJdbcDriver() {
      return "org.h2.Driver";
   }

   @Override
   public String getJdbcPassword() {
      String password = MashupDBService.SETTINGS.getString("database.driver.h2.encryption.encryptedpassword", null);

      try {
         if (password == null) {
            Logger.info("generating new random password for mashup database");
            byte[] data = new byte[8];
            SecureRandom random = SecureRandom.getInstance("SHA1PRNG");
            random.setSeed(new Date().getTime());
            random.nextBytes(data);
            Logger.info("encrypting password with system certificate");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            Application.getSSLFactory().encrypt(new ByteArrayInputStream(data), bos);
            MashupDBService.SETTINGS.setAttribute("database.driver.h2.encryption.encryptedpassword", Base64.encode(bos.toByteArray()));
            String encoded = Base64.encode(data);
            return encoded + " " + encoded;
         } else {
            Logger.debug("decrypting mashup database password");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            Application.getSSLFactory().decrypt(new ByteArrayInputStream(Base64.decode(password)), bos);
            String encoded = Base64.encode(bos.toByteArray());
            return encoded + " " + encoded;
         }
      } catch (Exception e) {
         throw new RuntimeException("error while determining database password", e);
      }
   }

   @Override
   public String getJdbcUrl() {
      String url = "jdbc:h2:" + Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getWorkPath() + "/h2db/mashup";
      if (MashupDBService.SETTINGS.getBoolean("database.driver.h2.encryption", true)) {
         url = url + ";CIPHER=" + MashupDBService.SETTINGS.getString("database.driver.h2.encryption.algorithm", "XTEA");
      }

      if (MashupDBService.SETTINGS.getBoolean("database.driver.h2.recover", false)) {
         Logger.warn("#############################################################");
         Logger.warn("## MASHUP-DATABASE RECOVERY ACTIVATED                      ##");
         Logger.warn("#############################################################");
         url = url + ";RECOVER=1";
      }

      return url;
   }

   @Override
   public String getJdbcUsername() {
      return "mashup";
   }

   @Override
   public String getScriptPrefix() throws RemoteException {
      return "h2-";
   }

   @Override
   public String getSQLTimestamp(String content) throws RemoteException {
      return content;
   }

   @Override
   public boolean getInsertWithID() throws RemoteException {
      return false;
   }

   @Override
   public void checkConnection(Connection conn) throws RemoteException {
   }
}
