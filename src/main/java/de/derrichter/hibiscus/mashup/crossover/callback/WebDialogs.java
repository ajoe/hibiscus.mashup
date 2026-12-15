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
package de.derrichter.hibiscus.mashup.crossover.callback;

import de.derrichter.hibiscus.mashup.gui.dialogs.NotifyDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.ApiPINDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.AuthDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.BankingAppTransactionDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.CaptchaDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.ImageTANAuthDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.PinDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.PinTanTransactionDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.TANAuthDialog;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.io.InputStream;

public class WebDialogs {
   public static void notify(String text) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setSideImage(SWTUtil.getImage("webdialog-info.png"));
         d.setTitle(Application.getI18n().tr("Wichtige Information"));
         d.setText(text);
         d.open();
      }
   }

   public static void notify(String text, String logo) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setSideImage(SWTUtil.getImage("webdialog-info.png"));
         d.setLogoImage(SWTUtil.getImage(logo));
         d.setTitle(Application.getI18n().tr("Wichtige Information"));
         d.setText(text);
         d.open();
      }
   }

   public static void notifyError(String text, String logo) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setSideImage(SWTUtil.getImage("webdialog-info.png"));
         d.setLogoImage(SWTUtil.getImage(logo));
         d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Fehlerbehandlung)"));
         d.setText(text);
         d.open();
      }
   }

   public static void warn(String text) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setSideImage(SWTUtil.getImage("webdialog-warn.png"));
         d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Warnung)"));
         d.setText(text);
         d.open();
      }
   }

   public static void warn(String text, String logo) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setLogoImage(SWTUtil.getImage(logo));
         d.setSideImage(SWTUtil.getImage("webdialog-warn.png"));
         d.setTitle(Application.getI18n().tr("Wichtiger Hinweis (Warnung)"));
         d.setText(text);
         d.open();
      }
   }

   public static void error(String text) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setSideImage(SWTUtil.getImage("webdialog-error.png"));
         d.setTitle(Application.getI18n().tr("Fehler aufgetreten"));
         d.setText(text);
         d.open();
      }
   }

   public static void error(String text, String logo) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         NotifyDialog d = new NotifyDialog(1);
         d.setLogoImage(SWTUtil.getImage(logo));
         d.setSideImage(SWTUtil.getImage("webdialog-error.png"));
         d.setTitle(Application.getI18n().tr("Fehler aufgetreten"));
         d.setText(text);
         d.open();
      }
   }

   public static String askText(String question, String labeltext) throws Exception {
      return Application.getCallback().askUser(question, labeltext);
   }

   public static String askPassword(String message) throws Exception {
      String art = "Passwort";
      AuthDialog.setAliasText(art);
      AuthDialog dialog = new AuthDialog();
      return (String)dialog.open();
   }

   public static String askPassword(int minL, int maxL, String message) throws Exception {
      String art = "Passwort";
      AuthDialog.setAliasText(art);
      AuthDialog dialog = new AuthDialog();
      dialog.setMinMaxLenght(minL, maxL);
      return (String)dialog.open();
   }

   public static String askAnswer(String message) throws Exception {
      String art = "Antwort";
      AuthDialog.setAliasText(art);
      AuthDialog dialog = new AuthDialog();
      dialog.setLabelText(art + ": ");
      dialog.setText(message);
      return (String)dialog.open();
   }

   public static String askAnswer(String message, String logoPath) throws Exception {
      String art = "Antwort";
      AuthDialog.setAliasText(art);
      AuthDialog dialog = new AuthDialog();
      dialog.setLabelText(art + ": ");
      dialog.setText(message);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askPIN(int minL, int maxL) throws Exception {
      PinDialog dialog = new PinDialog();
      dialog.setMinMaxLenght(minL, maxL);
      return (String)dialog.open();
   }

   public static String askPIN(int minL, int maxL, String logoPath) throws Exception {
      PinDialog dialog = new PinDialog();
      dialog.setMinMaxLenght(minL, maxL);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askApiPIN(int minL, int maxL) throws Exception {
      ApiPINDialog dialog = new ApiPINDialog();
      dialog.setMinMaxLenght(minL, maxL);
      return (String)dialog.open();
   }

   public static String askApiPIN(int minL, int maxL, String logoPath) throws Exception {
      ApiPINDialog dialog = new ApiPINDialog();
      dialog.setMinMaxLenght(minL, maxL);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askTAN(String tanArt, String secText, String logoPath) throws Exception {
      TANAuthDialog dialog = new TANAuthDialog(tanArt, secText);
      dialog.setMinMaxLenght(6, 6);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askSecCode(String authArt, String secText, Integer minL, Integer maxL, String logoPath) throws Exception {
      TANAuthDialog dialog = new TANAuthDialog(authArt, secText);
      dialog.setMinMaxLenght(minL, maxL);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askImageTAN(String tanArt, InputStream imageStream, String secText, String logoPath) throws Exception {
      ImageTANAuthDialog dialog = new ImageTANAuthDialog(tanArt, imageStream, secText);
      dialog.setMinMaxLenght(4, 10);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askSecCodeforTransaction(String text, String checkViewSource, Integer minL, Integer maxL, String logoPath) throws Exception {
      PinTanTransactionDialog dialog = new PinTanTransactionDialog(16777216);
      dialog.setLabelText("Code: ");
      dialog.setShowPassword(true);
      dialog.setMinMaxLenght(minL, maxL);
      dialog.setText(text);
      dialog.setCheckViewSource(checkViewSource);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askPINforTransaction(String text, String checkViewSource, String logoPath) throws Exception {
      PinTanTransactionDialog dialog = new PinTanTransactionDialog(16777216);
      dialog.setLabelText("PIN: ");
      dialog.setShowPassword(true);
      dialog.setMinMaxLenght(4, 4);
      dialog.setText(text);
      dialog.setCheckViewSource(checkViewSource);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static String askMTANforTransaction(String text, String checkViewSource, String logoPath) throws Exception {
      PinTanTransactionDialog dialog = new PinTanTransactionDialog(16777216);
      dialog.setLabelText("mTAN: ");
      dialog.setShowPassword(true);
      dialog.setMinMaxLenght(6, 6);
      dialog.setText(text);
      dialog.setCheckViewSource(checkViewSource);
      Logger.trace("logoPath: " + logoPath);
      dialog.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)dialog.open();
   }

   public static void askBankingAppforTransaction(String text, String checkViewSource, String logoPath) throws Exception {
      if (text == null) {
         Logger.warn("no text to be displayed for user notification");
      } else {
         BankingAppTransactionDialog dialog = new BankingAppTransactionDialog(16777216);
         dialog.setText(text);
         dialog.setCheckViewSource(checkViewSource);
         Logger.trace("logoPath: " + logoPath);
         dialog.setLogoImage(SWTUtil.getImage(logoPath));
         dialog.open();
      }
   }

   public static boolean askYesNo(String question) throws Exception {
      return Application.getCallback().askUser(question);
   }

   public static String askCaptcha(InputStream imageStream) throws Exception {
      CaptchaDialog captchaInput = new CaptchaDialog(imageStream, 1);
      return (String)captchaInput.open();
   }

   public static String askCaptcha(InputStream PictureStream, String logoPath) throws Exception {
      CaptchaDialog captchaInput = new CaptchaDialog(PictureStream, 1);
      captchaInput.setLogoImage(SWTUtil.getImage(logoPath));
      return (String)captchaInput.open();
   }
}
