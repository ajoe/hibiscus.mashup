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
package de.derrichter.hibiscus.mashup.gui.wizards;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import de.derrichter.hibiscus.mashup.gui.controller.AccountAssistantControls;
import de.derrichter.hibiscus.mashup.gui.dialogs.KontoartDialog; // Fork 1.0.27
// Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
import de.derrichter.finance.websync.utils.IbanTeile;
import de.speedbanking.iban.Iban;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
// Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
 import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackAdapter;
import org.eclipse.swt.events.TraverseEvent;
import org.eclipse.swt.events.TraverseListener;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Dialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wb.swt.SWTResourceManager;

public class AccountAssistantWizard extends Dialog {
   protected Object result;
   protected Shell shell;
   private static final List<Class<?>> INSTITUTS_PARAMETERS = MashupChecker.getWebSyncInstituteParameter();
   private static final int INSTITUT_COUNT = INSTITUTS_PARAMETERS.size();
   private Label ibanLabel;
   private Text ibanInput;
   private int BUTTONSCOUNT = 0;

   public AccountAssistantWizard(Shell parent, int style) {
      super(parent, style);
      this.setText("Neues non-HBCI Konto anlegen");
   }

   public Object open() {
      this.createContents();
      this.shell.open();
      this.shell.layout();
      Display display = Display.getCurrent();

      while (!this.shell.isDisposed()) {
         if (!display.readAndDispatch()) {
            display.sleep();
         }
      }

      return this.result;
   }

   private void createContents() {
      Display display = Display.getCurrent();
      Monitor primary = display.getPrimaryMonitor();
      Rectangle bounds = primary.getBounds();
      Logger.info(
         "Create AccountWizard on System with: "
            + bounds.width
            + " x "
            + bounds.height
            + " Default Font: ("
            + display.getSystemFont().getFontData()[0].getName()
            + ")"
      );
      String searchFont = null;
      int searchTextSize = 0;
      String labelFont = null;
      int labelTextSize = 0;
      if (System.getProperty("os.name").contains("Mac")) {
         searchFont = display.getSystemFont().getFontData()[0].getName();
         searchTextSize = 24;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
         String buttonFont = display.getSystemFont().getFontData()[0].getName();
      } else if (System.getProperty("os.name").contains("Win") && bounds.width <= 1920) {
         searchFont = "Lucida Sans";
         searchTextSize = 20;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 12;
         String buttonFont = display.getSystemFont().getFontData()[0].getName();
      } else if (System.getProperty("os.name").contains("Win") && bounds.width > 1920) {
         searchFont = "Lucida Sans";
         searchTextSize = 14;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 10;
         String buttonFont = display.getSystemFont().getFontData()[0].getName();
      } else if (System.getProperty("os.name").contains("Linux") && bounds.width <= 1920) {
         searchFont = display.getSystemFont().getFontData()[0].getName();
         searchTextSize = 24;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
         String buttonFont = display.getSystemFont().getFontData()[0].getName();
      } else if (System.getProperty("os.name").contains("Linux") && bounds.width > 1920) {
         searchFont = display.getSystemFont().getFontData()[0].getName();
         searchTextSize = 24;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
         String buttonFont = display.getSystemFont().getFontData()[0].getName();
      }

      this.shell = new Shell(this.getParent(), 32864);
      this.shell.addListener(21, new Listener() {
         @Override
         public void handleEvent(Event event) {
            SWTUtil.disposeChildren(AccountAssistantWizard.this.shell);
            AccountAssistantWizard.this.shell.dispose();
            Display.getCurrent().getShells()[0].forceActive();
         }
      });
      this.shell.setImage(SWTResourceManager.getImage(AccountAssistantWizard.class, "/img/mashup.ico"));
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Grau
      this.shell.setBackgroundMode(1);
      this.shell.setBackground(SWTResourceManager.getThemeBackground());
      this.shell.setSize(bounds.width / 2, 680);
      this.shell.setText(this.getText());
      GridLayout layout = new GridLayout(1, false); // Fork 1.0.28: GridLayout statt Null-Layout
      layout.marginWidth = 10;
      layout.marginHeight = 10;
      this.shell.setLayout(layout);
      Rectangle shellBounds = this.shell.getBounds();
      this.shell.setLocation(bounds.x + (bounds.width - shellBounds.width) / 2, bounds.y + (bounds.height - shellBounds.height) / 2);
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
      this.ibanLabel = new Label(this.shell, 16777216);
      this.ibanLabel.setBackground(SWTResourceManager.getThemeBackground());
      this.ibanLabel.setForeground(SWTResourceManager.getThemeForeground());
      this.ibanLabel.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
      this.ibanLabel.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false)); // Fork 1.0.28
      this.ibanLabel.setText("Mit IBAN prüfen und automatisch ausfüllen");
      Composite suche = new Composite(this.shell, 0); // Fork 1.0.28: IBAN-Eingabe und Pruefen in einer Layout-Zeile
      suche.setLayout(new GridLayout(2, false));
      suche.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
      this.ibanInput = new Text(suche, 16777216);
      this.ibanInput.setToolTipText("Geben Sie oder kopieren Sie Ihre IBAN hier ein");
      this.ibanInput.setFont(SWTResourceManager.getFont(searchFont, searchTextSize, 0));
      GridData ibanPlatz = new GridData(SWT.FILL, SWT.CENTER, true, false);
      ibanPlatz.widthHint = 530;
      this.ibanInput.setLayoutData(ibanPlatz);
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
      this.ibanInput.addModifyListener(new ModifyListener() {
         @Override
         public void modifyText(ModifyEvent e) {
            AccountAssistantWizard.this.ibanLabel.setText("Geben Sie oder kopieren Sie Ihre IBAN hier ein");
            AccountAssistantWizard.this.ibanLabel.setForeground(SWTResourceManager.getThemeForeground());
         }
      });
      this.ibanInput.addTraverseListener(new TraverseListener() {
         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 4) {
               event.doit = false;
               AccountAssistantWizard.this.checkIBAN();
            }
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
      final Button btnPruefen = new Button(suche, 8388608);
      btnPruefen.setFont(SWTResourceManager.getFont("Segoe UI", 12, 0));
      btnPruefen.setForeground(SWTResourceManager.getThemeForeground());
      btnPruefen.setBackground(SWTResourceManager.getThemeBackground());
      btnPruefen.addListener(SWT.Selection, ereignis -> AccountAssistantWizard.this.checkIBAN()); // Fork 1.0.28: Selection statt mouseDown
      btnPruefen.setCursor(SWTResourceManager.getCursor(21));
      GridData pruefenPlatz = new GridData(SWT.CENTER, SWT.CENTER, false, false);
      pruefenPlatz.widthHint = 105;
      btnPruefen.setLayoutData(pruefenPlatz);
      btnPruefen.setText("Prüfen");
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben für Hover/Effekt
      btnPruefen.addMouseTrackListener(new MouseTrackAdapter() {
         @Override
         public void mouseEnter(MouseEvent e) {
            btnPruefen.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
         }

         @Override
         public void mouseExit(MouseEvent e) {
            btnPruefen.setBackground(SWTResourceManager.getThemeBackground());
         }
      });
      btnPruefen.addListener(26, e ->
         btnPruefen.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_HIGHLIGHT_SHADOW)));
      btnPruefen.addListener(27, e ->
         btnPruefen.setBackground(SWTResourceManager.getThemeBackground()));
      btnPruefen.addTraverseListener(new TraverseListener() {
         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 4) {
               event.doit = false;
               AccountAssistantWizard.this.checkIBAN();
            }
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Weiß
      Label searchSeparator = new Label(this.shell, 258);
      GridData trennPlatz = new GridData(SWT.FILL, SWT.CENTER, true, false);
      trennPlatz.heightHint = 2;
      searchSeparator.setLayoutData(trennPlatz);
      searchSeparator.setForeground(SWTResourceManager.getThemeForeground());
      searchSeparator.setBackground(SWTResourceManager.getThemeForeground());
      final ScrolledComposite scrolledBanksComposite = new ScrolledComposite(this.shell, 512);
      GridData scrollGridData = new GridData(4, 4, true, true);
      scrolledBanksComposite.setLayoutData(scrollGridData);
      scrolledBanksComposite.setMinHeight(72 * INSTITUT_COUNT);
      scrolledBanksComposite.setExpandVertical(true);
      scrolledBanksComposite.setExpandHorizontal(true);
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Weiß
      scrolledBanksComposite.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true)); // Fork 1.0.28
      scrolledBanksComposite.setBackground(SWTResourceManager.getThemeBackground());
      Composite banksComposite = new Composite(scrolledBanksComposite, 0);
      banksComposite.setBackground(SWTResourceManager.getThemeBackground());
      GridLayout gl_banksComposite = new GridLayout(4, false);
      gl_banksComposite.marginLeft = 20;
      gl_banksComposite.horizontalSpacing = 25;
      gl_banksComposite.verticalSpacing = 30;
      gl_banksComposite.marginWidth = 0;
      gl_banksComposite.marginHeight = 20;
      banksComposite.setLayout(gl_banksComposite);
      Button[] acountLogo = new Button[INSTITUT_COUNT]; // Fork 1.0.28: Logo-Buttons
      Label[] accountDescription = new Label[INSTITUT_COUNT];
      final Button[] acountCreateButton = new Button[INSTITUT_COUNT]; // Fork 1.0.28: echte Buttons
      Button[] acountCreateButton2 = new Button[INSTITUT_COUNT];
      final ArrayList<Button> tabListCreateButtonsList = new ArrayList<>();
      int banksCompositeWithAfterButton = 0;

      for (int i = 0; i < INSTITUT_COUNT; i++) {
         Object optionsClass = null;

         try {
            optionsClass = INSTITUTS_PARAMETERS.get(i).getDeclaredConstructor().newInstance();
         } catch (Exception error1) {
            Logger.error("Parameter dieses Instituts konnten nicht initalisiert werden; Institut wird ausgelassen; Fehlermeldung: ", error1);
            continue;
         }

         String bankDescription = null;

         try {
            Field fieldDeclaration = optionsClass.getClass().getDeclaredField("LONG_NAME");
            fieldDeclaration.setAccessible(true);
            bankDescription = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Institut-Bezeichnung 'LONG_NAME' konnte nicht gelesen werden; Institut wird ausgelassen; Fehlermeldung: ", error);
            continue;
         }

         Logger.debug(">>> Institut das nun zuder Liste hinzugefügt wird: " + bankDescription + " <<<");
         acountLogo[i] = AccountAssistantControls.getAccountLogoLabel(banksComposite, INSTITUTS_PARAMETERS.get(i));
         accountDescription[i] = AccountAssistantControls.getAccountDescriptionLabel(banksComposite, INSTITUTS_PARAMETERS.get(i), bounds.width);
         String accountType1 = null;

         try {
            Field fieldDeclaration = optionsClass.getClass().getDeclaredField("ACCOUNTTYPE1");
            fieldDeclaration.setAccessible(true);
            accountType1 = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Erste Account-Art 'ACCOUNTTYPE1' konnte nicht gelesen werden; Institut wird ausgelassen; Fehlermeldung: ", error);
            continue;
         }

         Logger.debug("Die Hauptkontoart die abgerufen werden kann: " + accountType1);
         boolean haveCreditCardSync = false;

         try {
            Field fieldDeclaration = optionsClass.getClass().getDeclaredField("NEED_CREDITCARDNR");
            fieldDeclaration.setAccessible(true);
            haveCreditCardSync = (Boolean)fieldDeclaration.get(boolean.class);
         } catch (Exception error) {
            Logger.error("'NEED_CREDITCARDNR' konnte nicht gelesen werden; Institut wird ausgelassen; Fehlermeldung: ", error);
            continue;
         }

         Logger.debug("Bei dieser Bank kann eine Kreditkarte abgerufen werden: " + haveCreditCardSync);
         if (!StringCharUtils.isNullOrEmptyOrNothing(accountType1)) {
            acountCreateButton[i] = AccountAssistantControls.getCreateAccountButton(this.shell, banksComposite, INSTITUTS_PARAMETERS.get(i), 1, display);
            this.BUTTONSCOUNT++;
            tabListCreateButtonsList.add(acountCreateButton[i]);
         } else if (StringCharUtils.isNullOrEmptyOrNothing(accountType1) && haveCreditCardSync) {
            acountCreateButton[i] = AccountAssistantControls.getCreateAccountButton(this.shell, banksComposite, INSTITUTS_PARAMETERS.get(i), 2, display);
            this.BUTTONSCOUNT++;
            tabListCreateButtonsList.add(acountCreateButton[i]);
         } else {
            // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
            Label lblPlatzhalter = new Label(banksComposite, 0);
            lblPlatzhalter.setBackground(SWTResourceManager.getThemeBackground());
            lblPlatzhalter.setText("#Error ACCOUNTTYPE1");
         }

         String accountType2 = null;

         try {
            Field fieldDeclaration = optionsClass.getClass().getDeclaredField("ACCOUNTTYPE2");
            fieldDeclaration.setAccessible(true);
            accountType2 = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Zweite Account-Art 'ACCOUNTTYPE2' konnte nicht gelesen werden; Institut wird ausgelassen; Fehlermeldung: ", error);
            continue;
         }

         Logger.debug("Die Zusatz-Kontoart die abgerufen werden kann: " + accountType2);
         ArrayList<String> fixSubAccount = null;

         try {
            Field fieldDeclaration = optionsClass.getClass().getDeclaredField("FIXSUBACCOUNT_LIST");
            fieldDeclaration.setAccessible(true);
            fixSubAccount = (ArrayList<String>)fieldDeclaration.get(new ArrayList());
         } catch (Exception error) {
            Logger.error("Anzahl fester Unterkonten 'FIXSUBACCOUNT_LIST' konnte nicht gelesen werden; Institut wird ausgelassen; Fehlermeldung: ", error);
            continue;
         }

         Logger.debug("Anzahl der festen Unterkonto-Angaben: " + fixSubAccount.size());
         if (!StringCharUtils.isNullOrEmptyOrNothing(accountType2) && fixSubAccount.size() == 0) {
            // Fork 1.0.24: 3 statt 1, sonst trägt der zweite Knopf den Namen der ersten Kontoart (bisher nutzte kein Institut ACCOUNTTYPE2)
            acountCreateButton2[i] = AccountAssistantControls.getCreateAccountButton(this.shell, banksComposite, INSTITUTS_PARAMETERS.get(i), 3, display);
            this.BUTTONSCOUNT++;
            tabListCreateButtonsList.add(acountCreateButton2[i]);
         } else if (!StringCharUtils.isNullOrEmptyOrNothing(accountType1) && haveCreditCardSync && StringCharUtils.isNullOrEmptyOrNothing(accountType2)) {
            acountCreateButton2[i] = AccountAssistantControls.getCreateAccountButton(this.shell, banksComposite, INSTITUTS_PARAMETERS.get(i), 2, display);
            this.BUTTONSCOUNT++;
            tabListCreateButtonsList.add(acountCreateButton2[i]);
         } else if (!StringCharUtils.isNullOrEmptyOrNothing(accountType2) && fixSubAccount.size() > 0) {
            acountCreateButton2[i] = AccountAssistantControls.getCreateAccountButton(this.shell, banksComposite, INSTITUTS_PARAMETERS.get(i), 3, display);
            this.BUTTONSCOUNT++;
            tabListCreateButtonsList.add(acountCreateButton2[i]);
         } else if (!StringCharUtils.isNullOrEmptyOrNothing(accountType1) && !haveCreditCardSync && StringCharUtils.isNullOrEmptyOrNothing(accountType2)) {
            // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
            Label lblPlatzhalter = new Label(banksComposite, 0);
            lblPlatzhalter.setBackground(SWTResourceManager.getThemeBackground());
         } else if (StringCharUtils.isNullOrEmptyOrNothing(accountType1) && StringCharUtils.isNullOrEmptyOrNothing(accountType2) && haveCreditCardSync) {
            // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
            Label lblPlatzhalter = new Label(banksComposite, 0);
            lblPlatzhalter.setBackground(SWTResourceManager.getThemeBackground());
         } else {
            // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
            Label lblPlatzhalter = new Label(banksComposite, 0);
            lblPlatzhalter.setBackground(SWTResourceManager.getThemeBackground());
            lblPlatzhalter.setText("#Error KontoType2");
         }

         if (acountCreateButton2[i] != null) {
            banksComposite.pack();
            banksCompositeWithAfterButton = banksComposite.getBounds().width;
            Logger.debug("banksComposite With after pack: " + banksCompositeWithAfterButton);
         }
      }

      int widthShell = banksCompositeWithAfterButton + 70;
      if (widthShell < 700) {
         widthShell = 700;
      }

      Logger.debug("widthShell: " + widthShell);
      this.shell.setSize(widthShell, 680);
      shellBounds = this.shell.getBounds(); // Fork 1.0.28: nur noch zentrieren, Positionen kommen vom Layout
      this.shell.setLocation(bounds.x + (bounds.width - shellBounds.width) / 2, bounds.y + (bounds.height - shellBounds.height) / 2);
      scrolledBanksComposite.setContent(banksComposite);
      scrolledBanksComposite.setMinSize(banksComposite.computeSize(-1, -1));
      this.ibanInput.addTraverseListener(event -> {
         if (event.detail == 16) {
            event.doit = false;
            String osname = System.getProperty("os.name").toLowerCase();
            if (osname.contains("mac")) {
               acountCreateButton[0].forceFocus();
            } else {
               btnPruefen.forceFocus();
            }
         } else if (event.detail == 8) {
            event.doit = false;
            acountCreateButton[acountCreateButton.length - 1].forceFocus();
         }
      });
      btnPruefen.addTraverseListener(event -> {
         if (event.detail == 16) {
            event.doit = false;
            acountCreateButton[0].forceFocus();
         }
      });
      Listener scrollAutomator = new Listener() {
         @Override
         public void handleEvent(Event e) {
            Control child = (Control)e.widget;
            Rectangle bounds = child.getBounds();
            Rectangle area = scrolledBanksComposite.getClientArea();
            Point origin = scrolledBanksComposite.getOrigin();
            if (origin.x > bounds.x) {
               origin.x = Math.max(0, bounds.x);
            }

            if (origin.y > bounds.y) {
               origin.y = Math.max(0, bounds.y);
            }

            if (origin.x + area.width < bounds.x + bounds.width) {
               origin.x = Math.max(0, bounds.x + bounds.width - area.width);
            }

            if (origin.y + area.height < bounds.y + bounds.height) {
               origin.y = Math.max(0, bounds.y + bounds.height - area.height);
            }

            scrolledBanksComposite.setOrigin(origin);
         }
      };
      Logger.debug("Institut Count: " + INSTITUT_COUNT);
      Logger.debug("Create-Buttons Count: " + this.BUTTONSCOUNT);
      TraverseListener tabbedAction = new TraverseListener() {
         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 16) {
               event.doit = false;
               int buttonround = 0;

               for (Button currentButton : tabListCreateButtonsList) {
                  if (currentButton.isFocusControl()) {
                     Logger.debug("current aktiv button, come from: " + currentButton.toString() + " | " + currentButton.getToolTipText());
                     if (buttonround < AccountAssistantWizard.this.BUTTONSCOUNT - 1) {
                        tabListCreateButtonsList.get(buttonround + 1).forceFocus();
                     } else {
                        AccountAssistantWizard.this.ibanInput.forceFocus();
                     }
                     break;
                  }

                  buttonround++;
               }
            } else if (event.detail == 8) {
               event.doit = false;
               int buttonround = 0;

               for (Button currentButton : tabListCreateButtonsList) {
                  if (currentButton.isFocusControl()) {
                     Logger.debug("current aktiv button, come from: " + currentButton.toString() + " | " + currentButton.getToolTipText());
                     if (buttonround == 0) {
                        String osname = System.getProperty("os.name").toLowerCase();
                        if (osname.contains("mac")) {
                           AccountAssistantWizard.this.ibanInput.forceFocus();
                        } else {
                           btnPruefen.forceFocus();
                        }
                     } else {
                        tabListCreateButtonsList.get(buttonround - 1).forceFocus();
                     }
                     break;
                  }

                  buttonround++;
               }
            }
         }
      };

      for (Button currentButton : tabListCreateButtonsList) {
         currentButton.addTraverseListener(tabbedAction);
         currentButton.addListener(26, scrollAutomator);
         Logger.trace("success added tabbed- and scroll-action to button: " + currentButton.getToolTipText());
      }

      Logger.trace("tabList:" + StringCharUtils.formatedArrayListForLog(tabListCreateButtonsList));
      // Fork 1.0.28 (Fehlerbehebung): Tab-Listen nur auf den tatsächlichen Eltern setzen – ibanInput/btnPruefen
      // liegen seit dem Layout-Umbau im Composite „suche“, banksComposite im ScrolledComposite-Viewport.
      suche.setTabList(new Control[]{this.ibanInput, btnPruefen});
      this.shell.setTabList(new Control[]{suche, scrolledBanksComposite});
      banksComposite.setTabList(tabListCreateButtonsList.toArray(new Control[0]));
   }

   private void checkIBAN() {
      boolean thisBankIsOK = false;

      try {
         final String iban = this.ibanInput.getText().replaceAll("\\s+", "");
         if (!StringCharUtils.isNullOrEmptyOrNothing(iban)) {
            // Fork 1.0.8: iban-commons statt OBanToo (Issue #14); ungültige IBAN wirft InvalidIbanException wie bisher SEPAException
            Iban i = Iban.of(iban);
            Logger.debug("search for iban: country: " + i.getCountryName() + ", bank code: " + i.getBankCode());
            if (iban.startsWith("DE") && IbanTeile.hatBankUndKonto(i)) {
               final String kontonr = IbanTeile.konto(i);
               Logger.debug("Kontonummer aus IBAN: " + kontonr);
               final String blz = IbanTeile.blz(i);
               Logger.debug("BLZ aus IBAN: " + blz);

               for (int x = 0; x < INSTITUT_COUNT; x++) {
                  final Object optionsClass = INSTITUTS_PARAMETERS.get(x).getDeclaredConstructor().newInstance();

                  try {
                     Field blzFieldDeclaration = null;

                     try {
                        blzFieldDeclaration = optionsClass.getClass().getDeclaredField("BLZ");
                     } catch (Exception error) {
                        Logger.error(
                           "Keine BLZ in Parameterdatei bei Institut vorhanden: " + ((Class)optionsClass).getCanonicalName() + " (Error: " + error + ")"
                        );
                        continue;
                     }

                     blzFieldDeclaration.setAccessible(true);
                     Class<?> blzFieldDeclarationType = blzFieldDeclaration.getType();
                     if (blzFieldDeclarationType.equals(ArrayList.class)) {
                        ArrayList<String> blzArray = (ArrayList<String>)blzFieldDeclaration.get(new ArrayList());

                        for (int blzCheck = 0; blzCheck < blzArray.size(); blzCheck++) {
                           if (blzArray.get(blzCheck).equals(blz)) {
                              thisBankIsOK = true;
                           }
                        }
                     } else {
                        if (!blzFieldDeclarationType.equals(String.class)) {
                           Logger.error("Field 'BLZ' hat keine erwartete Klassenart; Institut wird ausgelassen");
                           continue;
                        }

                        String blzToCheck = (String)blzFieldDeclaration.get(new String());
                        if (blzToCheck.equals(blz)) {
                           thisBankIsOK = true;
                        }
                     }

                     if (!thisBankIsOK) {
                        Field blz2FieldDeclaration = null;

                        try {
                           blz2FieldDeclaration = optionsClass.getClass().getDeclaredField("BLZ2");
                        } catch (Exception error) {
                           continue;
                        }

                        Class<?> blz2FieldDeclarationType = blz2FieldDeclaration.getType();
                        if (blz2FieldDeclarationType.equals(ArrayList.class)) {
                           ArrayList<String> blz2Array = (ArrayList<String>)blz2FieldDeclaration.get(new ArrayList());

                           for (int blz2Check = 0; blz2Check < blz2Array.size(); blz2Check++) {
                              if (blz2Array.get(blz2Check).equals(blz)) {
                                 thisBankIsOK = true;
                              }
                           }
                        } else {
                           if (!blz2FieldDeclarationType.equals(String.class)) {
                              Logger.error("Field 'BLZ2' hat keine erwartete Klassenart; Institut wird ausgelassen");
                              continue;
                           }

                           String blz2ToCheck = (String)blz2FieldDeclaration.get(new String());
                           if (blz2ToCheck.equals(blz)) {
                              thisBankIsOK = true;
                           }
                        }
                     }
                  } catch (Exception error) {
                     Logger.error("Check auf BLZ fehlerhaft: ", error);
                     return;
                  }

                  if (thisBankIsOK) {
                     try {
                        SWTUtil.disposeChildren(this.shell);
                        this.shell.close();
                        this.shell.dispose();
                     } catch (Exception error) {
                        Logger.error("Closing the newAccountWizard-Shell failed:\n", error);
                     }

                     Field longNameFieldDeclaration = optionsClass.getClass().getDeclaredField("LONG_NAME");
                     longNameFieldDeclaration.setAccessible(true);
                     final String bankDescription = (String)longNameFieldDeclaration.get(new String());
                     Field accountType1FieldDeclaration = optionsClass.getClass().getDeclaredField("ACCOUNTTYPE1");
                     accountType1FieldDeclaration.setAccessible(true);
                     final String accountType1 = (String)accountType1FieldDeclaration.get(new String());
                     Field accountType2FieldDeclaration = optionsClass.getClass().getDeclaredField("ACCOUNTTYPE2");
                     accountType2FieldDeclaration.setAccessible(true);
                     final String accountType2 = (String)accountType2FieldDeclaration.get(new String());
                     Display.getDefault().asyncExec((Runnable)() -> {
                        int accountArt = 1;
                        String AccountType = null;
                        if (!StringCharUtils.isNullOrEmptyOrNothing(accountType1)) {
                           if (accountType1.contains("Kreditkarte")) {
                              accountArt = 2;
                           }

                           AccountType = accountType1;
                        } else if (!StringCharUtils.isNullOrEmptyOrNothing(accountType2)) {
                           AccountType = accountType2;
                        }

                        if (StringCharUtils.isNullOrEmptyOrNothing(accountType1) && StringCharUtils.isNullOrEmptyOrNothing(accountType2)) {
                           accountArt = 2;
                           AccountType = "Kreditkartenkonto";
                        }

                        // Fork 1.0.27: Bei zwei Kontoarten (z. B. Trade Republic Girokonto und Depot) nachfragen statt immer die erste zu nehmen
                        int kontoart;
                        try {
                           kontoart = KontoartDialog.frage(bankDescription, accountType1, accountType2);
                        } catch (OperationCanceledException abbruch) {
                           kontoart = KontoartDialog.ABGEBROCHEN;
                        } catch (Exception fehler) {
                           Logger.error("Auswahl der Kontoart fehlgeschlagen", fehler);
                           return;
                        }

                        if (kontoart == KontoartDialog.ABGEBROCHEN) {
                           Logger.info("Auswahl der Kontoart abgebrochen");
                           return;
                        }

                        if (kontoart == KontoartDialog.ZWEITE) {
                           accountArt = kontoart;
                           AccountType = accountType2;
                        }

                        Logger.debug(">>> Unterstützung die durch die IBAN gefunden wurde: " + bankDescription + " <<<");
                        AccountCreator createAccountDialog = new AccountCreator(GUI.getShell(), 32768);

                        try {
                           if (kontoart == KontoartDialog.ERSTE) { // Fork 1.0.27: IBAN und Kontonummer gehören zur ersten Kontoart
                              AccountCreator.setIBAN(iban);
                              AccountCreator.setKontonummer(kontonr);
                              AccountCreator.setBLZ(blz);
                           }
                           AccountCreator.setInstitutOptionsClass(optionsClass.getClass());
                           AccountCreator.setAccountArtIdent(accountArt);
                           String vorWort = "Neues ";
                           if (AccountType.contains("karte") && !AccountType.contains("kartenkonto")) {
                              vorWort = "Neue ";
                           }

                           AccountCreator.setAccountArtHeader(vorWort + AccountType);
                           createAccountDialog.open();
                        } catch (OperationCanceledException oce) {
                           Logger.info(oce.getMessage());
                        } catch (Exception er) {
                           Logger.error("error while opening createAccount-Dialog after IBAN-Check", er);
                        }
                     });
                     break;
                  }
               }

               if (!thisBankIsOK) {
                  Logger.warn("Keine Unterstützung für diese BLZ aus der IBAN gefunden");
                  this.ibanLabel.setText("Keine Unterstützung für diese BLZ aus der IBAN gefunden");
                  this.ibanLabel.setForeground(SWTResourceManager.getThemeForeground());
               }
            } else {
               Logger.error("Bei der Suche werden nur deutsche IBAN unterstützt. Bitte wählen Sie ein Institut aus der Liste");
               this.ibanLabel.setText("Es werden nur deutsche IBAN bei der Suche unterstützt. Bitte wählen Sie ein Institut aus der Liste");
               this.ibanLabel.setForeground(SWTResourceManager.getThemeForeground());
            }
         }
      } catch (Exception ibanError) {
         Logger.error("IBAN-Daten ungültig oder allgemeiner Fehler: ", ibanError);
         this.ibanLabel.setText("IBAN-Daten ungültig oder allgemeiner Fehler: " + ibanError.getMessage());
         this.ibanLabel.setForeground(SWTResourceManager.getThemeForeground());
      }
   }
}
