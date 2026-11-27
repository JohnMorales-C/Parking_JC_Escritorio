package com.example.view;

import com.example.model.*;
import com.example.security.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** Gestión administrativa sin exponer hashes ni eliminar responsables históricos. */
public class UsuarioView extends VistaGestion {
    private final AccesoService acceso=new AccesoService();
    private final JTextField nombre=new JTextField(),usuario=new JTextField();
    private final JPasswordField clave=new JPasswordField(),confirmacion=new JPasswordField();
    private final JComboBox<OpcionIngreso> rol=new JComboBox<>();
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Nombre","Usuario","Rol","Acceso"},0) {
        public boolean isCellEditable(int fila,int columna) {return false;}
    };
    private final JTable tabla=new JTable(modelo);
    private final JLabel mensaje=new JLabel();
    private final JButton guardar=new JButton("Guardar usuario"),limpiar=new JButton("Nuevo / Limpiar"),recargar=new JButton("Actualizar listado");
    private List<Cuenta> cuentas=List.of();
    private int seleccionado;
    private final Runnable volverLogin;
    public UsuarioView(Runnable volverLogin) {
        Sesion.administrador();this.volverLogin=volverLogin;
        JPanel tarjeta=TemaVisual.tarjeta();tarjeta.add(TemaVisual.titulo("Usuarios y roles"),BorderLayout.NORTH);
        JPanel campos=rejilla(2);
        nombre.setName("usuario-nombre");usuario.setName("usuario-cuenta");clave.setName("usuario-clave");confirmacion.setName("usuario-confirmacion");rol.setName("usuario-rol");
        campos.add(TemaVisual.campo("Nombre",nombre));campos.add(TemaVisual.campo("Usuario",usuario));
        campos.add(TemaVisual.campo("Contraseña nueva (12–128 caracteres)",clave));campos.add(TemaVisual.campo("Repite la contraseña nueva",confirmacion));
        campos.add(TemaVisual.campo("Rol / acceso",rol));tarjeta.add(campos,BorderLayout.CENTER);
        guardar.setName("guardar-usuario");limpiar.setName("limpiar-usuario");recargar.setName("recargar-usuarios");TemaVisual.accionPrincipal(guardar);
        JPanel pie=new JPanel(new BorderLayout(0,10));pie.setOpaque(false);pie.add(mensaje,BorderLayout.NORTH);pie.add(acciones(guardar,limpiar,recargar),BorderLayout.SOUTH);tarjeta.add(pie,BorderLayout.SOUTH);
        add(tarjeta,BorderLayout.NORTH);tabla.setName("tabla-usuarios");tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(listadoResponsable("Personal registrado",tabla,"usuario",()->cuentas.get(tabla.convertRowIndexToModel(tabla.getSelectedRow())).id(),200,170,140,200),BorderLayout.CENTER);
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) seleccionar();});
        limpiar.addActionListener(e->limpiar());recargar.addActionListener(e->refrescar());guardar.addActionListener(e->guardar());
        refrescar();
    }
    public void refrescar() {
        try {
            var roles=acceso.roles();rol.removeAllItems();roles.forEach(rol::addItem);
            cuentas=acceso.listar();modelo.setRowCount(0);
            for(Cuenta c:cuentas) modelo.addRow(new Object[]{c.nombre(),c.usuario(),c.rol(),c.habilitada()?"Habilitado":c.claveConfigurada()?"Sin acceso":"Contraseña pendiente"});
            limpiar();
        } catch(RuntimeException e) {mensaje.setText("<html>"+LoginView.escapar(e.getMessage())+"</html>");guardar.setEnabled(false);}
    }
    private void seleccionar() {
        int fila=tabla.getSelectedRow();if(fila<0) return;
        Cuenta c=cuentas.get(tabla.convertRowIndexToModel(fila));seleccionado=c.id();nombre.setText(c.nombre());usuario.setText(c.usuario());clave.setText("");confirmacion.setText("");
        rol.setSelectedIndex(0);for(int i=0;i<rol.getItemCount();i++) if(rol.getItemAt(i).id()==c.idRol()) rol.setSelectedIndex(i);
        mensaje.setText("<html>Deja las contraseñas vacías para conservar la actual. «Sin acceso» deshabilita la cuenta sin borrar su historial.</html>");
    }
    private void limpiar() {
        seleccionado=0;tabla.clearSelection();nombre.setText("");usuario.setText("");clave.setText("");confirmacion.setText("");rol.setSelectedIndex(-1);guardar.setEnabled(true);
        mensaje.setText("<html>Administrador: todos los módulos. Operador: clientes, vehículos, entradas, salidas e incidentes.</html>");
    }
    private void guardar() {
        OpcionIngreso opcion=(OpcionIngreso)rol.getSelectedItem();if(opcion==null) {mensaje.setText("Selecciona el rol o Sin acceso.");return;}
        if(opcion.id()==0 && JOptionPane.showConfirmDialog(this,"La cuenta no podrá iniciar sesión. ¿Guardar sin acceso?","Confirmar",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        final int id=seleccionado,r=opcion.id();String n=nombre.getText(),u=usuario.getText();char[] p=clave.getPassword(),conf=confirmacion.getPassword();
        clave.setText("");confirmacion.setText("");guardar.setEnabled(false);limpiar.setEnabled(false);recargar.setEnabled(false);
        putClientProperty("guardando",true);
        new SwingWorker<Boolean,Void>() {
            protected Boolean doInBackground() {
                try {boolean propia=id==Sesion.exigir().id();acceso.guardar(id,n,u,r,p,conf);return propia;}
                finally {java.util.Arrays.fill(p,'\0');java.util.Arrays.fill(conf,'\0');}
            }
            protected void done() {
                putClientProperty("guardando",false);
                guardar.setEnabled(true);limpiar.setEnabled(true);recargar.setEnabled(true);
                try {if(get()) {JOptionPane.showMessageDialog(UsuarioView.this,"Cuenta actualizada. Inicia sesión nuevamente.");volverLogin.run();}
                    else {refrescar();mensaje.setText("Usuario guardado correctamente.");}}
                catch(Exception e) {Throwable causa=e.getCause()==null?e:e.getCause();mensaje.setText("<html>"+LoginView.escapar(causa.getMessage())+"</html>");}
            }
        }.execute();
    }
}
