package com.example.view;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Color;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.Container;

/** Tema compartido; solo configura presentación, nunca acciones ni datos. */
public final class TemaVisual {
    public static final Color FONDO = new Color(0xF4F6FA);
    public static final Color NAVEGACION = new Color(0x14243A);
    private static boolean seguimientoFocoInstalado;

    private TemaVisual() {
    }

    public static JPanel tarjeta() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD9E0E8)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));
        return panel;
    }

    public static javax.swing.table.DefaultTableModel modeloConsulta(String[] columnas, int filas) {
        return new javax.swing.table.DefaultTableModel(columnas, filas) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    public static JLabel titulo(String texto) {
        JLabel label = new JLabel(texto);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        return label;
    }

    public static JPanel campo(String texto, JComponent control) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setLabelFor(control);
        panel.add(etiqueta, BorderLayout.NORTH);
        if (control instanceof JTextField || control instanceof JComboBox<?> || control instanceof JSpinner) {
            JPanel contenedor = new JPanel(new BorderLayout());
            contenedor.setOpaque(false);
            contenedor.add(control, BorderLayout.NORTH);
            panel.add(contenedor, BorderLayout.CENTER);
        } else {
            panel.add(control, BorderLayout.CENTER);
        }
        return panel;
    }

    /** Debe ejecutarse antes de construir los componentes Swing. */
    public static void instalar() {
        FlatLaf.registerCustomDefaultsSource("com.example.theme");
        if (!FlatLightLaf.setup()) {
            // Swing conserva el tema anterior si no puede instalar FlatLaf.
            System.err.println("No se pudo aplicar el tema visual; se conserva el tema anterior.");
        }
        if (!seguimientoFocoInstalado) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner", e -> {
                if (e.getNewValue() instanceof JComponent control) {
                    Window ventana = SwingUtilities.getWindowAncestor(control);
                    if (ventana instanceof MainView || ventana instanceof SalidaView) {
                        SwingUtilities.invokeLater(() -> {
                            if (!control.isFocusOwner()) return;
                            // Un campo puede estar dentro de dos áreas desplazables
                            // (por ejemplo, la descripción de Tarifas y la página).
                            for (Container padre = control.getParent(); padre != null; padre = padre.getParent()) {
                                if (padre instanceof JViewport viewport && viewport.getView() instanceof JComponent vista) {
                                    Rectangle destino = SwingUtilities.convertRectangle(control,
                                            new Rectangle(0, 0, control.getWidth(), control.getHeight()), vista);
                                    destino.width = Math.min(destino.width, viewport.getExtentSize().width);
                                    destino.height = Math.min(destino.height, viewport.getExtentSize().height);
                                    vista.scrollRectToVisible(destino);
                                }
                            }
                        });
                    }
                }
            });
            seguimientoFocoInstalado = true;
        }
    }

    public static void accionPrincipal(JButton boton) {
        boton.putClientProperty("FlatLaf.styleClass", "primario");
    }

    public static void accionDestructiva(JButton boton) {
        boton.putClientProperty("FlatLaf.styleClass", "destructivo");
    }

    public static void botonNavegacion(AbstractButton boton) {
        boton.putClientProperty("FlatLaf.styleClass", "navegacion");
        boton.setFocusPainted(true);
    }
}
