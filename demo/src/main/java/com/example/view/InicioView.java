package com.example.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.function.Consumer;

/** Accesos de navegación: ningún botón ejecuta operaciones de escritura. */
public class InicioView extends JPanel implements Scrollable {
    private final JPanel accesos = new JPanel(new GridLayout(0, 2, 16, 16));

    InicioView(Consumer<MainView.Seccion> navegar,boolean administrador) {
        setLayout(new BorderLayout(0, 20));
        setBackground(TemaVisual.FONDO);
        setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        JPanel bienvenida = tarjeta(24);
        JLabel pregunta = new JLabel("¿Qué necesitas hacer hoy?");
        pregunta.setFont(pregunta.getFont().deriveFont(Font.BOLD, 20f));
        bienvenida.add(pregunta, BorderLayout.NORTH);
        JLabel ayuda = new JLabel("Abre una sección para comenzar.");
        ayuda.setForeground(new Color(0x526174));
        bienvenida.add(ayuda, BorderLayout.CENTER);
        JButton entrada = new JButton("Registrar entrada");
        entrada.setName("inicio-entrada");
        TemaVisual.accionPrincipal(entrada);
        entrada.addActionListener(e -> navegar.accept(MainView.Seccion.INGRESOS));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acciones.setOpaque(false);
        acciones.add(entrada);
        bienvenida.add(acciones, BorderLayout.SOUTH);
        add(bienvenida, BorderLayout.NORTH);
        accesos.setOpaque(false);
        accesos.add(crearAcceso("Ingresos y salidas", "Consulta los movimientos y registra salidas.", MainView.Seccion.INGRESOS, navegar));
        accesos.add(crearAcceso("Clientes", "Consulta y administra tus clientes.", MainView.Seccion.CLIENTES, navegar));
        accesos.add(crearAcceso("Vehículos", "Administra los vehículos registrados.", MainView.Seccion.VEHICULOS, navegar));
        accesos.add(crearAcceso("Incidentes", "Registra y consulta novedades de una visita.", MainView.Seccion.INCIDENTES, navegar));
        if(administrador) {
        accesos.add(crearAcceso("Tarifas", "Consulta los valores y registra tarifas.", MainView.Seccion.TARIFAS, navegar));
        accesos.add(crearAcceso("Espacios", "Administra espacios libres y mantenimiento.", MainView.Seccion.ESPACIOS, navegar));
        accesos.add(crearAcceso("Usuarios y roles", "Administra cuentas y permisos.", MainView.Seccion.USUARIOS, navegar));
        accesos.add(crearAcceso("Métodos de pago", "Configura las opciones para registrar cobros.", MainView.Seccion.METODOS_PAGO, navegar));
        }
        JPanel cuerpo = new JPanel(new BorderLayout());
        cuerpo.setOpaque(false);
        cuerpo.add(accesos, BorderLayout.NORTH);
        add(cuerpo, BorderLayout.CENTER);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                GridLayout layout = (GridLayout) accesos.getLayout();
                int columnas = getWidth() < 700 ? 1 : 2;
                if (layout.getColumns() != columnas) {
                    layout.setColumns(columnas);
                    accesos.invalidate();
                    revalidate();
                }
            }
        });
    }

    private JPanel tarjeta(int margen) {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD9E0E8)),
                BorderFactory.createEmptyBorder(margen, margen, margen, margen)));
        return panel;
    }

    private JPanel crearAcceso(String titulo, String detalle, MainView.Seccion destino,
                               Consumer<MainView.Seccion> navegar) {
        JPanel tarjeta = tarjeta(20);
        JLabel nombre = new JLabel(titulo);
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 18f));
        tarjeta.add(nombre, BorderLayout.NORTH);
        JLabel descripcion = new JLabel("<html>" + detalle + "</html>");
        descripcion.setForeground(new Color(0x526174));
        tarjeta.add(descripcion, BorderLayout.CENTER);
        JButton abrir = new JButton("Abrir " + titulo.toLowerCase(java.util.Locale.ROOT));
        abrir.setName("inicio-" + destino.name());
        abrir.addActionListener(e -> navegar.accept(destino));
        tarjeta.add(abrir, BorderLayout.SOUTH);
        return tarjeta;
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int orientacion, int direccion) { return 20; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int orientacion, int direccion) { return Math.max(20, r.height - 20); }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
