package com.example.view;

import com.example.controller.*;
import com.example.model.*;
import com.example.service.*;
import java.util.*;
import javax.swing.*;

/** Selector real Swing con 120 clientes ficticios; sin conexión a MySQL. */
public class BusquedaClienteVehiculoTest {
    static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    @SuppressWarnings("unchecked") static <T> T field(Object o, String name) {
        try { var f=o.getClass().getDeclaredField(name); f.setAccessible(true); return (T)f.get(o); }
        catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            List<Cliente> clients=new ArrayList<>();
            for(int i=1;i<=120;i++) {
                Cliente c=new Cliente(); c.setIdCliente(i);
                c.setNombre(i>=119 ? "José Pérez" : "Cliente "+i);
                c.setDocumento(String.format("DOC%03d",i)); clients.add(c);
            }
            Vehiculo vehicle=new Vehiculo();vehicle.setIdVehiculo(1);vehicle.setPlaca("PRU123");vehicle.setIdCliente(120);
            VehiculoView view=new VehiculoView(
                new VehiculoController(){@Override public List<Vehiculo> listarVehiculos(){return List.of(vehicle);}},
                new ClienteController(){@Override public List<Cliente> listarClientes(){return clients;}},
                new TipoVehiculoService(){@Override public List<TipoVehiculo> listar(){return List.of();}},
                new MarcaService(){@Override public List<Marca> listar(){return List.of();}},
                new ColorService(){@Override public List<com.example.model.Color> listar(){return List.of();}},
                new EstadoVehiculoService(){@Override public List<EstadoVehiculo> listar(){return List.of();}}
            );
            JTextField search=field(view,"txtBuscarCliente"); JComboBox<?> combo=field(view,"comboCliente");
            check(combo.getItemCount()==120 && combo.getSelectedItem()==null,"Lista inicial sin propietario implícito");
            search.setText("JOSE");check(combo.getItemCount()==2,"Búsqueda sin tildes y homónimos");
            check(combo.getItemAt(0).toString().contains("DOC119"),"Mostrar documento");combo.setSelectedIndex(0);
            search.setText("DOC120");check(combo.getItemCount()==1 && combo.getSelectedItem()==null,"No sustituir propietario automáticamente");
            combo.setSelectedIndex(0);search.setText("Pérez");check(combo.getSelectedItem().toString().contains("DOC120"),"Conservar selección visible");
            search.setText("inexistente");check(combo.getItemCount()==0 && combo.getSelectedItem()==null,"Sin resultados no conserva ID oculto");
            JTable table=field(view,"tablaVehiculos");table.setRowSelectionInterval(0,0);
            check(search.getText().isEmpty() && combo.getItemCount()==120 && combo.getSelectedItem().toString().contains("DOC120"),"Edición recupera cliente correcto aunque existiera filtro");
            BusquedaClienteVehiculoTest.<JButton>field(view,"btnLimpiar").doClick();
            check(search.getText().isEmpty() && combo.getSelectedItem()==null,"Limpiar reinicia filtro y propietario");
        });
        System.out.println("OK: 120 clientes, nombre/documento, tildes, homónimos, selección, edición y limpieza.");
    }
}
