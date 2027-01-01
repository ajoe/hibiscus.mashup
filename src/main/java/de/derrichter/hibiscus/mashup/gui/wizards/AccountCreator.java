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

import de.willuhn.datasource.rmi.DBObject;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.action.BrowseURL;
// Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
import de.derrichter.finance.websync.utils.IbanTeile;
// Fork 1.0.9: Prüfungen aus commons-validator (203 kB) jetzt in NummernPruefung
import de.derrichter.finance.websync.utils.NummernPruefung;
import de.speedbanking.iban.Iban;
import de.speedbanking.iban.InvalidIbanException;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.server.HBCIDBServiceImpl;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URISyntaxException;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import org.apache.commons.lang3.exception.ExceptionUtils;
// Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.ScrolledComposite;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.FocusEvent;
import org.eclipse.swt.events.FocusListener;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackAdapter;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.events.PaintListener;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.events.TraverseEvent;
import org.eclipse.swt.events.TraverseListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Dialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.eclipse.wb.swt.SWTResourceManager;

public class AccountCreator extends Dialog {
   protected Object result;
   protected Shell shell;
   private static Class<?> INSTITUTE_OPTIONS = null;
   private static int ACCOUNT_ART_IDENT;
   private static String VALUE_HEADER = "";
   private static String VALUE_IBAN = "";
   private static String VALUE_ACCNUMBER = "";
   private static String VALUE_BLZ = "";
   private Label lblHeader;
   private Text txtIBAN;
   private String txtBIC;
   private Text txtBLZ;
   private Combo cmbBLZ;
   private Text txtKontonummer;
   private Combo cmbKontonummer;
   private Text txtAnmeldekennung;
   private Text txtKreditkartennummer;
   private Text txtUnterkonto;
   private Combo cmbUnterkonto;
   private boolean kontonummerVorgeschlagen; // Fork 1.0.27: der Vorschlag aus der IBAN kommt nur einmal
   private boolean toCheckGetSetIBAN;
   private boolean toCheckGetSetBICtxt;
   private boolean toCheckGetSetBLZtxt;
   private boolean toCheckGetSetBLZcmb;
   private boolean toCheckGetSetKontoNRtxt;
   private boolean toCheckGetSetKontoNRcmb;
   private boolean toCheckGetSetUsername;
   private boolean toCheckGetSetCreditcardNr;
   private boolean toCheckGetSetUnterkontoTxt;
   private boolean toCheckGetSetUnterkontoCmb;
   private Label lblError;
   private ArrayList<String> extraAttributes;
   private Button[] cbxExtraAttributes;
   private Text[] txtExtraAttributes;

   public static void setInstitutOptionsClass(Class<?> file) {
      INSTITUTE_OPTIONS = file;
   }

   public static void setAccountArtIdent(int accountArtId) {
      ACCOUNT_ART_IDENT = accountArtId;
   }

   public static void setAccountArtHeader(String str) {
      VALUE_HEADER = str;
   }

   public static void setKontonummer(String str) {
      VALUE_ACCNUMBER = str;
   }

   public static void setBLZ(String str) {
      VALUE_BLZ = str;
   }

   public static void setIBAN(String str) {
      VALUE_IBAN = str;
   }

   public AccountCreator(Shell parent, int style) {
      super(parent, style);
      this.setText("Neues non-HBCI Konto anlegen");
      INSTITUTE_OPTIONS = null;
      ACCOUNT_ART_IDENT = 0;
      VALUE_HEADER = "";
      VALUE_ACCNUMBER = "";
      VALUE_BLZ = "";
      VALUE_IBAN = "";
   }

   public Object open() {
      DatenHinweis.zeige(INSTITUTE_OPTIONS); // Fork 1.0.20: Institute, für die noch Daten der Nutzer fehlen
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
      String headerFont = null;
      int headerTextSize = 0;
      String labelFont = null;
      int labelTextSize = 0;
      String fieldFont = null;
      int fieldTextSize = 0;
      String buttonFont = null;
      int errorFontSize = 0;
      int hidpiWin = 0;
      if (System.getProperty("os.name").contains("Mac")) {
         headerFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         headerTextSize = 24;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 16;
         fieldFont = display.getSystemFont().getFontData()[0].getName();
         fieldTextSize = 14;
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         errorFontSize = 11;
      } else if (System.getProperty("os.name").contains("Win") && bounds.width <= 1920) {
         headerFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         headerTextSize = 20;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 12;
         fieldFont = display.getSystemFont().getFontData()[0].getName();
         fieldTextSize = 12;
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         errorFontSize = 9;
      } else if (System.getProperty("os.name").contains("Win") && bounds.width > 1920) {
         headerFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         headerTextSize = 16;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 12;
         fieldFont = display.getSystemFont().getFontData()[0].getName();
         fieldTextSize = 12;
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         errorFontSize = 8;
         hidpiWin = 8;
      } else if (System.getProperty("os.name").contains("Linux") && bounds.width <= 1920) {
         headerFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         headerTextSize = 18;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
         fieldFont = display.getSystemFont().getFontData()[0].getName();
         fieldTextSize = 12;
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         errorFontSize = 9;
      } else if (System.getProperty("os.name").contains("Linux") && bounds.width > 1920) {
         headerFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         headerTextSize = 18;
         labelFont = display.getSystemFont().getFontData()[0].getName(); // Fork 1.0.25: Systemschrift statt mitgeliefertem Font
         labelTextSize = 14;
         fieldFont = display.getSystemFont().getFontData()[0].getName();
         fieldTextSize = 12;
         buttonFont = display.getSystemFont().getFontData()[0].getName();
         errorFontSize = 9;
      }

      this.shell = new Shell(this.getParent(), 32864);
      this.shell.setImage(SWTResourceManager.getImage(AccountCreator.class, "/img/mashup.ico"));
      this.shell.addListener(21, new Listener() {
         @Override
         public void handleEvent(Event event) {
            SWTUtil.disposeChildren(AccountCreator.this.shell);
            AccountCreator.this.shell.dispose();
            Display.getCurrent().getShells()[0].forceActive();
         }
      });
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Grau
      this.shell.setBackgroundMode(1);
      this.shell.setBackground(SWTResourceManager.getThemeBackground());
      this.shell.setSize(600, 680);
      this.shell.setText(this.getText());
      this.shell.setLayout(new GridLayout(1, false)); // Fork 1.0.28: GridLayout statt Null-Layout
      Rectangle rect = this.shell.getBounds();
      int x = bounds.x + (bounds.width - rect.width) / 2;
      int y = bounds.y + (bounds.height - rect.height) / 2;
      this.shell.setLocation(x, y);
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Weiß
      Composite header = new Composite(this.shell, 0);
      header.setBackground(SWTResourceManager.getThemeBackground());
      header.setLayout(new GridLayout(1, false));
      header.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false)); // Fork 1.0.28
      Button logoHeader = new Button(header, SWT.PUSH); // Fork 1.0.28: echter Button statt Label
      GridData logoPlatz = new GridData(SWT.BEGINNING, SWT.BEGINNING, false, false);
      logoPlatz.widthHint = 120;
      logoPlatz.heightHint = 40;
      logoHeader.setLayoutData(logoPlatz);
      String logoPath = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("LOGO_PATH");
         fieldDeclaration.setAccessible(true);
         logoPath = (String)fieldDeclaration.get(new String());
         logoHeader.setImage(SWTUtil.getImage(logoPath));
      } catch (Exception error) {
         Logger.error("'LOGO_PATH' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(logoPath)) {
         logoHeader.setText("Abfragefehler 'LOGO_PATH' #null");
      }

      logoHeader.addListener(SWT.Selection, ereignis -> { // Fork 1.0.28: Selection statt mouseDown
            String adurl = null;

            try {
               Field fieldDeclaration = AccountCreator.INSTITUTE_OPTIONS.getDeclaredField("AD_URL");
               fieldDeclaration.setAccessible(true);
               adurl = (String)fieldDeclaration.get(null);
            } catch (Exception error) {
               Logger.error("'AD_URL' konnte nicht gelesen werden; Fehlermeldung:", error);
            }

            if (StringCharUtils.isNullOrEmptyOrNothing(adurl)) {
               adurl = "Abfragefehler 'AD_URL' #null";
            }

            try {
               BrowseURL.browse(new URI(adurl));
            } catch (URISyntaxException error) {
               Logger.error("URL-Syntax fehlerhaft:\n", error);
            }
      });
      logoHeader.setCursor(SWTResourceManager.getCursor(21));
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Schwarz
      this.lblHeader = new Label(header, 16777216);
      this.lblHeader.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false));
      this.lblHeader.setFont(SWTResourceManager.getFont(headerFont, headerTextSize, 1));
      this.lblHeader.setText("Das ist ein Testkonto");
      this.lblHeader.setForeground(SWTResourceManager.getThemeForeground());
      if (!StringCharUtils.isNullOrEmptyOrNothing(VALUE_HEADER)) {
         this.lblHeader.setText(VALUE_HEADER);
      }

      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Grau
      Label headerSeparator = new Label(this.shell, 258);
      GridData kopfTrennPlatz = new GridData(SWT.FILL, SWT.CENTER, true, false);
      kopfTrennPlatz.heightHint = 2;
      headerSeparator.setLayoutData(kopfTrennPlatz);
      headerSeparator.setBackground(SWTResourceManager.getThemeBackground());
      headerSeparator.setForeground(SWTResourceManager.getThemeBackground());
      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Grau
      ScrolledComposite scrolledComposite = new ScrolledComposite(this.shell, 512);
      scrolledComposite.setExpandHorizontal(true);
      scrolledComposite.setBackground(SWTResourceManager.getThemeBackground());
      GridData scrollPlatz = new GridData(SWT.FILL, SWT.FILL, true, true);
      scrollPlatz.heightHint = 460;
      scrolledComposite.setLayoutData(scrollPlatz);
      scrolledComposite.setExpandVertical(true);
      Composite comData = new Composite(scrolledComposite, 0);
      comData.setBackground(SWTResourceManager.getThemeBackground());
      comData.setLayout(new GridLayout(1, false));
      boolean isNeedCreditcardNr = false;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("NEED_CREDITCARDNR");
         fieldDeclaration.setAccessible(true);
         isNeedCreditcardNr = (Boolean)fieldDeclaration.get(boolean.class);
      } catch (Exception error) {
         Logger.error("'NEED_CREDITCARDNR' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      String iban = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("IBAN");
         fieldDeclaration.setAccessible(true);
         iban = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("'IBAN' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Grau/Weiß
      // Fork 1.0.24: Institute ohne passende IBAN blenden das Feld aus (ASK_IBAN)
      if (!Boolean.FALSE.equals(freiwilligeAngabe("ASK_IBAN")) && (ACCOUNT_ART_IDENT != 2 || !StringCharUtils.isNullOrEmptyOrNothing(iban))) {
         Label lblIBAN = new Label(comData, 0);
         lblIBAN.setBackground(SWTResourceManager.getThemeBackground());
         lblIBAN.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
         lblIBAN.setText("IBAN");
         lblIBAN.setForeground(SWTResourceManager.getThemeForeground());
         lblIBAN.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
         this.txtIBAN = new Text(comData, 16777216);
         this.txtIBAN.setToolTipText("Geben oder kopieren Sie Ihre IBAN hier ein");
         if (StringCharUtils.isNullOrEmpty(iban)
            || ACCOUNT_ART_IDENT != 2
               && !this.lblHeader.getText().contains("PayPal")
               && !this.lblHeader.getText().contains("Bezahlkarte")
               && !this.lblHeader.getText().contains("Kreditkarte")
               && !this.lblHeader.getText().contains("Tagesgeld")) {
            if (!StringCharUtils.isNullOrEmpty(VALUE_IBAN)) {
               this.txtIBAN.setText(VALUE_IBAN);
               this.txtIBAN.setEnabled(false);
            } else {
               this.txtIBAN.setText("optional (notwendig für Überweisungen)");
            }
         } else {
            this.txtIBAN.setText(iban);
            this.txtIBAN.setEnabled(false);
         }

         this.txtIBAN.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
         this.txtIBAN.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(ModifyEvent e) {
               AccountCreator.this.lblError.setText("");
               AccountCreator.this.schlageKontonummerVor(); // Fork 1.0.27
            }
         });
         this.txtIBAN.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseDown(MouseEvent e) {
               if (AccountCreator.this.txtIBAN.getText().equals("optional (notwendig für Überweisungen)")) {
                  AccountCreator.this.txtIBAN.setText("");
               }
            }
         });
         this.txtIBAN.addFocusListener(new FocusListener() {
            @Override
            public void focusLost(FocusEvent e) {
               if (AccountCreator.this.txtIBAN.getText().equals("")) {
                  AccountCreator.this.txtIBAN.setText("optional (notwendig für Überweisungen)");
               }
            }

            @Override
            public void focusGained(FocusEvent e) {
               if (AccountCreator.this.txtIBAN.getText().equals("optional (notwendig für Überweisungen)")) {
                  AccountCreator.this.txtIBAN.setText("");
               }
            }
         });
         GridData gd_txtIBAN = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_txtIBAN.minimumWidth = 350;
         this.txtIBAN.setLayoutData(gd_txtIBAN);
         this.toCheckGetSetIBAN = true;
         new Label(comData, 0);
      }

      Label lblBLZ = new Label(comData, 0);
      lblBLZ.setBackground(SWTResourceManager.getThemeBackground());
      lblBLZ.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
      lblBLZ.setText("BLZ");
      lblBLZ.setForeground(SWTResourceManager.getThemeForeground());
      lblBLZ.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
      ArrayList<String> blzList = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("BANKNR_LIST");
         fieldDeclaration.setAccessible(true);
         blzList = (ArrayList<String>)fieldDeclaration.get(new ArrayList());
      } catch (Exception error) {
         Logger.error("'BANKNR_LIST' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (blzList.size() == 0) {
         this.txtBLZ = new Text(comData, 16777216);
         this.txtBLZ.setToolTipText("Die notwendige BLZ zur Zuordnung der Unterstützung");
         this.txtBLZ.setEnabled(false);
         String blz = null;

         try {
            Field blzFieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("BLZ");
            blzFieldDeclaration.setAccessible(true);
            blz = (String)blzFieldDeclaration.get(new String());
            if (!StringCharUtils.isNullOrEmpty(blz)) {
               this.txtBLZ.setText(blz);
            }

            if (StringCharUtils.isNullOrEmptyOrNothing(blz)) {
               this.txtBLZ.setText("Abfragefehler 'BLZ' #null");
            }
         } catch (Exception error) {
            Logger.error("getBLZ fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }

         this.txtBLZ.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
         GridData gd_txtBLZ = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_txtBLZ.minimumWidth = 350;
         this.txtBLZ.setLayoutData(gd_txtBLZ);
         this.toCheckGetSetBLZtxt = true;
      } else {
         this.cmbBLZ = new Combo(comData, 8);
         this.cmbBLZ.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
               AccountCreator.this.lblError.setText("");
            }
         });
         String[] blzArray = blzList.toArray(new String[0]);
         if (blzArray != null) {
            this.cmbBLZ.setItems(blzArray);
         }

         if (!StringCharUtils.isNullOrEmptyOrNothing(VALUE_BLZ)) {
            String[] cmbBLZArray = this.cmbBLZ.getItems();

            for (int cmbIdx = 0; cmbIdx < cmbBLZArray.length; cmbIdx++) {
               if (cmbBLZArray[cmbIdx].contains(VALUE_BLZ)) {
                  this.cmbBLZ.select(cmbIdx);
                  this.cmbBLZ.setEnabled(false);
               }
            }

            if (this.cmbBLZ.getSelectionIndex() == -1) {
               Logger.error("cmbBLZ.select(cmbIdx) fehlgeschlagen; keine Treffer zum selektieren!");
            }
         }

         GridData gd_cmbBLZ = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_cmbBLZ.minimumWidth = 325;
         this.cmbBLZ.setLayoutData(gd_cmbBLZ);
         this.toCheckGetSetBLZcmb = true;
      }

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("BIC");
         fieldDeclaration.setAccessible(true);
         if (!StringCharUtils.isNullOrEmptyOrNothing((String)fieldDeclaration.get(new String()))) {
            this.txtBIC = (String)fieldDeclaration.get(new String());
            this.toCheckGetSetBICtxt = true;
         }
      } catch (Exception error) {
         Logger.error("'BIC' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      new Label(comData, 0);
      ArrayList<String> kontonummerList = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("FIXACCOUNTNR_LIST");
         fieldDeclaration.setAccessible(true);
         kontonummerList = (ArrayList<String>)fieldDeclaration.get(new ArrayList());
      } catch (Exception error) {
         Logger.error("'FIXACCOUNTNR_LIST' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      Label lblKontonummer = new Label(comData, 0);
      lblKontonummer.setBackground(SWTResourceManager.getThemeBackground());
      lblKontonummer.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
      // Fork 1.0.24: eigene Beschriftung, z. B. „Vertragsnummer“ (ACCOUNTNR_LABEL)
      Object beschriftung = freiwilligeAngabe("ACCOUNTNR_LABEL");
      lblKontonummer.setText(beschriftung == null ? "Kontonummer" : beschriftung.toString());
      lblKontonummer.setForeground(SWTResourceManager.getThemeForeground());
      lblKontonummer.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
      if (kontonummerList.size() < 2) {
         this.txtKontonummer = new Text(comData, 16777216);
         this.txtKontonummer.setToolTipText("Geben oder kopieren Sie die abzurufende Kontonummer hier ein");
         if (kontonummerList.size() == 0) {
            if (!StringCharUtils.isNullOrEmptyOrNothing(VALUE_ACCNUMBER)) {
               this.txtKontonummer.setText(VALUE_ACCNUMBER);
               this.txtKontonummer.setEnabled(false);
            } else {
               this.txtKontonummer.setText("");
            }
         } else if (kontonummerList.size() == 1) {
            this.txtKontonummer.setText(kontonummerList.get(0));
            this.txtKontonummer.setEnabled(false);
         }

         this.txtKontonummer.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
         GridData gd_txtKontonummer = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_txtKontonummer.minimumWidth = 350;
         this.txtKontonummer.setLayoutData(gd_txtKontonummer);
         this.toCheckGetSetKontoNRtxt = true;
      } else {
         this.cmbKontonummer = new Combo(comData, 16777224);
         this.cmbKontonummer.addSelectionListener(new SelectionAdapter() {
            @Override
            public void widgetSelected(SelectionEvent e) {
               AccountCreator.this.lblError.setText("");
            }
         });
         String[] kontonummerArray = kontonummerList.toArray(new String[0]);
         if (kontonummerArray != null) {
            this.cmbKontonummer.setItems(kontonummerArray);
         }

         if (!StringCharUtils.isNullOrEmptyOrNothing(VALUE_ACCNUMBER)) {
            String[] cmbKontoNrArray = this.cmbKontonummer.getItems();

            for (int cmbIdx = 0; cmbIdx < cmbKontoNrArray.length; cmbIdx++) {
               if (cmbKontoNrArray[cmbIdx].contains(VALUE_ACCNUMBER)) {
                  this.cmbKontonummer.select(cmbIdx);
                  this.cmbKontonummer.setEnabled(false);
               }
            }

            if (this.cmbBLZ.getSelectionIndex() == -1) {
               Logger.error("cmbKontonummer.select(cmbIdx) fehlgeschlagen; keine Treffer zum selektieren!");
            }
         }

         GridData gd_cmbKontonummer = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_cmbKontonummer.minimumWidth = 325;
         this.cmbKontonummer.setLayoutData(gd_cmbKontonummer);
         this.toCheckGetSetKontoNRcmb = true;
      }

      if (!StringCharUtils.isNullOrEmpty(iban) && ACCOUNT_ART_IDENT == 2) {
         // Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
         Iban i = null;

         try {
            i = Iban.of(iban);
         } catch (InvalidIbanException error) {
            Logger.error("new IBAN fehlerhaft:\n", error);
         }

         if (i != null) {
            if (!IbanTeile.hatBankUndKonto(i)) {
               Logger.error("length of bank identifier unknown for this country");
               return;
            }

            String kontonr = IbanTeile.konto(i);
            Logger.debug("Kontonummer aus IBAN: " + kontonr);
            String blz = IbanTeile.blz(i);
            Logger.debug("BLZ aus IBAN: " + blz);
            if (blzList.size() == 0) {
               this.txtBLZ.setText(blz);
               this.txtBLZ.setEnabled(false);
            } else {
               String[] cmbBLZArray = this.cmbBLZ.getItems();

               for (int cmbIdx = 0; cmbIdx < cmbBLZArray.length; cmbIdx++) {
                  if (cmbBLZArray[cmbIdx].contains(blz)) {
                     this.cmbBLZ.select(cmbIdx);
                     this.cmbBLZ.setEnabled(false);
                  }
               }

               if (this.cmbBLZ.getSelectionIndex() == -1) {
                  Logger.error("cmbBLZ.select(cmbIdx) fehlgeschlagen; keine Treffer zum selektieren!");
               }
            }

            if (kontonummerList.size() < 2) {
               this.txtKontonummer.setText(new DecimalFormat("0000000000").format(Long.parseLong(kontonr)));
               this.txtKontonummer.setEnabled(false);
            } else {
               String[] cmbKontoNrArray = this.cmbKontonummer.getItems();

               for (int cmbIdx = 0; cmbIdx < cmbKontoNrArray.length; cmbIdx++) {
                  if (cmbKontoNrArray[cmbIdx].contains(kontonr)) {
                     this.cmbKontonummer.select(cmbIdx);
                     this.cmbKontonummer.setEnabled(false);
                  }
               }

               if (this.cmbBLZ.getSelectionIndex() == -1) {
                  Logger.error("cmbKontonummer.select(cmbIdx) fehlgeschlagen; keine Treffer zum selektieren!");
               }
            }
         }
      } else if (kontonummerList.size() == 0) {
         String infoAccountNr = null;

         try {
            Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("ACCOUNTNR_NOTE");
            fieldDeclaration.setAccessible(true);
            infoAccountNr = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Hilfetext 'ACCOUNTNR_NOTE' konnte nicht gelesen werden; Fehlermeldung:", error);
         }

         if (!StringCharUtils.isNullOrEmptyOrNothing(infoAccountNr)) {
            StyledText lblInfoAccountNr = new StyledText(comData, 64);
            lblInfoAccountNr.setBackground(SWTResourceManager.getThemeBackground());
            GridData gd_lblInfoAccountNr = new GridData(16777216, 16777216, false, false, 1, 1);
            gd_lblInfoAccountNr.widthHint = 350;
            gd_lblInfoAccountNr.minimumWidth = 350;
            lblInfoAccountNr.setLayoutData(gd_lblInfoAccountNr);
            lblInfoAccountNr.setText(infoAccountNr);
            lblInfoAccountNr.setEditable(false);
            lblInfoAccountNr.setEnabled(false);
            lblInfoAccountNr.setForeground(SWTResourceManager.getThemeForeground());
            final String labelLink = StringCharUtils.extractUrl(infoAccountNr);
            if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
               Logger.info("Found URL in lblInfoAccountNr (set Label to Link): " + labelLink);
               lblInfoAccountNr.setEnabled(true);
               StyleRange styleRange = new StyleRange();
               styleRange.start = infoAccountNr.indexOf(labelLink);
               styleRange.length = labelLink.length();
               styleRange.fontStyle = 1;
               // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Hellblau
               styleRange.foreground = display.getSystemColor(SWT.COLOR_LINK_FOREGROUND);
               lblInfoAccountNr.setStyleRange(styleRange);
               lblInfoAccountNr.setCursor(SWTResourceManager.getCursor(21));
               lblInfoAccountNr.addMouseListener(new MouseAdapter() {
                  @Override
                  public void mouseDown(MouseEvent e) {
                     try {
                        BrowseURL.browse(new URI(labelLink));
                     } catch (Exception ex) {
                        Logger.error("Open URI for Link-Event of lblInfoAccountNr failed: ", ex);
                     }
                  }
               });
                linkTastatur(lblInfoAccountNr, labelLink); // Fork 1.0.28: auch per Tastatur
            }
         }
      }

      new Label(comData, 0);
      String infoUsername = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("USERNAME_NOTE");
         fieldDeclaration.setAccessible(true);
         infoUsername = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("Hilfetext 'USERNAME_NOTE' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      String infoSubAccount = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("SUBACCOUNTNR_NOTE");
         fieldDeclaration.setAccessible(true);
         infoSubAccount = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("Hilfetext 'SUBACCOUNTNR_NOTE' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      boolean isNeedSubAccountNr = false;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("NEED_SUBACCOUNTNR");
         fieldDeclaration.setAccessible(true);
         isNeedSubAccountNr = (Boolean)fieldDeclaration.get(boolean.class);
      } catch (Exception error) {
         Logger.error("'NEED_SUBACCOUNTNR' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (isNeedCreditcardNr && ACCOUNT_ART_IDENT == 2) {
         Label lblKreditkartennummer = new Label(comData, 0);
         GridData gd_lblKreditkartennummer = new GridData(16777216, 16777216, false, false, 1, 1);
         gd_lblKreditkartennummer.minimumWidth = 350;
         lblKreditkartennummer.setLayoutData(gd_lblKreditkartennummer);
         lblKreditkartennummer.setText("Kreditkartennummer");
         lblKreditkartennummer.setBackground(SWTResourceManager.getThemeBackground());
         lblKreditkartennummer.setForeground(SWTResourceManager.getThemeForeground());
         lblKreditkartennummer.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
         this.txtKreditkartennummer = new Text(comData, 16777216);
         this.txtKreditkartennummer.setText("");
         this.txtKreditkartennummer.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
         this.txtKreditkartennummer.setToolTipText("Geben oder kopieren Sie Ihre Kreditkartennummer hier ein");
         this.txtKreditkartennummer.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(ModifyEvent e) {
               AccountCreator.this.lblError.setText("");
            }
         });
         GridData gd_txtKreditkartennummer = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_txtKreditkartennummer.minimumWidth = 350;
         this.txtKreditkartennummer.setLayoutData(gd_txtKreditkartennummer);
         String infoKreditkartennummer = null;
         if (isNeedSubAccountNr) {
            infoKreditkartennummer = infoSubAccount;
         } else {
            infoKreditkartennummer = infoUsername;
         }

         if (!StringCharUtils.isNullOrEmptyOrNothing(infoKreditkartennummer)) {
            StyledText lblInfoCreditcardNr = new StyledText(comData, 64);
            lblInfoCreditcardNr.setBackground(SWTResourceManager.getThemeBackground());
            GridData gd_lblInfoCreditcardNr = new GridData(16777216, 16777216, false, false, 1, 1);
            gd_lblInfoCreditcardNr.widthHint = 350;
            gd_lblInfoCreditcardNr.minimumWidth = 350;
            lblInfoCreditcardNr.setLayoutData(gd_lblInfoCreditcardNr);
            lblInfoCreditcardNr.setText(infoKreditkartennummer);
            lblInfoCreditcardNr.setEditable(false);
            lblInfoCreditcardNr.setEnabled(false);
            lblInfoCreditcardNr.setForeground(SWTResourceManager.getThemeForeground());
            final String labelLink = StringCharUtils.extractUrl(infoKreditkartennummer);
            if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
               Logger.info("Found URL in lblInfoCreditcardNr (set Label to Link): " + labelLink);
               lblInfoCreditcardNr.setEnabled(true);
               StyleRange styleRange = new StyleRange();
               styleRange.start = infoKreditkartennummer.indexOf(labelLink);
               styleRange.length = labelLink.length();
               styleRange.fontStyle = 1;
               // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Hellblau
               styleRange.foreground = display.getSystemColor(SWT.COLOR_LINK_FOREGROUND);
               lblInfoCreditcardNr.setStyleRange(styleRange);
               lblInfoCreditcardNr.setCursor(SWTResourceManager.getCursor(21));
               lblInfoCreditcardNr.addMouseListener(new MouseAdapter() {
                  @Override
                  public void mouseDown(MouseEvent e) {
                     try {
                        BrowseURL.browse(new URI(labelLink));
                     } catch (Exception ex) {
                        Logger.error("Open URI for Link-Event of lblInfoCreditcardNr failed: ", ex);
                     }
                  }
               });
                linkTastatur(lblInfoCreditcardNr, labelLink); // Fork 1.0.28: auch per Tastatur
            }
         }

         this.toCheckGetSetCreditcardNr = true;
         new Label(comData, 0);
      }

      if (ACCOUNT_ART_IDENT != 2 || isNeedSubAccountNr) {
         Label lblAnmeldekennung = new Label(comData, 0);
         lblAnmeldekennung.setBackground(SWTResourceManager.getThemeBackground());
         GridData gd_blbAnmeldekennung = new GridData(16777216, 16777216, false, false, 1, 1);
         gd_blbAnmeldekennung.minimumWidth = 350;
         lblAnmeldekennung.setLayoutData(gd_blbAnmeldekennung);
         lblAnmeldekennung.setText("Anmeldekennung");
         lblAnmeldekennung.setForeground(SWTResourceManager.getThemeForeground());
         lblAnmeldekennung.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
         this.txtAnmeldekennung = new Text(comData, 16777216);
         this.txtAnmeldekennung.setToolTipText("Geben oder kopieren Sie Ihre Anmeldekennung des Online-Banking hier ein");
         this.txtAnmeldekennung.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
         GridData gd_txtAnmeldekennung = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_txtAnmeldekennung.minimumWidth = 350;
         this.txtAnmeldekennung.setLayoutData(gd_txtAnmeldekennung);
         if (!StringCharUtils.isNullOrEmptyOrNothing(infoUsername)) {
            StyledText lblInfoUsername = new StyledText(comData, 64);
            lblInfoUsername.setBackground(SWTResourceManager.getThemeBackground());
            GridData gd_lblInfoUsername = new GridData(16777216, 16777216, false, false, 1, 1);
            gd_lblInfoUsername.widthHint = 350;
            gd_lblInfoUsername.minimumWidth = 350;
            lblInfoUsername.setLayoutData(gd_lblInfoUsername);
            lblInfoUsername.setText(infoUsername);
            lblInfoUsername.setEditable(false);
            lblInfoUsername.setEnabled(false);
            lblInfoUsername.setForeground(SWTResourceManager.getThemeForeground());
            final String labelLink = StringCharUtils.extractUrl(infoUsername);
            if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
               Logger.info("Found URL in gd_lblInfoUsername (set Label to Link): " + labelLink);
               lblInfoUsername.setEnabled(true);
               StyleRange styleRange = new StyleRange();
               styleRange.start = infoUsername.indexOf(labelLink);
               styleRange.length = labelLink.length();
               styleRange.fontStyle = 1;
               // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Hellblau
               styleRange.foreground = display.getSystemColor(SWT.COLOR_LINK_FOREGROUND);
               lblInfoUsername.setStyleRange(styleRange);
               lblInfoUsername.setCursor(SWTResourceManager.getCursor(21));
               lblInfoUsername.addMouseListener(new MouseAdapter() {
                  @Override
                  public void mouseDown(MouseEvent e) {
                     try {
                        BrowseURL.browse(new URI(labelLink));
                     } catch (Exception ex) {
                        Logger.error("Open URI for Link-Event of gd_lblInfoUsername failed: ", ex);
                     }
                  }
               });
                linkTastatur(lblInfoUsername, labelLink); // Fork 1.0.28: auch per Tastatur
            }
         }

         this.toCheckGetSetUsername = true;
         if (!StringCharUtils.isNullOrEmpty(infoUsername)) {
            new Label(comData, 0);
         }
      }

      ArrayList<String> subAccountList = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("FIXSUBACCOUNT_LIST");
         fieldDeclaration.setAccessible(true);
         subAccountList = (ArrayList<String>)fieldDeclaration.get(new ArrayList());
      } catch (Exception error) {
         Logger.error("'FIXSUBACCOUNT_LIST' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      Logger.debug("isNeedCreditcardNr: " + isNeedCreditcardNr);
      String accountType2 = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("ACCOUNTTYPE2");
         fieldDeclaration.setAccessible(true);
         accountType2 = (String)fieldDeclaration.get(new String());
      } catch (Exception error) {
         Logger.error("Zweite Account-Art 'ACCOUNTTYPE2' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (subAccountList.size() > 0 && ACCOUNT_ART_IDENT == 1 && StringCharUtils.isNullOrEmptyOrNothing(accountType2)
         || subAccountList.size() > 0 && ACCOUNT_ART_IDENT == 2 && !isNeedSubAccountNr
         || subAccountList.size() > 0 && ACCOUNT_ART_IDENT == 3) {
         Label lblUnterkonto = new Label(comData, 0);
         lblUnterkonto.setBackground(SWTResourceManager.getThemeBackground());
         lblUnterkonto.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
         lblUnterkonto.setText("Unterkonto");
         lblUnterkonto.setForeground(SWTResourceManager.getThemeForeground());
         lblUnterkonto.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
         if (subAccountList.size() == 0) {
            this.txtUnterkonto = new Text(comData, 16777216);
            this.txtUnterkonto.setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
            this.txtUnterkonto.addModifyListener(new ModifyListener() {
               @Override
               public void modifyText(ModifyEvent e) {
                  AccountCreator.this.lblError.setText("");
               }
            });
            GridData gd_txtUnterkonto = new GridData(16777216, 128, true, false, 1, 1);
            gd_txtUnterkonto.minimumWidth = 350;
            this.txtUnterkonto.setLayoutData(gd_txtUnterkonto);
            this.toCheckGetSetUnterkontoTxt = true;
         } else {
            this.cmbUnterkonto = new Combo(comData, 16777224);
            this.cmbUnterkonto.setItems(new String[]{"Kontoart Nr 1", "Kontoart Nr 2"});
            this.cmbUnterkonto.addSelectionListener(new SelectionAdapter() {
               @Override
               public void widgetSelected(SelectionEvent e) {
                  AccountCreator.this.lblError.setText("");
               }
            });
            String[] unterkontoArray = subAccountList.toArray(new String[0]);
            if (unterkontoArray != null) {
               this.cmbUnterkonto.setItems(unterkontoArray);
            }

            if (subAccountList.size() == 1) {
               this.cmbUnterkonto.select(0);
            }

            GridData gd_cmbUnterkonto = new GridData(16777216, 16777216, true, false, 1, 1);
            gd_cmbUnterkonto.minimumWidth = 325;
            this.cmbUnterkonto.setLayoutData(gd_cmbUnterkonto);
            this.toCheckGetSetUnterkontoCmb = true;
         }

         if (isNeedSubAccountNr && !isNeedCreditcardNr && !StringCharUtils.isNullOrEmptyOrNothing(infoSubAccount)) {
            StyledText lblInfoSubAccount = new StyledText(comData, 64);
            lblInfoSubAccount.setBackground(SWTResourceManager.getThemeBackground());
            GridData gd_lblInfoSubAccount = new GridData(16777216, 16777216, false, false, 1, 1);
            gd_lblInfoSubAccount.widthHint = 350;
            gd_lblInfoSubAccount.minimumWidth = 350;
            lblInfoSubAccount.setLayoutData(gd_lblInfoSubAccount);
            lblInfoSubAccount.setText(infoSubAccount);
            lblInfoSubAccount.setEditable(false);
            lblInfoSubAccount.setEnabled(false);
            lblInfoSubAccount.setForeground(SWTResourceManager.getThemeForeground());
            final String labelLink = StringCharUtils.extractUrl(infoSubAccount);
            if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
               Logger.info("Found URL in lblInfoSubAccount (set Label to Link): " + labelLink);
               lblInfoSubAccount.setEnabled(true);
               StyleRange styleRange = new StyleRange();
               styleRange.start = infoSubAccount.indexOf(labelLink);
               styleRange.length = labelLink.length();
               styleRange.fontStyle = 1;
               // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Hellblau
               styleRange.foreground = display.getSystemColor(SWT.COLOR_LINK_FOREGROUND);
               lblInfoSubAccount.setStyleRange(styleRange);
               lblInfoSubAccount.setCursor(SWTResourceManager.getCursor(21));
               lblInfoSubAccount.addMouseListener(new MouseAdapter() {
                  @Override
                  public void mouseDown(MouseEvent e) {
                     try {
                        BrowseURL.browse(new URI(labelLink));
                     } catch (Exception ex) {
                        Logger.error("Open URI for Link-Event of lblInfoSubAccount failed: ", ex);
                     }
                  }
               });
                linkTastatur(lblInfoSubAccount, labelLink); // Fork 1.0.28: auch per Tastatur
            }
         }

         new Label(comData, 0);
      }

      this.extraAttributes = null;

      try {
         Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("EXTRAATTRIBUTES_LIST");
         fieldDeclaration.setAccessible(true);
         this.extraAttributes = (ArrayList<String>)fieldDeclaration.get(new ArrayList());
      } catch (Exception error) {
         Logger.error("'EXTRAATTRIBUTES_LIST' konnte nicht gelesen werden; Fehlermeldung:", error);
      }

      if (this.extraAttributes != null && this.extraAttributes.size() > 0) {
         Logger.debug("extraAttributes vorhanden: " + this.extraAttributes.size());
         Label[] lblExtraAttributes = new Label[this.extraAttributes.size()];
         this.cbxExtraAttributes = new Button[this.extraAttributes.size()];
         this.txtExtraAttributes = new Text[this.extraAttributes.size()];
         new Label(comData, 0);
         new Label(comData, 0);
         Label lblExtraAttributesArea = new Label(comData, 0);
         lblExtraAttributesArea.setBackground(SWTResourceManager.getThemeBackground());
         lblExtraAttributesArea.setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
         lblExtraAttributesArea.setText("zusätzliche Angaben");
         lblExtraAttributesArea.setForeground(SWTResourceManager.getThemeForeground());
         lblExtraAttributesArea.setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
         Label extraSeparator = new Label(comData, 258);
         GridData extraPlatz = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
         extraPlatz.widthHint = 500;
         extraPlatz.heightHint = 2;
         extraSeparator.setLayoutData(extraPlatz); // Fork 1.0.28
         GridData gd_ExtraSeparator = new GridData(16777216, 16777216, true, false, 1, 1);
         gd_ExtraSeparator.minimumWidth = 500;
         extraSeparator.setLayoutData(gd_ExtraSeparator);
         String infoExtraAttributes = null;

         try {
            Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("EXTRAATTRIBUTES_NOTE");
            fieldDeclaration.setAccessible(true);
            infoExtraAttributes = (String)fieldDeclaration.get(new String());
         } catch (Exception error) {
            Logger.error("Hilfetext 'EXTRAATTRIBUTES_NOTE' konnte nicht gelesen werden; Fehlermeldung:", error);
         }

         if (!StringCharUtils.isNullOrEmptyOrNothing(infoExtraAttributes)) {
            StyledText lblInfoExtraAtt = new StyledText(comData, 64);
            lblInfoExtraAtt.setBackground(SWTResourceManager.getThemeBackground());
            GridData gd_lblInfoExtraAtt = new GridData(16777216, 16777216, false, false, 1, 1);
            gd_lblInfoExtraAtt.widthHint = 500;
            gd_lblInfoExtraAtt.minimumWidth = 500;
            lblInfoExtraAtt.setLayoutData(gd_lblInfoExtraAtt);
            lblInfoExtraAtt.setText(infoExtraAttributes);
            lblInfoExtraAtt.setEditable(false);
            lblInfoExtraAtt.setEnabled(false);
            lblInfoExtraAtt.setForeground(SWTResourceManager.getThemeForeground());
            final String labelLink = StringCharUtils.extractUrl(infoExtraAttributes);
            if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
               Logger.debug("Found URL in lblInfoExtraAtt (set Label to Link): " + labelLink);
               lblInfoExtraAtt.setEnabled(true);
               StyleRange styleRange = new StyleRange();
               styleRange.start = infoExtraAttributes.indexOf(labelLink);
               styleRange.length = labelLink.length();
               styleRange.fontStyle = 1;
               // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Hellblau
               styleRange.foreground = display.getSystemColor(SWT.COLOR_LINK_FOREGROUND);
               lblInfoExtraAtt.setStyleRange(styleRange);
               lblInfoExtraAtt.setCursor(SWTResourceManager.getCursor(21));
               lblInfoExtraAtt.addMouseListener(new MouseAdapter() {
                  @Override
                  public void mouseDown(MouseEvent e) {
                     try {
                        BrowseURL.browse(new URI(labelLink));
                     } catch (Exception ex) {
                        Logger.error("Open URI for Link-Event of lblInfoExtraAtt failed: ", ex);
                     }
                  }
               });
                linkTastatur(lblInfoExtraAtt, labelLink); // Fork 1.0.28: auch per Tastatur
            }
         }

         for (int extra = 0; extra < this.extraAttributes.size(); extra++) {
            new Label(comData, 0);
            if (this.extraAttributes.get(extra).contains("(true/false)")) {
               final int extranr = extra;
               final int extraPixel = hidpiWin;
               this.cbxExtraAttributes[extra] = new Button(comData, 32);
               this.cbxExtraAttributes[extra].setBackground(SWTResourceManager.getThemeBackground());
               this.cbxExtraAttributes[extra].setForeground(SWTResourceManager.getThemeForeground());
               this.cbxExtraAttributes[extra].setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
               this.cbxExtraAttributes[extra].setText(this.extraAttributes.get(extra).replace("(true/false)", "").trim());
               this.cbxExtraAttributes[extra].setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
               if (System.getProperty("os.name").contains("Win")) {
                  this.cbxExtraAttributes[extra].addPaintListener(new PaintListener() {
                     @Override
                     public void paintControl(PaintEvent e) {
                        e.gc.setForeground(e.gc.getDevice().getSystemColor(1));
                        e.gc.drawText(AccountCreator.this.extraAttributes.get(extranr).replace("(true/false)", "").trim(), 17 + extraPixel, 0, 1073741832);
                     }
                  });
               }
            } else {
               lblExtraAttributes[extra] = new Label(comData, 0);
               lblExtraAttributes[extra].setBackground(SWTResourceManager.getThemeBackground());
               lblExtraAttributes[extra].setForeground(SWTResourceManager.getThemeForeground());
               lblExtraAttributes[extra].setLayoutData(new GridData(16777216, 16777216, false, false, 1, 1));
               lblExtraAttributes[extra].setText(this.extraAttributes.get(extra).replace(" (true/false)", ""));
               lblExtraAttributes[extra].setFont(SWTResourceManager.getFont(labelFont, labelTextSize, 0));
               this.txtExtraAttributes[extra] = new Text(comData, 16777216);
               this.txtExtraAttributes[extra].setFont(SWTResourceManager.getFont(fieldFont, fieldTextSize, 0));
               GridData gd_ExtraAttribute = new GridData(16777216, 16777216, true, false, 1, 1);
               gd_ExtraAttribute.minimumWidth = 350;
               this.txtExtraAttributes[extra].setLayoutData(gd_ExtraAttribute);
            }
         }

         new Label(comData, 0);
      }

      // Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Grau/Weiß
      Label footerSeparator = new Label(this.shell, 258);
      footerSeparator.setBackground(SWTResourceManager.getThemeBackground());
      footerSeparator.setForeground(SWTResourceManager.getThemeBackground());
      GridData fussTrennPlatz = new GridData(SWT.FILL, SWT.CENTER, true, false);
      fussTrennPlatz.heightHint = 2;
      footerSeparator.setLayoutData(fussTrennPlatz);
      Composite footer = new Composite(this.shell, 0);
      footer.setBackground(SWTResourceManager.getThemeBackground());
      footer.setLayout(new GridLayout(3, false)); // Fork 1.0.28: Zurueck / Fehler / Anlegen in einer Layout-Zeile
      footer.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false));
      final Button btnBack = new Button(footer, 8388608);
      GridData zurueckPlatz = new GridData(SWT.BEGINNING, SWT.CENTER, false, false);
      zurueckPlatz.widthHint = 150;
      btnBack.setLayoutData(zurueckPlatz);
      btnBack.setEnabled(true);
      btnBack.setCursor(SWTResourceManager.getCursor(21));
      btnBack.setForeground(SWTResourceManager.getThemeForeground());
      btnBack.setBackground(SWTResourceManager.getThemeBackground());
      btnBack.setImage(SWTUtil.getImage("go-previous.png"));
      btnBack.addMouseTrackListener(new MouseTrackAdapter() {
         @Override
         public void mouseEnter(MouseEvent e) {
            btnBack.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
         }

         @Override
         public void mouseExit(MouseEvent e) {
            btnBack.setBackground(SWTResourceManager.getThemeBackground());
         }
      });
      btnBack.addListener(SWT.Selection, ereignis -> { // Fork 1.0.28: Selection statt mouseDown
            try {
               SWTUtil.disposeChildren(AccountCreator.this.shell);
               AccountCreator.this.shell.close();
               AccountCreator.this.shell.dispose();
            } catch (Exception error) {
               Logger.error("Closing the createAccount-Shell failed:\n", error);
            }

            Display.getDefault().asyncExec(() -> {
               AccountAssistantWizard accountWizardDialog = new AccountAssistantWizard(GUI.getShell(), 32768);

               try {
                  accountWizardDialog.open();
               } catch (OperationCanceledException oce) {
                  Logger.info(oce.getMessage());
                  return;
               } catch (Exception er) {
                  Logger.error("error while opening AccountAssistantWizard dialog", er);
               }
            });
      });
      btnBack.addTraverseListener(new TraverseListener() {
         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 4) {
               event.doit = false;

               try {
                  SWTUtil.disposeChildren(AccountCreator.this.shell);
                  AccountCreator.this.shell.close();
                  AccountCreator.this.shell.dispose();
               } catch (Exception error) {
                  Logger.error("Closing the createAccount-Shell failed:\n", error);
               }

               Display.getDefault().asyncExec(() -> {
                  AccountAssistantWizard accountWizardDialog = new AccountAssistantWizard(GUI.getShell(), 32768);

                  try {
                     accountWizardDialog.open();
                  } catch (OperationCanceledException oce) {
                     Logger.info(oce.getMessage());
                     return;
                  } catch (Exception er) {
                     Logger.error("error while opening AccountAssistantWizard dialog", er);
                  }
               });
            }
         }
      });
      btnBack.addListener(26, e ->
         btnBack.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_HIGHLIGHT_SHADOW)));
      btnBack.addListener(27, e ->
         btnBack.setBackground(SWTResourceManager.getThemeBackground()));
      btnBack.setText("Zurück"); // Fork 1.0.28: einheitliche Schreibweise
      this.lblError = new Label(footer, 16777280);
      this.lblError.setFont(SWTResourceManager.getFont(display.getSystemFont().getFontData()[0].getName(), errorFontSize, 1));
      // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Dunkelrot
      this.lblError.setForeground(SWTResourceManager.getThemeForeground());
      this.lblError.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false));
      final Button btnCreateAccount = new Button(footer, 8388608);
      GridData anlegenPlatz = new GridData(SWT.END, SWT.CENTER, false, false);
      anlegenPlatz.widthHint = 150;
      btnCreateAccount.setLayoutData(anlegenPlatz);
      btnCreateAccount.setEnabled(true);
      btnCreateAccount.setImage(SWTUtil.getImage("ok.png"));
      btnCreateAccount.setForeground(SWTResourceManager.getThemeForeground());
      btnCreateAccount.setBackground(SWTResourceManager.getThemeBackground());
      btnCreateAccount.setCursor(SWTResourceManager.getCursor(21));
      btnCreateAccount.addListener(SWT.Selection, ereignis -> AccountCreator.this.createHibiscusAccount()); // Fork 1.0.28: Selection statt mouseDown
      btnCreateAccount.addTraverseListener(new TraverseListener() {
         @Override
         public void keyTraversed(TraverseEvent event) {
            if (event.detail == 4) {
               event.doit = false;
               AccountCreator.this.createHibiscusAccount();
            }
         }
      });
      btnCreateAccount.addListener(26, e ->
         btnCreateAccount.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_HIGHLIGHT_SHADOW)));
      btnCreateAccount.addListener(27, e ->
         btnCreateAccount.setBackground(SWTResourceManager.getThemeBackground()));
      btnCreateAccount.addMouseTrackListener(new MouseTrackAdapter() {
         @Override
         public void mouseEnter(MouseEvent e) {
            btnCreateAccount.setBackground(SWTResourceManager.getColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
         }

         @Override
         public void mouseExit(MouseEvent e) {
            btnCreateAccount.setBackground(SWTResourceManager.getThemeBackground());
         }
      });
      btnCreateAccount.setText("Konto anlegen"); // Fork 1.0.28: ohne Auslassungspunkte
      if (this.txtBLZ != null) {
         this.txtBLZ.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(ModifyEvent e) {
               AccountCreator.this.lblError.setText("");
            }
         });
      }

      if (this.txtKontonummer != null) {
         this.txtKontonummer.addModifyListener(new ModifyListener() {
            @Override
            public void modifyText(ModifyEvent e) {
               AccountCreator.this.lblError.setText("");
            }
         });
      }

      comData.pack();
      int comDataWithAfterCreate = comData.getBounds().width;
      Logger.debug("comData With after pack: " + comDataWithAfterCreate);
      int widthShell = comDataWithAfterCreate + 150;
      if (widthShell < 600) {
         widthShell = 600;
      }

      Logger.debug("widthShell: " + widthShell);
      this.shell.setSize(widthShell, 680);
      this.shell.setMinimumSize(600, 680);
      Rectangle shellBounds = this.shell.getBounds(); // Fork 1.0.28: nur noch zentrieren, Positionen kommen vom Layout
      this.shell.setLocation(bounds.x + (bounds.width - shellBounds.width) / 2, bounds.y + (bounds.height - shellBounds.height) / 2);
      scrolledComposite.setContent(comData);
      scrolledComposite.setMinSize(comData.computeSize(-1, -1));
      scrolledComposite.setFocus();
   }

   /** Fork 1.0.28: Link-Label per Enter/Leertaste öffnen (Maus bleibt wie bisher). */
   private static void linkTastatur(org.eclipse.swt.widgets.Control ziel, String link) {
      ziel.addTraverseListener(event -> {
         if (event.detail == 4) {
            event.doit = false;
            try {
               BrowseURL.browse(new URI(link));
            } catch (Exception ex) {
               Logger.error("Open URI for Link-Event failed: ", ex);
            }
         }
      });
   }

   /** Fork 1.0.24: Angabe, die nur einzelne Institute in InstitutOptions haben, sonst {@code null}. */
   private static Object freiwilligeAngabe(String feld) {
      try {
         return INSTITUTE_OPTIONS.getField(feld).get(null);
      } catch (ReflectiveOperationException nichtVorhanden) {
         return null;
      }
   }

   /** Fork 1.0.27: füllt die leere Kontonummer einmalig aus der eingegebenen IBAN. Nicht bei Kreditkarte und Depot, sie haben eigene Nummern. */
   private void schlageKontonummerVor() {
      if (ACCOUNT_ART_IDENT != 1
         || this.kontonummerVorgeschlagen
         || this.txtKontonummer == null
         || !this.txtKontonummer.getText().isBlank()) {
         return;
      }

      Object blz = freiwilligeAngabe("BLZ"); // einzelne BLZ oder Liste (Santander)
      String vorschlag = IbanTeile.kontonummerVorschlag(
         this.txtIBAN.getText(), blz instanceof Collection<?> liste ? liste : Collections.singleton(blz)
      );
      if (vorschlag != null) {
         this.kontonummerVorgeschlagen = true;
         this.txtKontonummer.setText(vorschlag);
      }
   }

   private void createHibiscusAccount() {
      String toSetIBANvalue = "";
      String toSetBICvalue = "";
      String toSetBLZvalue = "";
      String toSetKontonummerValue = "";
      String toSetKundennummerValue = "";
      String toSetUnterkontoValue = "";
      boolean isGerIBAN = false;

      try {
         if (this.toCheckGetSetIBAN) {
            String txtIBANvalue = this.txtIBAN.getText().replaceAll("\\s+", "");
            if (!StringCharUtils.isNullOrEmptyOrNothing(txtIBANvalue) && !txtIBANvalue.contains("optional")) {
               // Fork 1.0.9: IBANCheckDigit aus commons-validator (203 kB) durch NummernPruefung ersetzt
               boolean ibanIsValid = NummernPruefung.istGueltigeIban(txtIBANvalue);
               if (!ibanIsValid) {
                  this.txtIBAN.setFocus();
                  throw new Exception("Geben Sie bitte eine gültige IBAN an oder leeren Sie das Eingabefeld");
               }

               toSetIBANvalue = txtIBANvalue;
               // Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
               Iban extra = null;

               try {
                  extra = Iban.of(txtIBANvalue);
               } catch (InvalidIbanException error) {
                  Logger.info("keine verwertbare IBAN: " + error.getMessage());
               }

               if (extra != null) {
                  if (IbanTeile.hatBankUndKonto(extra)) {
                     isGerIBAN = true;
                  }
               }
            }
         }

         if (this.toCheckGetSetBICtxt) {
            toSetBICvalue = this.txtBIC;
         }

         if (this.toCheckGetSetBLZtxt) {
            toSetBLZvalue = this.txtBLZ.getText().trim();
         }

         if (this.toCheckGetSetBLZcmb) {
            if (this.cmbBLZ.getSelectionIndex() == -1) {
               throw new Exception("Sie müssen eine BLZ aus der Liste selektieren");
            }

            toSetBLZvalue = this.cmbBLZ.getItem(this.cmbBLZ.getSelectionIndex()).substring(0, 8);
         }

         if (isGerIBAN && !toSetIBANvalue.contains(toSetBLZvalue) && toSetIBANvalue.startsWith("DE")) {
            this.txtIBAN.setFocus();
            throw new Exception("Angebene BLZ und IBAN passen nicht zusammen");
         }

         if (this.toCheckGetSetKontoNRtxt) {
            int kontonrlaeng = this.txtKontonummer.getText().length();
            if (kontonrlaeng > 10) {
               kontonrlaeng = 10;
            }

            String txtKontoNRvalue = this.txtKontonummer.getText().replaceAll("\\s+", "").substring(0, kontonrlaeng);
            Logger.trace("Now convert and set Kontonummer: " + txtKontoNRvalue);
            if (txtKontoNRvalue.length() > 10) {
               Logger.trace("length of this string is: " + txtKontoNRvalue.length());
               throw new Exception("Die angegebene Kontonummer ist zu lang");
            }

            // Fork 1.0.9: LongValidator aus commons-validator (203 kB) durch NummernPruefung ersetzt
            boolean kontonummerIsValid = NummernPruefung.istGueltigeZahl(txtKontoNRvalue);
            if (!kontonummerIsValid) {
               this.txtKontonummer.setFocus();
               throw new Exception("Geben Sie bitte eine gültige Kontonummer an");
            }

            toSetKontonummerValue = new DecimalFormat("0000000000").format(Long.parseLong(txtKontoNRvalue));
         }

         if (this.toCheckGetSetKontoNRcmb) {
            if (this.cmbKontonummer.getSelectionIndex() == -1) {
               throw new Exception("Sie müssen eine Kontonummer aus der Liste selektieren");
            }

            toSetKontonummerValue = this.cmbKontonummer.getItem(this.cmbKontonummer.getSelectionIndex()).substring(0, 10);
         }

         if (isGerIBAN && !toSetIBANvalue.contains(toSetKontonummerValue) && toSetIBANvalue.startsWith("DE")) {
            this.txtIBAN.setFocus();
            throw new Exception("Angebene Kontonummer und IBAN passen nicht zusammen");
         }

         if (this.toCheckGetSetCreditcardNr) {
            String txtCreditcardNrvalue = this.txtKreditkartennummer.getText().replaceAll("\\s+", "");
            // Fork 1.0.9: CreditCardValidator aus commons-validator (203 kB) durch NummernPruefung ersetzt
            boolean creditcardIsValid = NummernPruefung.istGueltigeKreditkartennummer(txtCreditcardNrvalue);
            if (!creditcardIsValid) {
               Logger.warn("Kreditkartennummer konnte nicht validiert werden! Checke auf richtige Nummer ...");
               if ((txtCreditcardNrvalue.length() < 14 || txtCreditcardNrvalue.length() > 16)
                  && (
                     txtCreditcardNrvalue.length() != 17
                        || !txtCreditcardNrvalue.endsWith("-1") && !txtCreditcardNrvalue.endsWith("-2") && !txtCreditcardNrvalue.endsWith("-3")
                  )) {
                  if (txtCreditcardNrvalue.length() < 14) {
                     throw new Exception("Die angegebene Kreditkartennummer ist zu kurz");
                  }

                  if (txtCreditcardNrvalue.length() > 17
                     && (txtCreditcardNrvalue.endsWith("-1") || txtCreditcardNrvalue.endsWith("-2") || txtCreditcardNrvalue.endsWith("-3"))) {
                     throw new Exception("Die angegebene Kreditkartennummer\n(ohne -X) ist zu lang");
                  }

                  if (txtCreditcardNrvalue.length() > 16) {
                     throw new Exception("Die angegebene Kreditkartennummer ist zu lang");
                  }
               } else {
                  // Fork 1.0.9: LongValidator aus commons-validator (203 kB) durch NummernPruefung ersetzt
                  if (txtCreditcardNrvalue.contains("********")) {
                     boolean part1check = NummernPruefung.istGueltigeZahl(txtCreditcardNrvalue.substring(0, 4));
                     boolean part2check = NummernPruefung.istGueltigeZahl(txtCreditcardNrvalue.substring(12));
                     if (part1check && part2check) {
                        creditcardIsValid = true;
                     } else {
                        creditcardIsValid = false;
                     }
                  } else if (txtCreditcardNrvalue.length() == 17) {
                     creditcardIsValid = NummernPruefung.istGueltigeZahl(txtCreditcardNrvalue.substring(0, 15));
                  } else {
                     creditcardIsValid = NummernPruefung.istGueltigeZahl(txtCreditcardNrvalue);
                  }
               }
            }

            if (!creditcardIsValid) {
               this.txtKreditkartennummer.setFocus();
               throw new Exception("Geben Sie bitte eine gültige Kreditkartennummer an");
            }

            if (!this.toCheckGetSetUsername) {
               toSetKundennummerValue = txtCreditcardNrvalue;
            } else {
               toSetUnterkontoValue = txtCreditcardNrvalue;
            }
         }

         if (this.toCheckGetSetUsername) {
            if (StringCharUtils.isNullOrEmptyOrNothing(this.txtAnmeldekennung.getText())) {
               this.txtAnmeldekennung.setFocus();
               throw new Exception("Geben Sie bitte eine gültige Anmeldekennung (Benutzername) an");
            }

            toSetKundennummerValue = this.txtAnmeldekennung.getText();
         }

         if (this.toCheckGetSetUnterkontoTxt) {
            if (StringCharUtils.isNullOrEmptyOrNothing(this.txtUnterkonto.getText())) {
               this.txtUnterkonto.setFocus();
               throw new Exception("Geben Sie bitte ein gültiges Unterkonto an");
            }

            toSetUnterkontoValue = this.txtUnterkonto.getText();
         }

         if (this.toCheckGetSetUnterkontoCmb) {
            if (this.cmbUnterkonto.getSelectionIndex() == -1) {
               throw new Exception("Sie müssen ein Unterkonto aus der Liste selektieren");
            }

            toSetUnterkontoValue = this.cmbUnterkonto.getItem(this.cmbUnterkonto.getSelectionIndex()).replace("konto", "");
         }
      } catch (Exception error1) {
         Logger.error("Angegebene Daten im Kontoanlage-Assistenten fehlerhaft: ", error1);
         this.lblError.setText(error1.getMessage());
         return;
      }

      Konto konto = null;

      try {
         HBCIDBServiceImpl hibiscus_db = (HBCIDBServiceImpl)Application.getServiceFactory().lookup(Class.forName("de.willuhn.jameica.hbci.HBCI"), "database");
         konto = (Konto)hibiscus_db.createObject((Class<? extends DBObject>) Class.forName("de.willuhn.jameica.hbci.rmi.Konto"), null);
      } catch (Exception error) {
         Logger.error("Fehler: Datenbank-Objekt konnte nicht erzeugt werden!", error);
         this.lblError.setText("Fehler: Datenbank-Objekt konnte nicht erzeugt werden!");
         return;
      }

      try {
         String bankName = null;

         try {
            Field fieldDeclaration = INSTITUTE_OPTIONS.getDeclaredField("SHORT_NAME");
            fieldDeclaration.setAccessible(true);
            bankName = ((String)fieldDeclaration.get(new String())).replace("&&", "&");
         } catch (Exception error) {
            Logger.error("'SHORT_NAME' konnte nicht gelesen werden; Fehlermeldung:", error);
         }

         String accountArt = null;
         if (!StringCharUtils.isNullOrEmptyOrNothing(toSetUnterkontoValue) && ACCOUNT_ART_IDENT != 2 && !this.lblHeader.getText().contains("Kreditkarte")) {
            accountArt = toSetUnterkontoValue;
         } else {
            accountArt = this.lblHeader
               .getText()
               .replace("Neues ", "")
               .replace("Neue ", "")
               .replace("konto", "")
               .replace("Konto", "")
               .replace("karten", "karte")
               .replace("-", "");
         }

         konto.setBezeichnung(bankName + " - " + accountArt);
         konto.setKommentar("non-HBCI Konto");
         konto.setName("Ihr voller Name");
         konto.setIban(toSetIBANvalue);
         konto.setBic(toSetBICvalue);
         konto.setBLZ(new DecimalFormat("00000000").format(Long.parseLong(toSetBLZvalue)));
         konto.setKontonummer(new DecimalFormat("0000000000").format(Long.parseLong(toSetKontonummerValue)));
         konto.setKundennummer(toSetKundennummerValue);
         konto.setUnterkonto(toSetUnterkontoValue);
         if (this.lblHeader.getText().contains("Kreditkarte") || this.lblHeader.getText().contains("Bezahlkarte")) {
            konto.setAccountType(50);
         } else if (this.lblHeader.getText().contains("Depot")) { // Fork 1.0.24: Trade Republic
            konto.setAccountType(30);
         } else if (this.lblHeader.getText().contains("Tagesgeld")) {
            konto.setAccountType(10);
         } else if (this.lblHeader.getText().contains("Giro") || this.lblHeader.getText().contains("SEPA")) {
            konto.setAccountType(1);
         } else if (!this.lblHeader.getText().contains("Spar")
            && !this.lblHeader.getText().contains("Privat")
            && !this.lblHeader.getText().contains("B2B")
            && !this.lblHeader.getText().contains("Online")) {
            konto.setAccountType(90);
         } else if (toSetUnterkontoValue.contains("Festgeld")) {
            konto.setAccountType(20);
         } else if (toSetUnterkontoValue.contains("Tagesgeld")) {
            konto.setAccountType(10);
         } else if (toSetUnterkontoValue.contains("Kreditkarte")) {
            konto.setAccountType(50);
         } else {
            konto.setAccountType(90);
         }

         konto.setBackendClass("de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend");
         konto.store();
         if (this.extraAttributes != null && this.extraAttributes.size() > 0) {
            Logger.debug("extraAttributes als Meta-Daten im Konto speichern");

            for (int extra = 0; extra < this.extraAttributes.size(); extra++) {
               if (this.extraAttributes.get(extra).contains("(true/false)")) {
                  Logger.debug("Zusatz-Checkbox is selected: " + this.cbxExtraAttributes[extra].getSelection());
                  konto.setMeta(this.extraAttributes.get(extra), String.valueOf(this.cbxExtraAttributes[extra].getSelection()));
               } else if (!StringCharUtils.isNullOrEmptyOrNothing(this.txtExtraAttributes[extra].getText())
                  && !this.txtExtraAttributes[extra].getText().equals("optional")) {
                  konto.setMeta(this.extraAttributes.get(extra), this.txtExtraAttributes[extra].getText());
               }
            }
         }
      } catch (Exception error) {
         Logger.error("Fehler: Konto konnte nicht erzeugt werden!", error);
         this.lblError.setText("Fehler beim Anlegen des Kontos [" + error.getMessage() + "]");
         return;
      }

      try {
         Application.getCallback()
            .notifyUser(
               "OK - Das neue Konto wurde erfolgreich angelegt\n\nIn der Konto-Detailansicht können Sie nach belieben die Bezeichnung des Kontos und den Namen des Kontoinhabers ändern"
            );
      } catch (Exception error) {
         Logger.error("Succes Message for User failed:\n", error);
      }

      try {
         SWTUtil.disposeChildren(this.shell);
         this.shell.close();
         this.shell.dispose();
      } catch (Exception error) {
         Logger.error("Closing the createAccount-Shell failed:\n", error);
      }
   }
}
