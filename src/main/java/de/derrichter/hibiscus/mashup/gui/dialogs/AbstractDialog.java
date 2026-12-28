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
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Customizing;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.swt.SWTException;
import org.eclipse.swt.events.ShellListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;

public abstract class AbstractDialog<T> {
   public static final int POSITION_MOUSE = 0;
   public static final int POSITION_CENTER = 1;
   public static final int MONITOR_PRIMARY = 0;
   public static final int MONITOR_CURRENT = 1;
   protected I18N i18n = Application.getI18n();
   private List<Listener> listeners = new ArrayList<>();
   private int pos = 1;
   private int height = -1;
   private int width = -1;
   private boolean resizable = false;
   private int monitor = 1;
   private Point cursor = null;
   private Shell shell;
   private Display display;
   private Composite parent;
   private Label imageLabel;
   private Image sideImage;
   private String titleText;
   private int closeState = 32;
   private Exception onEscapeException = null;

   public AbstractDialog(int position) {
      this(position, true);
   }

   public AbstractDialog(int position, boolean resizable) {
      this.pos = position;
      this.resizable = resizable;
   }

   protected boolean isModeless() {
      return false;
   }

   protected Shell createShell(Shell parent, int flags) {
      return new Shell(parent, flags);
   }

   private void init() {
      this.display = GUI.getDisplay();
      this.display.syncExec(new Runnable() {
         @Override
         public void run() {
            Shell rootShell = GUI.getShell();
            int modalType = 32768;
            if (rootShell.getData("systemshell") == null) {
               modalType = 65536;
            }

            if (AbstractDialog.this.isModeless()) {
               modalType = 0;
            }

            Logger.debug("modal type: " + (modalType == 65536 ? "application" : (modalType == 32768 ? "primary" : "modeless")));
            int flags = 2144 | modalType;
            if (AbstractDialog.this.resizable) {
               flags |= 16;
            }

            AbstractDialog.this.shell = AbstractDialog.this.createShell(rootShell, flags);
            AbstractDialog.this.shell.setLayout(SWTUtil.createGrid(1, false));
            AbstractDialog.this.shell.addListener(31, new Listener() {
               @Override
               public void handleEvent(Event e) {
                  if (e.detail == 2) {
                     e.doit = false;

                     try {
                        AbstractDialog.this.onEscape();
                     } catch (Exception ex) {
                        AbstractDialog.this.onEscapeException = ex;
                     }
                  }
               }
            });
            if (AbstractDialog.this.pos == 0) {
               AbstractDialog.this.cursor = AbstractDialog.this.display.getCursorLocation();
            }

            Composite c = new Composite(AbstractDialog.this.shell, 0);
            c.setLayoutData(new GridData(1808));
            c.setLayout(SWTUtil.createGrid(2, false));
            if (AbstractDialog.this.sideImage != null) {
               Composite cp = new Composite(c, 0);
               cp.setLayoutData(new GridData(2));
               GridLayout gl1 = new GridLayout();
               gl1.marginHeight = 8;
               gl1.marginWidth = 8;
               cp.setLayout(gl1);
               AbstractDialog.this.imageLabel = new Label(cp, 0);
               AbstractDialog.this.imageLabel.setLayoutData(new GridData(1808));
            }

            AbstractDialog.this.parent = new Composite(c, 0);
            GridLayout parentLayout = new GridLayout();
            parentLayout.marginHeight = 2;
            parentLayout.marginWidth = 2;
            AbstractDialog.this.parent.setLayout(parentLayout);
            AbstractDialog.this.parent.setLayoutData(new GridData(1808));
         }
      });
   }

   protected final void addShellListener(final ShellListener l) {
      this.display.syncExec(new Runnable() {
         @Override
         public void run() {
            AbstractDialog.this.shell.addShellListener(l);
         }
      });
   }

   protected final Display getDisplay() {
      return this.display;
   }

   protected final Shell getShell() {
      return this.shell;
   }

   public void addCloseListener(Listener l) {
      this.listeners.add(l);
   }

   public void setTitle(String title) {
      this.titleText = title == null ? "" : title;
      if (this.shell != null && !this.shell.isDisposed()) {
         GUI.getDisplay().syncExec(new Runnable() {
            @Override
            public void run() {
               AbstractDialog.this.shell.setText(AbstractDialog.this.titleText);
            }
         });
      }
   }

   public void setMonitor(int monitor) {
      this.monitor = monitor;
   }

   public final void setSize(int width, int height) {
      if (Customizing.SETTINGS.getBoolean("application.highdpi", true)) {
         if (width > 0) {
            this.width = width;
         }

         if (height > 0) {
            this.height = height;
         }
      } else {
         this.width = width;
         this.height = height;
      }
   }

   public final void setSideImage(Image image) {
      this.sideImage = image;
      if (this.imageLabel != null && !this.imageLabel.isDisposed()) {
         this.imageLabel.setImage(image);
      }
   }

   protected abstract void paint(Composite parent) throws Exception;

   protected abstract T getData() throws Exception;

   protected void onEscape() {
      throw new OperationCanceledException("dialog cancelled");
   }

   public final T open() throws Exception {
      try {
         this.closeState = 32;
         this.onEscapeException = null;
         this.init();
         this.display
            .syncExec(
               new Runnable() {
                  @Override
                  public void run() {
                     AbstractDialog.this.shell.setText(AbstractDialog.this.titleText == null ? "" : AbstractDialog.this.titleText);
                     if (AbstractDialog.this.sideImage != null
                        && !AbstractDialog.this.sideImage.isDisposed()
                        && AbstractDialog.this.imageLabel != null
                        && !AbstractDialog.this.imageLabel.isDisposed()) {
                        AbstractDialog.this.imageLabel.setImage(AbstractDialog.this.sideImage);
                     }

                     try {
                        AbstractDialog.this.paint(AbstractDialog.this.parent);
                     } catch (Throwable t) {
                        Logger.error("error while painting dialog", t);
                        throw new RuntimeException(t);
                     }

                     // Dark Mode: Palette auf alle Shells anwenden (wie in Jameica),
                     // damit neu geoeffnete Dialoge sofort in der aktuellen Palette sind.
                     GUI.applyThemeToShell();

                     if (AbstractDialog.this.height == -1 && AbstractDialog.this.width == -1) {
                        AbstractDialog.this.shell.pack();
                     } else {
                        Logger.debug("using custom dialog size: " + AbstractDialog.this.width + "x" + AbstractDialog.this.height);
                        AbstractDialog.this.shell.pack();
                        AbstractDialog.this.height = AbstractDialog.this.height == -1
                           ? AbstractDialog.this.shell.getBounds().height
                           : AbstractDialog.this.height;
                        AbstractDialog.this.width = AbstractDialog.this.width == -1 ? AbstractDialog.this.shell.getBounds().width : AbstractDialog.this.width;
                        AbstractDialog.this.shell.setSize(AbstractDialog.this.width, AbstractDialog.this.height);
                     }

                     Rectangle displayRect = null;
                     if (AbstractDialog.this.monitor == 1) {
                        displayRect = GUI.getShell().getMonitor().getBounds();
                     } else {
                        displayRect = AbstractDialog.this.display.getPrimaryMonitor().getBounds();
                     }

                     Rectangle shellRect = AbstractDialog.this.shell.getBounds();
                     int x = displayRect.x + (displayRect.width - shellRect.width) / 2;
                     int y = displayRect.y + (displayRect.height - shellRect.height) / 2;
                     Point size = AbstractDialog.this.shell.getSize();
                     if (AbstractDialog.this.pos == 0 && AbstractDialog.this.cursor != null) {
                        x = AbstractDialog.this.cursor.x - size.x / 2;
                        y = AbstractDialog.this.cursor.y - size.y / 2;
                     }

                     if (x + size.x > displayRect.x + displayRect.width) {
                        x = displayRect.x + displayRect.width - size.x - 4;
                     }

                     if (y + size.y > displayRect.y + displayRect.height) {
                        y = displayRect.y + displayRect.height - size.y - 4;
                     }

                     AbstractDialog.this.shell.setLocation(x, y);
                     AbstractDialog.this.shell.open();
                     AbstractDialog.this.shell.forceActive();

                     while (AbstractDialog.this.shell != null && !AbstractDialog.this.shell.isDisposed() && AbstractDialog.this.onEscapeException == null) {
                        if (!AbstractDialog.this.display.readAndDispatch()) {
                           AbstractDialog.this.display.sleep();
                        }
                     }
                  }
               }
            );
         if (this.onEscapeException != null) {
            throw this.onEscapeException;
         } else {
            return this.getData();
         }
      } catch (OperationCanceledException oce) {
         this.closeState = 256;
         throw oce;
      } catch (SWTException e) {
         Throwable t = e.getCause();
         if (t instanceof OperationCanceledException) {
            this.closeState = 256;
            throw (OperationCanceledException)t;
         } else {
            throw e;
         }
      } finally {
         this.close();
      }
   }

   public final void close() {
      if (this.shell != null && !this.shell.isDisposed()) {
         Logger.debug("closing dialog");
         GUI.getDisplay().syncExec(new Runnable() {
            @Override
            public void run() {
               try {
                  if (AbstractDialog.this.shell != null && !AbstractDialog.this.shell.isDisposed()) {
                     SWTUtil.disposeChildren(AbstractDialog.this.shell);
                     AbstractDialog.this.shell.dispose();
                     AbstractDialog.this.shell = null;
                     Logger.debug("dialog closed");
                  }
               } catch (Throwable t) {
                  Logger.error("error while closing dialog", t);
               }
            }
         });

         try {
            Logger.debug("notifying listeners");
            Event e = new Event();
            e.detail = this.closeState;
            if (e.detail != 256) {
               e.data = this.getData();
            }

            for (Listener l : this.listeners) {
               l.handleEvent(e);
            }
         } catch (Exception e) {
            Logger.error("error while notifying listeners", e);
         }
      }
   }
}
