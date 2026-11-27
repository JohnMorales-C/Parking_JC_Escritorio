package com.example.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Revisión de la ventana integrada: consultas de arranque, sin acciones de escritura. */
public class NavegacionSmokeTest {
    static MainView frame;
    static Component buscar(Container root, String nombre) {
        for (Component c : root.getComponents()) {
            if (nombre.equals(c.getName())) return c;
            if (c instanceof Container hijo) {
                Component encontrado = buscar(hijo, nombre);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
    static void exigir(boolean resultado, String mensaje) { if (!resultado) throw new AssertionError(mensaje); }
    static void paso(Runnable r) throws Exception {
        SwingUtilities.invokeAndWait(r);
        SwingUtilities.invokeAndWait(() -> frame.validate());
        SwingUtilities.invokeAndWait(() -> {});
    }
    static void etiquetas(Container panel) {
        for (Component c : panel.getComponents()) {
            if (!c.isVisible()) continue;
            if (c instanceof AbstractButton b && b.getName() != null && b.getName().startsWith("nav-")) {
                Insets margen = b.getInsets();
                int texto = b.getFontMetrics(b.getFont()).stringWidth(b.getText());
                exigir(b.getWidth() >= texto + margen.left + margen.right, "Texto de menú recortado: " + b.getText());
                exigir(b.getHeight() >= b.getFontMetrics(b.getFont()).getHeight() + margen.top + margen.bottom,
                        "Altura de menú insuficiente");
            }
            if (c instanceof Container hijo) etiquetas(hijo);
        }
    }
    static void focoVisible(Component componente) {
        for (Container c = componente.getParent(); c != null; c = c.getParent()) {
            if (c instanceof JViewport viewport) {
                Rectangle rect = SwingUtilities.convertRectangle(componente.getParent(), componente.getBounds(), viewport.getView());
                exigir(viewport.getViewRect().contains(rect.getCenterX(), rect.getCenterY()),
                        "Centro del control enfocado oculto: " + rect + " / " + viewport.getViewRect());
            }
        }
    }
    public static void main(String[] args) throws Exception {
        com.example.IntegracionDB.iniciarSesionPruebas();
        Robot robot = new Robot();
        robot.setAutoDelay(100);
        try {
            paso(() -> { TemaVisual.instalar(); frame = new MainView(); frame.setVisible(true); frame.toFront(); });
            for (int[] size : new int[][]{{1100,740},{900,600}}) {
                paso(() -> frame.setSize(size[0],size[1]));
                for (String seccion : new String[]{"INICIO","INGRESOS","CLIENTES","VEHICULOS","TARIFAS","ESPACIOS","USUARIOS","METODOS_PAGO","INCIDENTES"}) {
                    paso(() -> ((AbstractButton)buscar(frame,"nav-"+seccion)).doClick());
                    paso(() -> {
                        exigir(((AbstractButton)buscar(frame,"nav-"+seccion)).isSelected(),"Selección incorrecta");
                        etiquetas(frame);
                    });
                }
            }
            paso(() -> { ((AbstractButton)buscar(frame,"nav-INICIO")).doClick(); buscar(frame,"nav-INICIO").requestFocusInWindow(); });
            robot.delay(250);
            robot.waitForIdle();
            exigir(KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow()==frame,
                    "La aplicación debe tener foco antes de enviar teclas");
            robot.keyPress(KeyEvent.VK_ALT); robot.keyPress(KeyEvent.VK_C);
            robot.keyRelease(KeyEvent.VK_C); robot.keyRelease(KeyEvent.VK_ALT); robot.delay(250); robot.waitForIdle();
            paso(() -> exigir(((AbstractButton)buscar(frame,"nav-CLIENTES")).isSelected(),"Alt+C no navega a Clientes"));
            Component anterior=KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            exigir(KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow()==frame,"Foco cambiado");
            robot.keyPress(KeyEvent.VK_TAB); robot.keyRelease(KeyEvent.VK_TAB); robot.delay(250); robot.waitForIdle();
            paso(() -> {
                Component foco=KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                exigir(foco!=null && foco!=anterior && SwingUtilities.getWindowAncestor(foco)==frame,"Tab no avanza dentro de la aplicación");
            });
            exigir(KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow()==frame,"Foco cambiado");
            robot.keyPress(KeyEvent.VK_SHIFT); robot.keyPress(KeyEvent.VK_TAB);
            robot.keyRelease(KeyEvent.VK_TAB); robot.keyRelease(KeyEvent.VK_SHIFT); robot.delay(250); robot.waitForIdle();
            paso(() -> exigir(KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner()==anterior,"Shift+Tab no vuelve"));
            paso(() -> ((AbstractButton)buscar(frame,"nav-TARIFAS")).doClick());
            final JTextArea[] descripcion = new JTextArea[1];
            paso(() -> {
                java.util.function.Consumer<Container> buscarArea = new java.util.function.Consumer<>() {
                    @Override public void accept(Container c) { for(Component hijo:c.getComponents()) {
                        if(hijo instanceof JTextArea a) descripcion[0]=a;
                        else if(hijo instanceof Container panel) accept(panel);
                    } }
                };
                buscarArea.accept(frame);
                exigir(descripcion[0]!=null,"Falta descripción");
                descripcion[0].requestFocusInWindow();
            });
            robot.waitForIdle();
            paso(() -> {
                exigir(descripcion[0].isFocusOwner(), "La descripción no recibió foco");
                focoVisible(descripcion[0]);
            });
            paso(() -> { ((AbstractButton)buscar(frame,"nav-INICIO")).doClick(); frame.setSize(1100,740); });
            robot.delay(250);
            robot.waitForIdle();
            paso(() -> {});
            paso(() -> {
                Component ingresos = buscar(frame,"inicio-INGRESOS");
                Component clientes = buscar(frame,"inicio-CLIENTES");
                Point a = SwingUtilities.convertPoint(ingresos, 0, 0, frame);
                Point b = SwingUtilities.convertPoint(clientes, 0, 0, frame);
                exigir(a.y == b.y && b.x > a.x, "Inicio no recupera dos columnas al ampliar");
            });
            paso(() -> {
                try {
                    Container c=frame.getContentPane(); BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=img.createGraphics(); c.printAll(g); g.dispose();
                    Path dir=Path.of("target/revision-final"); Files.createDirectories(dir);
                    ImageIO.write(img,"png",dir.resolve("inicio-"+System.getProperty("flatlaf.uiScale","default")+".png").toFile());
                } catch(Exception e) { throw new RuntimeException(e); }
            });
            System.out.println("OK: arranque integrado, nueve secciones, dos tamaños, etiquetas, Alt+C, Tab, Shift+Tab y foco visible. Base aislada; navegación sin escrituras.");
        } finally { SwingUtilities.invokeAndWait(() -> { for(Window w:Window.getWindows()) w.dispose(); }); }
    }
}
