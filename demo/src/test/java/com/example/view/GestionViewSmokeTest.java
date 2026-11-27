package com.example.view;

import com.example.controller.*;
import com.example.model.*;
import com.example.service.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Prueba ejecutable con main y servicios simulados; no conecta a MySQL. */
public class GestionViewSmokeTest {
    static Cliente cliente() {
        Cliente c = new Cliente(); c.setIdCliente(31); c.setNombre("Cliente de ejemplo");
        c.setDocumento("123456"); c.setTelefono("3000000000"); c.setCorreo("ejemplo@example.com"); return c;
    }
    static class Clientes extends ClienteController {
        Cliente creado, actualizado; int eliminado = -1; boolean vacio;
        @Override public List<Cliente> listarClientes() { return vacio ? List.of() : List.of(cliente()); }
        @Override public boolean crearCliente(Cliente c) { creado = c; return true; }
        @Override public boolean actualizarCliente(Cliente c) { actualizado = c; return true; }
        @Override public boolean eliminarCliente(int id) { eliminado = id; return true; }
    }
    static class Vehiculos extends VehiculoController {
        Vehiculo creado, actualizado; int eliminado = -1;
        @Override public List<Vehiculo> listarVehiculos() {
            Vehiculo v = new Vehiculo(); v.setIdVehiculo(72); v.setPlaca("DEMO01");
            v.setIdCliente(31); v.setIdTipo(2); v.setIdMarca(4); v.setIdColor(5); v.setIdEstado(6);
            v.setCliente("Cliente de ejemplo"); v.setTipo("Carro"); v.setMarca("Marca de ejemplo");
            v.setColor("Azul"); v.setEstado("Activo"); return List.of(v);
        }
        @Override public boolean crearVehiculo(Vehiculo v) { creado = v; return true; }
        @Override public boolean actualizarVehiculo(Vehiculo v) { actualizado = v; return true; }
        @Override public boolean eliminarVehiculo(int id) { eliminado = id; return true; }
    }
    static class Tipos extends TipoVehiculoService {
        @Override public List<TipoVehiculo> listar() {
            TipoVehiculo t = new TipoVehiculo(); t.setIdTipo(2); t.setNombre("Carro"); return List.of(t);
        }
    }
    static class Tarifas extends TarifaController {
        Tarifa creada;
        @Override public List<Tarifa> listarTarifas() {
            Tarifa t = new Tarifa(); t.setIdTarifa(9); t.setCodigoTarifa("DEMO-2026"); t.setAnio(2026);
            t.setIdTipo(2); t.setTipoCobro("HORA"); t.setValorBase(5000.5); t.setValorHoraAdicional(2000);
            t.setEstado("VIGENTE"); return List.of(t);
        }
        @Override public boolean crearTarifa(Tarifa t) { creada = t; return true; }
    }
    @SuppressWarnings("unchecked") static <T> T campo(Object vista, String nombre) {
        try { var f = vista.getClass().getDeclaredField(nombre); f.setAccessible(true); return (T)f.get(vista); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    static void exigir(boolean valor, String texto) { if (!valor) throw new AssertionError(texto); }
    static void texto(Object vista, String nombre, String valor) { GestionViewSmokeTest.<JTextField>campo(vista,nombre).setText(valor); }
    static void cerrar(Container c, int respuesta) {
        for (Component hijo : c.getComponents()) {
            if (hijo instanceof JOptionPane pane) pane.setValue(respuesta);
            else if (hijo instanceof Container panel) cerrar(panel, respuesta);
        }
    }
    static void pulsar(Object vista, String campo, int respuesta) {
        Timer timer = new Timer(120, e -> {
            for (Window w : Window.getWindows()) if (w instanceof JDialog) { cerrar(w, respuesta); w.dispose(); }
        });
        timer.start();
        try { GestionViewSmokeTest.<JButton>campo(vista,campo).doClick(); } finally { timer.stop(); }
    }
    static void comprobarRejillas(Container c) {
        if (c.getLayout() instanceof GridLayout) for (Component hijo : c.getComponents()) {
            exigir(hijo.getHeight() >= hijo.getPreferredSize().height, "Control recortado verticalmente");
            exigir(hijo.getWidth() >= hijo.getMinimumSize().width, "Control recortado horizontalmente");
        }
        for (Component hijo : c.getComponents()) if (hijo instanceof Container panel) comprobarRejillas(panel);
    }
    public static void main(String[] args) throws Exception {
        Clientes clientes = new Clientes(); Vehiculos vehiculos = new Vehiculos(); Tarifas tarifas = new Tarifas();
        VistaGestion[] vistas = new VistaGestion[3]; JFrame[] frame = new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                TemaVisual.instalar();
                vistas[0] = new ClienteView(clientes);
                vistas[1] = new VehiculoView(vehiculos, clientes, new Tipos(),
                    new MarcaService() { @Override public List<Marca> listar() {
                        Marca m = new Marca(); m.setIdMarca(4); m.setNombre("Marca de ejemplo"); return List.of(m); } },
                    new ColorService() { @Override public List<com.example.model.Color> listar() {
                        com.example.model.Color c = new com.example.model.Color(); c.setIdColor(5); c.setNombre("Azul"); return List.of(c); } },
                    new EstadoVehiculoService() { @Override public List<EstadoVehiculo> listar() {
                        EstadoVehiculo e = new EstadoVehiculo(); e.setIdEstado(6); e.setNombre("Activo"); return List.of(e); } });
                vistas[2] = new TarifaView(tarifas, new Tipos());
                frame[0] = new JFrame("Revisión con datos simulados"); frame[0].setSize(850, 760);
                frame[0].setVisible(true);
                ClienteView c = (ClienteView)vistas[0];
                pulsar(c,"btnGuardar",JOptionPane.OK_OPTION);
                exigir(clientes.creado == null, "Nombre vacío debe seguir siendo inválido");
                texto(c,"txtNombre","Prueba"); texto(c,"txtDocumento","765432");
                pulsar(c,"btnGuardar",JOptionPane.OK_OPTION);
                exigir(clientes.creado.getNombre().equals("Prueba"), "Guardar cliente");
                JTable tc = campo(c,"tablaClientes"); exigir(!tc.isCellEditable(0,0),"Tabla editable");
                tc.setRowSelectionInterval(0,0); exigir(GestionViewSmokeTest.<JTextField>campo(c,"txtDocumento").getText().equals("123456"),"Selección cliente");
                pulsar(c,"btnActualizar",JOptionPane.OK_OPTION); exigir(clientes.actualizado.getIdCliente()==31,"Actualizar cliente");
                tc.setRowSelectionInterval(0,0); pulsar(c,"btnEliminar",JOptionPane.NO_OPTION); exigir(clientes.eliminado==-1,"Cancelación cliente");
                pulsar(c,"btnEliminar",JOptionPane.YES_OPTION); exigir(clientes.eliminado==31,"Eliminar cliente");
                VehiculoView v = (VehiculoView)vistas[1]; texto(v,"txtPlaca","PRUEBA");
                GestionViewSmokeTest.<JComboBox<?>>campo(v,"comboCliente").setSelectedIndex(0);
                pulsar(v,"btnGuardar",JOptionPane.OK_OPTION);
                exigir(vehiculos.creado.getIdCliente()==31 && vehiculos.creado.getIdTipo()==2 && vehiculos.creado.getIdMarca()==4
                    && vehiculos.creado.getIdColor()==5 && vehiculos.creado.getIdEstado()==6,"IDs de catálogos");
                JTable tv = campo(v,"tablaVehiculos"); tv.setRowSelectionInterval(0,0);
                pulsar(v,"btnActualizar",JOptionPane.OK_OPTION); exigir(vehiculos.actualizado.getIdVehiculo()==72,"Actualizar vehículo");
                tv.setRowSelectionInterval(0,0); pulsar(v,"btnEliminar",JOptionPane.NO_OPTION); exigir(vehiculos.eliminado==-1,"Cancelación vehículo");
                pulsar(v,"btnEliminar",JOptionPane.YES_OPTION); exigir(vehiculos.eliminado==72,"Eliminar vehículo");
                pulsar(v,"btnRecargar",JOptionPane.OK_OPTION);
                exigir(GestionViewSmokeTest.<JComboBox<?>>campo(v,"comboCliente").getItemCount()==1,"Recarga duplicada");
                TarifaView t = (TarifaView)vistas[2];
                texto(t,"txtValorBase","5000.50");
                pulsar(t,"btnGuardar",JOptionPane.OK_OPTION);
                exigir(tarifas.creada.getValorBase()==5000.50 && tarifas.creada.getIdTipo()==2 && tarifas.creada.getTipoCobro().equals("HORA"),"Guardar tarifa");
                exigir(tarifas.creada.getCodigoTarifa() == null, "La vista no solicita ni genera código manual"); exigir(GestionViewSmokeTest.<JTextField>campo(t,"txtValorBase").getText().isEmpty(),"Limpiar tarifa");
                JTable tt = campo(t,"tablaTarifas"); exigir(tt.getValueAt(0,5).equals(5000.5),"Formato alteró el modelo");
                clientes.vacio = true; ClienteView vacia = new ClienteView(clientes);
                exigir(GestionViewSmokeTest.<JTable>campo(vacia,"tablaClientes").getRowCount()==0,"Estado vacío");
            });
            for (int i=0;i<3;i++) for (int ancho : new int[]{850,600}) {
                final int index=i;
                SwingUtilities.invokeAndWait(() -> { frame[0].setContentPane(new JScrollPane(vistas[index])); frame[0].setSize(ancho,760); frame[0].validate(); });
                SwingUtilities.invokeAndWait(() -> frame[0].validate());
                SwingUtilities.invokeAndWait(() -> {
                    comprobarRejillas(vistas[index]);
                    Container c=frame[0].getContentPane(); BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=img.createGraphics(); c.printAll(g); g.dispose();
                    try { Path dir=Path.of("target/revision-fase5"); Files.createDirectories(dir);
                        ImageIO.write(img,"png",dir.resolve(vistas[index].getClass().getSimpleName()+"-"+ancho+".png").toFile());
                    } catch(Exception e) { throw new RuntimeException(e); }
                });
            }
            System.out.println("OK: tres vistas, seis capturas, validación, selección, CRUD simulado, cancelaciones, catálogos, moneda y recarga. Sin SQL.");
        } finally { SwingUtilities.invokeAndWait(() -> { for(Window w:Window.getWindows()) w.dispose(); }); }
    }
}
