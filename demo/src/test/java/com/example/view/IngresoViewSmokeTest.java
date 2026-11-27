package com.example.view;

import com.example.controller.IngresoController;
import com.example.model.Ingreso;
import com.example.model.Tarifa;
import com.example.model.MetodoPago;
import com.example.model.OpcionIngreso;
import com.example.service.CatalogoIngresoService;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import javax.imageio.ImageIO;

/** Prueba manual ejecutable con main: controlador simulado, sin conexión ni escrituras SQL. */
public class IngresoViewSmokeTest {
    private static class Simulado extends IngresoController {
        Ingreso enviado;
        int idSalida = -1;
        int tarifaSalida;
        int metodoSalida;
        boolean sinMetodos;
        @Override public List<MetodoPago> metodosPagoActivos() {
            if(sinMetodos) return List.of();
            MetodoPago m=new MetodoPago();m.setIdMetodo(4);m.setNombre("Efectivo");m.setActivo(true);return List.of(m);
        }
        boolean vacio;
        @Override public List<Ingreso> listarIngresos() {
            if (vacio) return List.of();
            Ingreso i = new Ingreso();
            i.setIdIngreso(73);
            i.setIdVehiculo(21);
            i.setFechaEntrada(LocalDateTime.of(2026, 10, 4, 9, 30));
            return List.of(i);
        }
        @Override public Ingreso obtener(int id) { return listarIngresos().get(0); }
        @Override public List<Tarifa> tarifasParaSalida(int id) {
            Tarifa t=new Tarifa();t.setIdTarifa(7);t.setTipoCobro("HORA");t.setValorBase(5000);t.setHorasBase(2);return List.of(t);
        }
        @Override public boolean registrarIngreso(Ingreso i) { enviado = i; return true; }
        @Override public boolean registrarSalida(int id, LocalDateTime fecha, int idTarifa,int idMetodo) {
            if (fecha == null) throw new AssertionError("Falta fecha de salida");
            idSalida = id;
            tarifaSalida = idTarifa;
            metodoSalida=idMetodo;
            return true;
        }
        @Override public boolean registrarSalida(int id,LocalDateTime fecha,int tarifa,int metodo,double total){return registrarSalida(id,fecha,tarifa,metodo);}
    }
    static class Catalogos extends CatalogoIngresoService {
        boolean sinEspacios;
        boolean fallo;
        @Override public List<OpcionIngreso> vehiculos() {
            if (fallo) throw new IllegalStateException("Sin conexión simulada");
            return List.of(new OpcionIngreso(21, "ABC123"), new OpcionIngreso(42, "XYZ789"));
        }
        @Override public List<OpcionIngreso> espaciosDisponibles(int idVehiculo) {
            if (fallo) throw new IllegalStateException("Sin conexion simulada");
            return sinEspacios ? List.of() : idVehiculo == 42
                    ? List.of(new OpcionIngreso(8, "Espacio 12 — Carro"))
                    : List.of(new OpcionIngreso(9, "Espacio 15 — Moto"));
        }
        @Override public List<OpcionIngreso> usuarios() { return List.of(new OpcionIngreso(3, "Ana")); }
    }
    static Component buscar(Container root, String nombre) {
        for (Component c : root.getComponents()) {
            if (nombre.equals(c.getName())) return c;
            if (c instanceof Container hijo) {
                Component found = buscar(hijo, nombre);
                if (found != null) return found;
            }
        }
        return null;
    }
    static void exigir(boolean valor, String texto) { if (!valor) throw new AssertionError(texto); }
    static void ejecutarConDialogo(Runnable accion) {
        Timer cerrar = new Timer(150, e -> {
            for (Window w : Window.getWindows()) if (w instanceof JDialog) w.dispose();
        });
        cerrar.start();
        try { accion.run(); } finally { cerrar.stop(); }
    }
    public static void main(String[] args) throws Exception {
        Simulado controller = new Simulado();
        Catalogos catalogos = new Catalogos();
        final JFrame[] ventana = new JFrame[1];
        final IngresoView[] vista = new IngresoView[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                TemaVisual.instalar();
                                vista[0] = new IngresoView(controller, catalogos) {
                    @Override protected SeleccionCobro elegirCobro(List<Tarifa> tarifas,List<MetodoPago> metodos,Ingreso i,LocalDateTime fecha) { return new SeleccionCobro(tarifas.get(0),metodos.get(0)); }
                };
                ventana[0] = new JFrame("Prueba visual: datos simulados");
                ventana[0].add(new JScrollPane(vista[0]));
                ventana[0].setSize(850, 720);
                ventana[0].setVisible(true);
            });
            SwingUtilities.invokeAndWait(() -> {
                IngresoView panel = vista[0];
                JTable tabla = (JTable) buscar(panel, "tabla-ingresos");
                JButton salida = (JButton) buscar(panel, "registrar-salida");
                exigir(!salida.isEnabled(), "Salida debe requerir selección");
                exigir(!tabla.isCellEditable(0, 0), "La identidad no debe ser editable");
                tabla.setRowSelectionInterval(0, 0);
                exigir(salida.isEnabled(), "Selección debe habilitar salida");
                tabla.clearSelection();
                exigir(!salida.isEnabled(), "No debe quedar un ID anterior activo");
                JComboBox<?> vehiculo = (JComboBox<?>) buscar(panel, "entrada-vehiculo");
                JComboBox<?> espacio = (JComboBox<?>) buscar(panel, "entrada-espacio");
                JComboBox<?> usuario = (JComboBox<?>) buscar(panel, "entrada-usuario");
                exigir(!vehiculo.isEditable() && !espacio.isEditable(), "No se escriben IDs");
                exigir(usuario.getSelectedItem().toString().equals("Ana"), "Responsable único automático");
                exigir(tabla.getValueAt(0,1).equals("ABC123"), "El listado debe mostrar placa");
                exigir(espacio.getItemCount()==0 && !espacio.isEnabled(),"Sin placa no se ofrecen espacios");
                ejecutarConDialogo(() -> ((JButton)buscar(panel, "registrar-entrada")).doClick());
                exigir(controller.enviado == null, "Selección incompleta no debe guardar");
                vehiculo.setSelectedIndex(1);
                espacio.setSelectedIndex(0);
                vehiculo.setSelectedIndex(0);
                exigir(espacio.getItemAt(0).toString().contains("Moto") && espacio.getSelectedIndex()==-1,
                        "Cambiar placa filtra y descarta la seleccion incompatible");
                vehiculo.setSelectedIndex(1);
                espacio.setSelectedIndex(0);
                exigir(vehiculo.getSelectedItem().toString().equals("XYZ789"), "Placa visible");
                exigir(espacio.getSelectedItem().toString().equals("Espacio 12 — Carro"), "Número visible, no ID");
                ejecutarConDialogo(() -> ((JButton)buscar(panel, "registrar-entrada")).doClick());
                exigir(controller.enviado != null && controller.enviado.getIdVehiculo() == 42,
                        "Debe enviar el ID correspondiente a la placa seleccionada");
                exigir(controller.enviado.getIdEspacio() == 8 && controller.enviado.getIdUsuario() == 3,
                        "Debe conservar los valores enviados");
                exigir(controller.enviado.getFechaEntrada() != null, "Debe conservar fecha de entrada");
                tabla.setRowSelectionInterval(0, 0);
                controller.sinMetodos=true;
                ejecutarConDialogo(salida::doClick);
                exigir(controller.idSalida==-1,"Sin metodos activos no se registra salida");
                controller.sinMetodos=false;
                ejecutarConDialogo(salida::doClick);
                exigir(controller.idSalida == 73 && controller.tarifaSalida == 7 && controller.metodoSalida==4,
                        "Debe enviar movimiento y tarifa seleccionada");
                exigir(!salida.isEnabled(), "La recarga debe limpiar selección");
                String fecha = ((JLabel)tabla.prepareRenderer(tabla.getCellRenderer(0, 2), 0, 2)).getText();
                exigir(fecha.equals("04/10/2026 09:30"), "Formato de fecha incorrecto");
                exigir(tabla.getValueAt(0, 2) instanceof LocalDateTime, "Formato no debe cambiar el modelo");
                controller.enviado = null;
                catalogos.sinEspacios = true;
                ejecutarConDialogo(() -> ((JButton)buscar(panel, "registrar-entrada")).doClick());
                exigir(controller.enviado == null, "Un espacio que dejó de estar disponible no se guarda");
                exigir(!((JButton)buscar(panel, "registrar-entrada")).isEnabled(), "Sin espacios se bloquea entrada");
                catalogos.sinEspacios = false;
                ((JButton)buscar(panel, "actualizar-opciones")).doClick();
                exigir(espacio.getItemCount() == 1, "Recarga sin duplicados");
                catalogos.fallo = true;
                ((JButton)buscar(panel, "actualizar-opciones")).doClick();
                exigir(!((JButton)buscar(panel, "registrar-entrada")).isEnabled(), "Sin conexión se bloquea entrada");
                catalogos.fallo = false;
                ((JButton)buscar(panel, "actualizar-opciones")).doClick();
                controller.vacio = true;
                IngresoView vacia = new IngresoView(controller, catalogos);
                exigir(!((JButton)buscar(vacia, "registrar-salida")).isEnabled(), "Lista vacía sin salida");
                Catalogos variosUsuarios = new Catalogos() {
                    @Override public List<OpcionIngreso> usuarios() {
                        return List.of(new OpcionIngreso(10, "Ana (ana.operadora)"), new OpcionIngreso(99, "Ana (ana.admin)"));
                    }
                };
                IngresoView varios = new IngresoView(controller, variosUsuarios);
                JComboBox<?> responsables = (JComboBox<?>)buscar(varios, "entrada-usuario");
                exigir(responsables.getSelectedIndex() == -1, "Varios responsables requieren selección explícita");
                ((JComboBox<?>)buscar(varios,"entrada-vehiculo")).setSelectedIndex(0);
                ((JComboBox<?>)buscar(varios,"entrada-espacio")).setSelectedIndex(0);
                responsables.setSelectedIndex(1);
                ejecutarConDialogo(() -> ((JButton)buscar(varios,"registrar-entrada")).doClick());
                exigir(controller.enviado.getIdUsuario() == 99, "Nombre seleccionado debe resolver el ID correcto");
                exigir(responsables.getSelectedIndex() == 1, "Conservar responsable al recargar");
                IngresoView sinUsuarios = new IngresoView(controller, new Catalogos() {
                    @Override public List<OpcionIngreso> usuarios() { return List.of(); }
                });
                exigir(!((JButton)buscar(sinUsuarios,"registrar-entrada")).isEnabled(), "No inventar un usuario si no existe");
                ((JComboBox<?>)buscar(panel,"entrada-vehiculo")).setSelectedIndex(1);
                ((JComboBox<?>)buscar(panel,"entrada-espacio")).setSelectedIndex(0);
            });
            for (int ancho : new int[]{850, 600}) {
                SwingUtilities.invokeAndWait(() -> ventana[0].setSize(ancho, 720));
                SwingUtilities.invokeAndWait(() -> ventana[0].validate());
                SwingUtilities.invokeAndWait(() -> ventana[0].validate());
                SwingUtilities.invokeAndWait(() -> {
                    JPanel campos = (JPanel)buscar(vista[0], "campos-entrada");
                    exigir(((GridLayout)campos.getLayout()).getColumns() == (ancho < 650 ? 1 : 3),
                            "El formulario debe adaptar sus columnas");
                    for (Component campo : campos.getComponents()) {
                        exigir(campo.getHeight() >= campo.getPreferredSize().height,
                                "Los campos no deben recortarse al cambiar de columnas");
                    }
                    try {
                        Container c = ventana[0].getContentPane();
                        BufferedImage imagen = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
                        Graphics2D g = imagen.createGraphics();
                        c.printAll(g);
                        g.dispose();
                        Path directorio = Path.of("target/revision-fase4");
                        Files.createDirectories(directorio);
                        ImageIO.write(imagen, "png", directorio.resolve("ingresos-demo-" + ancho + ".png").toFile());
                    } catch (Exception e) { throw new RuntimeException(e); }
                });
            }
            SwingUtilities.invokeAndWait(() -> {
                SalidaView alternativa = new SalidaView(new IngresoView(controller, catalogos));
                alternativa.setVisible(true);
                alternativa.validate();
                alternativa.dispose();
            });
            System.out.println("OK: selección, recarga, entrada, salida, formato, lista vacía y dos tamaños. Controlador simulado; sin SQL.");
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (Window w : Window.getWindows()) w.dispose(); });
        }
    }
}
