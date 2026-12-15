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
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.security.Wallet;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class ApiAuth {
   static Map<String, String> PassCache = new HashMap<>();
   static Map<String, String[]> QuestCache = new HashMap<>();
   static Map<String, String[]> AnswerCache = new HashMap<>();

   public static String getApiPassword(Konto konto, ProgressMonitor monitor, String institutAlias, String logoPath, String login_Benutzer, String loginURL) throws Exception {
      boolean isSelfException = false;
      if (!StringCharUtils.isNullOrEmptyOrNothing(login_Benutzer) && login_Benutzer.length() >= 4) {
         try {
            Wallet hibiscus_Wallet = Settings.getWallet();
            boolean hibiscus_cachePins = Settings.getCachePin();
            boolean hibiscus_storePins = Settings.getStorePin();
            Logger.debug("Einstellung von Hibiscus zum Passwort Zwischenspeichern ist: " + hibiscus_cachePins);
            Logger.debug("Einstellung von Hibiscus zu Passwort in Wallet speichern ist: " + hibiscus_storePins);
            String wallet_Alias = "mashup."
               + institutAlias.toLowerCase()
               + "."
               + StringCharUtils.createMD5Hash(konto.getBLZ() + "." + login_Benutzer);
            monitor.log("API-Authentifizierung mit API-Anmeldekennung " + login_Benutzer.substring(0, 4) + "******* auf " + loginURL + " ...");
            String login_Passwort = null;

            do {
               monitor.setPercentComplete(8);
               login_Passwort = "";
               if (hibiscus_cachePins) {
                  login_Passwort = PassCache.get(login_Benutzer);
               } else {
                  PassCache.put(login_Benutzer, "");
               }

               if (hibiscus_storePins) {
                  if (hibiscus_Wallet.get(wallet_Alias) != null) {
                     PassCache.put(login_Benutzer, hibiscus_Wallet.get(wallet_Alias).toString());
                  }

                  login_Passwort = PassCache.get(login_Benutzer);
               } else if (hibiscus_Wallet.get(wallet_Alias) != null) {
                  hibiscus_Wallet.set(wallet_Alias, null);
               }

               try {
                  if (StringCharUtils.isNullOrEmptyOrNothing(login_Passwort)) {
                     String LogUserString = login_Benutzer.substring(0, 4) + "*******";
                     Logger.info("Api-Passwort für Api-Anmeldekennung " + LogUserString + " wird abgefragt ...");
                     login_Passwort = WebDialogs.askApiPIN(3, 25, logoPath);
                  }
               } catch (OperationCanceledException err) {
                  isSelfException = true;
                  throw new OperationCanceledException(
                     institutAlias
                        + "-Authentifizierung fehlgeschlagen! API-Passwort Eingabe vom Benutzer abgebrochen ("
                        + err.getClass().getSimpleName()
                        + ")"
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(institutAlias + "-Authentifizierung fehlgeschlagen! " + ExceptionUtils.getStackTrace(error));
               }
            } while (login_Passwort == null);

            if (hibiscus_cachePins) {
               PassCache.put(login_Benutzer, login_Passwort);
            }

            if (hibiscus_storePins) {
               hibiscus_Wallet.set(wallet_Alias, login_Passwort);
            }

            return login_Passwort;
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage());
            } else {
               throw new Exception("Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error));
            }
         }
      } else {
         throw new ApplicationException("Der API-Benutzername wurde in den Synchronisierungsoptionen nicht gesetzt");
      }
   }

   public static void resetPassword(Konto konto, ProgressMonitor monitor, String InstitutAlias, String login_Benutzer) throws Exception {
      boolean isSelfException = false;
      if (!StringCharUtils.isNullOrEmptyOrNothing(login_Benutzer) && login_Benutzer.length() >= 4) {
         try {
            Logger.info("Passwort-Reset der API-Authentifizierung zur Anmeldekennung " + login_Benutzer.substring(0, 4) + "*******");
            Wallet hibiscus_Wallet = Settings.getWallet();
            boolean hibiscus_cachePins = Settings.getCachePin();
            boolean hibiscus_storePins = Settings.getStorePin();
            Logger.debug("Einstellung von Hibiscus zum Passwort Zwischenspeichern ist: " + hibiscus_cachePins);
            Logger.debug("Einstellung von Hibiscus zu Passwort in Wallet speichern ist: " + hibiscus_storePins);
            String wallet_Alias = "mashup."
               + InstitutAlias.toLowerCase()
               + "."
               + StringCharUtils.createMD5Hash(konto.getBLZ() + "." + login_Benutzer);
            String login_Passwort = null;
            if (hibiscus_cachePins) {
               PassCache.put(login_Benutzer, login_Passwort);
            }

            if (hibiscus_storePins) {
               hibiscus_Wallet.set(wallet_Alias, login_Passwort);
            }
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage());
            } else {
               throw new Exception("Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error));
            }
         }
      }
   }
}
