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
package de.derrichter.hibiscus.mashup.gui.controller;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.action.BrowseURL;
import de.derrichter.hibiscus.mashup.gui.wizards.AccountCreator;
import de.derrichter.hibiscus.mashup.gui.wizards.DatenHinweis;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URISyntaxException;
// Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackAdapter;
import org.eclipse.swt.events.TraverseEvent;
import org.eclipse.swt.events.TraverseListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.wb.swt.SWTResourceManager;

public class AccountAssistantControls {
   private static String AD_URL = null;
   private static String DESCRIPTION = null;
   private static String LOGO_PATH = null;
   private static String BUTTONTEXT = null;

   public static Label getAccountLogoLabel(Composite banksComposite, final Class<?> InstituteOptions) {
      DESCRIPTION = null;
      LOGO_PATH = null;
      Object optionsClass = null;

      try {
         optionsClass = InstituteOptions.getDeclaredConstructor().newInstance();
      } catch (Exception error) {
         Logger.error("Parameter dieses Instituts konnten nicht initalisiert werden; Institut wird ausgelassen; Fehlermeldung:", error);
      }

      try {
         Field fieldDeclaration = optionsClass.getClass().getDeclaredField("LONG_NAME");
         fieldDeclaration.setAccessible(true);
         DESCRIPTION = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("'LONG_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(DESCRIPTION)) {
         DESCRIPTION = "Abfragefehler 'LONG_NAME' #null";
      }

      try {
         Field fieldDeclaration = optionsClass.getClass().getDeclaredField("LOGO_PATH");
         fieldDeclaration.setAccessible(true);
         LOGO_PATH = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("'LOGO_PATH' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(LOGO_PATH)) {
         LOGO_PATH = "Abfragefehler 'LOGO_PATH' #null";
      }

      Label imageBankLogo = new Label(banksComposite, 16777216);
      imageBankLogo.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseDown(MouseEvent e) {
            AccountAssistantControls.AD_URL = null;

            try {
               Object optionsClassx = InstituteOptions.getDeclaredConstructor().newInstance();
               Field fieldDeclaration = optionsClassx.getClass().getDeclaredField("AD_URL");
               fieldDeclaration.setAccessible(true);
               AccountAssistantControls.AD_URL = (String)fieldDeclaration.get(new String());
            } catch (Exception error) {
               Logger.error("'AD_URL' konnte nicht gelesen werden; Fehlermeldung:", error);
            }

            if (StringCharUtils.isNullOrEmptyOrNothing(AccountAssistantControls.AD_URL)) {
               AccountAssistantControls.AD_URL = "Abfragefehler 'AD_URL' #null";
            }

            try {
               BrowseURL.browse(new URI(AccountAssistantControls.AD_URL));
            } catch (URISyntaxException error) {
               Logger.error("URL-Syntax fehlerhaft:\n", error);
            }
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
      imageBankLogo.setCursor(SWTResourceManager.getCursor(21));
      imageBankLogo.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
      imageBankLogo.setToolTipText(DESCRIPTION);
      imageBankLogo.setImage(SWTUtil.getImage(LOGO_PATH));
      imageBankLogo.setBackground(SWTResourceManager.getThemeBackground());
      return imageBankLogo;
   }

   public static Label getAccountDescriptionLabel(Composite banksComposite, Class<?> InstituteOptions, int boundsWith) {
      String labelFont = null;
      int labelTextSize = 0;
      if (System.getProperty("os.name").contains("Mac")) {
         labelFont = Display.getCurrent().getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
      } else if (System.getProperty("os.name").contains("Win") && boundsWith <= 1920) {
         labelFont = Display.getCurrent().getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 11;
      } else if (System.getProperty("os.name").contains("Win") && boundsWith > 1920) {
         labelFont = Display.getCurrent().getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 9;
      } else if (System.getProperty("os.name").contains("Linux") && boundsWith <= 1920) {
         labelFont = Display.getCurrent().getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 12;
      } else if (System.getProperty("os.name").contains("Linux") && boundsWith > 1920) {
         labelFont = Display.getCurrent().getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 12;
      }

      DESCRIPTION = null;

      try {
         Object optionsClass = InstituteOptions.getDeclaredConstructor().newInstance();
         Field fieldDeclaration = optionsClass.getClass().getDeclaredField("LONG_NAME");
         fieldDeclaration.setAccessible(true);
         DESCRIPTION = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("'LONG_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Weiß/Schwarz
      Label lblBankDescription = new Label(banksComposite, 16777216);
      lblBankDescription.setBackground(SWTResourceManager.getThemeBackground());
      lblBankDescription.setForeground(SWTResourceManager.getThemeForeground());
      lblBankDescription.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
      lblBankDescription.setToolTipText(DESCRIPTION);
      lblBankDescription.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
      lblBankDescription.setText(DESCRIPTION + DatenHinweis.zusatz(InstituteOptions)); // Fork 1.0.20: Hinweis auf fehlende Daten
      return lblBankDescription;
   }

   public static Composite getCreateAccountButton(
      final Shell shell, Composite banksComposite, final Class<?> instituteOptions, final int buttonArt, Display display
   ) {
      int boundsWith = display.getBounds().x;
      String buttonFont = null;
      int buttonTextSize = 0;
      if (System.getProperty("os.name").contains("Mac")) {
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         buttonTextSize = 11;
      } else if (System.getProperty("os.name").contains("Win") && boundsWith <= 1920) {
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         buttonTextSize = 10;
      } else if (System.getProperty("os.name").contains("Win") && boundsWith > 1920) {
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         buttonTextSize = 10;
      } else if (System.getProperty("os.name").contains("Linux") && boundsWith <= 1920) {
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         buttonTextSize = 10;
      } else if (System.getProperty("os.name").contains("Linux") && boundsWith > 1920) {
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         buttonTextSize = 10;
      }

      DESCRIPTION = null;
      BUTTONTEXT = null;
      String accountType1 = null;
      String accountType2 = null;
      if (buttonArt == 1) {
         try {
            Field fieldDeclaration = instituteOptions.getDeclaredField("ACCOUNTTYPE1");
            fieldDeclaration.setAccessible(true);
            accountType1 = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Erste Account-Art 'ACCOUNTTYPE1' konnte nicht gelesen werden; Fehlermeldung:", error);
         }

         String vorWort = "Neues ";
         if (accountType1.contains("karte") && !accountType1.contains("kartenkonto")) {
            vorWort = "Neue ";
         }

         BUTTONTEXT = vorWort + accountType1;
      } else if (buttonArt == 2) {
         BUTTONTEXT = "Neues Kreditkartenkonto";
      } else if (buttonArt == 3) {
         try {
            Field fieldDeclaration = instituteOptions.getDeclaredField("ACCOUNTTYPE2");
            fieldDeclaration.setAccessible(true);
            accountType2 = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Zweite Account-Art 'ACCOUNTTYPE2' konnte nicht gelesen werden; Fehlermeldung:", error);
         }

         String vorWort = "Neues ";
         if (accountType2.contains("karte") && !accountType2.contains("kartenkonto")) {
            vorWort = "Neue ";
         }

         BUTTONTEXT = vorWort + accountType2;
      }

      try {
         Field fieldDeclaration = instituteOptions.getDeclaredField("LONG_NAME");
         fieldDeclaration.setAccessible(true);
         DESCRIPTION = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("'LONG_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Grau
      final Composite comButtonBox = new Composite(banksComposite, 2048);
      comButtonBox.setCursor(SWTResourceManager.getCursor(21));
      comButtonBox.setForeground(SWTResourceManager.getThemeForeground());
      comButtonBox.setBackground(SWTResourceManager.getThemeBackground());
      comButtonBox.setLayoutData(new GridData(4, 16777216, false, false, 1, 1));
      GridLayout gl_comButtonBox = new GridLayout();
      gl_comButtonBox.numColumns = 1;
      comButtonBox.setLayout(gl_comButtonBox);
      comButtonBox.setToolTipText("Ein neues Hibiscus-Konto für ein '" + BUTTONTEXT + "' der '" + DESCRIPTION + "' anlegen");
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Weiß/Grau
      final Label lblBottonText = new Label(comButtonBox, 8388608);
      lblBottonText.setToolTipText("Ein neues Hibiscus-Konto für ein '" + BUTTONTEXT + "' der '" + DESCRIPTION + "' anlegen");
      lblBottonText.setText(BUTTONTEXT);
      lblBottonText.setFont(SWTResourceManager.getFont(buttonFont, buttonTextSize, 0));
      lblBottonText.setForeground(SWTResourceManager.getThemeForeground());
      lblBottonText.setBackground(SWTResourceManager.getThemeBackground());
      GridData gd_lblButtonText = new GridData(1808);
      gd_lblButtonText.verticalAlignment = 16777216;
      gd_lblButtonText.horizontalAlignment = 16777216;
      lblBottonText.setLayoutData(gd_lblButtonText);
      lblBottonText.pack();
      lblBottonText.addMouseListener(new MouseAdapter() {
         private String btnText = AccountAssistantControls.BUTTONTEXT;
         private Class<?> optionsClass = instituteOptions;
         private int accountArt = buttonArt;

         @Override
         public void mouseDown(MouseEvent e) {
            try {
               SWTUtil.disposeChildren(shell);
               shell.close();
               shell.dispose();
            } catch (Exception error) {
               Logger.error("Closing the newAccountWizard-Shell failed:\n", error);
            }

            Display.getDefault().asyncExec(new Runnable() {
               @Override
               public void run() {
                  String alias = null;

                  try {
                     Field fieldDeclaration = optionsClass.getDeclaredField("SHORT_NAME");
                     fieldDeclaration.setAccessible(true);
                     alias = (String)fieldDeclaration.get(new String());
                  } catch (Exception error) {
                     Logger.error("'SHORT_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
                  }

                  if (StringCharUtils.isNullOrEmptyOrNothing(alias)) {
                     alias = "Abfragefehler 'SHORT_NAME' #null";
                  }

                  AccountCreator createAccountDialog = new AccountCreator(GUI.getShell(), 32768);

                  try {
                     AccountCreator.setInstitutOptionsClass(optionsClass);
                     AccountCreator.setAccountArtIdent(accountArt);
                     AccountCreator.setAccountArtHeader(btnText);
                     createAccountDialog.open();
                  } catch (OperationCanceledException oce) {
                     Logger.info(oce.getMessage());
                     return;
                  } catch (Exception er) {
                     Logger.error("error while opening create-" + alias + " dialog", er);
                  }
               }
            });
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben für Hover/Effekt
      lblBottonText.addMouseTrackListener(new MouseTrackAdapter() {
         @Override
         public void mouseEnter(MouseEvent e) {
            lblBottonText.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
            comButtonBox.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
         }

         @Override
         public void mouseExit(MouseEvent e) {
            lblBottonText.setBackground(SWTResourceManager.getThemeBackground());
            comButtonBox.setBackground(SWTResourceManager.getThemeBackground());
         }
      });
      comButtonBox.addListener(26, e -> {
         lblBottonText.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_HIGHLIGHT_SHADOW));
         comButtonBox.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_HIGHLIGHT_SHADOW));
      });
      comButtonBox.addListener(27, e -> {
         lblBottonText.setBackground(SWTResourceManager.getThemeBackground());
         comButtonBox.setBackground(SWTResourceManager.getThemeBackground());
      });
      comButtonBox.addTraverseListener(new TraverseListener() {
         private String btnText = AccountAssistantControls.BUTTONTEXT;
         private Class<?> optionsClass = instituteOptions;
         private int accountArt = buttonArt;

         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 4) {
               try {
                  SWTUtil.disposeChildren(shell);
                  shell.close();
                  shell.dispose();
               } catch (Exception error) {
                  Logger.error("Closing the newAccountWizard-Shell failed:\n", error);
               }

               Display.getDefault().asyncExec(new Runnable() {
                  @Override
                  public void run() {
                     String alias = null;

                     try {
                        Field fieldDeclaration = optionsClass.getDeclaredField("SHORT_NAME");
                        fieldDeclaration.setAccessible(true);
                        alias = (String)fieldDeclaration.get(new String());
                     } catch (Exception error) {
                        Logger.error("'SHORT_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
                     }

                     if (StringCharUtils.isNullOrEmptyOrNothing(alias)) {
                        alias = "Abfragefehler 'SHORT_NAME' #null";
                     }

                     AccountCreator createAccountDialog = new AccountCreator(GUI.getShell(), 32768);

                     try {
                        AccountCreator.setInstitutOptionsClass(optionsClass);
                        AccountCreator.setAccountArtIdent(accountArt);
                        AccountCreator.setAccountArtHeader(btnText);
                        createAccountDialog.open();
                     } catch (OperationCanceledException oce) {
                        Logger.info(oce.getMessage());
                        return;
                     } catch (Exception er) {
                        Logger.error("error while opening create-" + alias + " dialog", er);
                     }
                  }
               });
            }
         }
      });
      comButtonBox.addMouseListener(new MouseAdapter() {
         private String btnText = AccountAssistantControls.BUTTONTEXT;
         private Class<?> optionsClass = instituteOptions;
         private int accountArt = buttonArt;

         @Override
         public void mouseDown(MouseEvent e) {
            try {
               SWTUtil.disposeChildren(shell);
               shell.close();
               shell.dispose();
            } catch (Exception error) {
               Logger.error("Closing the newAccountWizard-Shell failed:\n", error);
            }

            Display.getDefault().asyncExec(new Runnable() {
               @Override
               public void run() {
                  String alias = null;

                  try {
                     Field fieldDeclaration = optionsClass.getDeclaredField("SHORT_NAME");
                     fieldDeclaration.setAccessible(true);
                     alias = (String)fieldDeclaration.get(new String());
                  } catch (Exception error) {
                     Logger.error("'SHORT_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
                  }

                  if (StringCharUtils.isNullOrEmptyOrNothing(alias)) {
                     alias = "Abfragefehler 'SHORT_NAME' #null";
                  }

                  AccountCreator createAccountDialog = new AccountCreator(GUI.getShell(), 32768);

                  try {
                     AccountCreator.setInstitutOptionsClass(optionsClass);
                     AccountCreator.setAccountArtIdent(accountArt);
                     AccountCreator.setAccountArtHeader(btnText);
                     createAccountDialog.open();
                  } catch (OperationCanceledException oce) {
                     Logger.info(oce.getMessage());
                     return;
                  } catch (Exception er) {
                     Logger.error("error while opening create-" + alias + " dialog", er);
                  }
               }
            });
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben für Hover/Effekt
      comButtonBox.addMouseTrackListener(new MouseTrackAdapter() {
         @Override
         public void mouseEnter(MouseEvent e) {
            comButtonBox.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
            lblBottonText.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
         }

         @Override
         public void mouseExit(MouseEvent e) {
            comButtonBox.setBackground(SWTResourceManager.getThemeBackground());
            lblBottonText.setBackground(SWTResourceManager.getThemeBackground());
         }
      });
      return comButtonBox;
   }
}
