package com.example.view;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.IntSupplier;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.text.JTextComponent;

/** Conserva borradores sin sustituir selecciones por la primera opción disponible. EDT. */
final class EstadoFormulario {
    private final List<Runnable> campos=new ArrayList<>(),textos=new ArrayList<>();
    private final List<Seleccion> tablas=new ArrayList<>();
    private final Container raiz;
    private record Seleccion(JTable tabla,Object clave,ListSelectionListener[] listeners) {}
    private EstadoFormulario(Container raiz){this.raiz=raiz;capturar(raiz);}
    static void conservar(Container raiz,Runnable cargar) {
        PosicionDesplazamiento.conservar(raiz,()->{
            EstadoFormulario estado=new EstadoFormulario(raiz);
            try{cargar.run();}finally{estado.restaurar();}
        });
    }
    static Object clave(Object valor) {
        if(valor==null)return null;
        for(String name:new String[]{"id","getId"})try{
            var m=valor.getClass().getMethod(name);m.trySetAccessible();return valor.getClass().getName()+":"+m.invoke(valor);
        }catch(ReflectiveOperationException ignored){}
        return valor.toString();
    }
    private Object claveFila(JTable t) {
        if(t.getSelectedRow()<0)return null;
        if(t.getClientProperty("actualizacion.id") instanceof IntSupplier id)return id.getAsInt();
        int row=t.convertRowIndexToModel(t.getSelectedRow());List<Object> values=new ArrayList<>();
        for(int i=0;i<t.getModel().getColumnCount();i++)values.add(t.getModel().getValueAt(row,i));return values;
    }
    private void capturar(Container parent) {
        for(Component c:parent.getComponents()){
            if(c instanceof JTable t){
                var sm=(DefaultListSelectionModel)t.getSelectionModel();var listeners=sm.getListSelectionListeners();
                tablas.add(new Seleccion(t,claveFila(t),listeners));for(var l:listeners)sm.removeListSelectionListener(l);t.clearSelection();
            }else if(c instanceof JComboBox<?> combo){
                Object anterior=clave(combo.getSelectedItem());
                campos.add(()->{
                    if(Objects.equals(anterior,clave(combo.getSelectedItem())))return;
                    int indice=-1;if(anterior!=null)for(int i=0;i<combo.getItemCount();i++)if(anterior.equals(clave(combo.getItemAt(i)))){indice=i;break;}
                    combo.setSelectedIndex(indice);
                });
            }else if(c instanceof JSpinner spinner){
                Object value=spinner.getValue();campos.add(()->spinner.setValue(value));
                if(spinner.getEditor() instanceof JSpinner.DefaultEditor editor){
                    String texto=editor.getTextField().getText();int caret=editor.getTextField().getCaretPosition();
                    textos.add(()->{var campo=editor.getTextField();if(!campo.getText().equals(texto))campo.setText(texto);int pos=Math.min(caret,texto.length());if(campo.getCaretPosition()!=pos)campo.setCaretPosition(pos);});
                }
            }
            else if(c instanceof JCheckBox check){boolean value=check.isSelected();campos.add(()->check.setSelected(value));}
            else if(c instanceof JPasswordField password){char[] value=password.getPassword();textos.add(()->{try{password.setText(new String(value));}finally{Arrays.fill(value,'\0');}});}
            else if(c instanceof JTextComponent text && text.isEditable()){
                String value=text.getText();int caret=text.getCaretPosition();textos.add(()->{if(!text.getText().equals(value))text.setText(value);int pos=Math.min(caret,text.getDocument().getLength());if(text.getCaretPosition()!=pos)text.setCaretPosition(pos);});
            }else if(c instanceof Container child)capturar(child);
        }
    }
    private void restaurar() {
        boolean eliminado=false;
        for(var sel:tablas){
            JTable t=sel.tabla();t.clearSelection();int fila=-1;
            if(sel.clave()!=null){for(int i=0;i<t.getRowCount();i++){t.setRowSelectionInterval(i,i);if(sel.clave().equals(claveFila(t))){fila=i;break;}}t.clearSelection();if(fila<0)eliminado=true;}
            for(var l:sel.listeners())t.getSelectionModel().addListSelectionListener(l);
            if(fila>=0)t.setRowSelectionInterval(fila,fila);
            else for(var l:sel.listeners())l.valueChanged(new ListSelectionEvent(t.getSelectionModel(),0,Math.max(0,t.getRowCount()-1),false));
        }
        campos.forEach(Runnable::run);textos.forEach(Runnable::run);
        if(eliminado)bloquearEscritura(raiz);
    }
    private void bloquearEscritura(Container parent){
        for(Component c:parent.getComponents()){
            if(c instanceof JButton b && b.getText()!=null && b.getText().matches("(?i).*(guardar|actualizar cliente|actualizar vehículo|actualizar espacio|registrar salida).*")){
                b.setEnabled(false);b.setToolTipText("El registro seleccionado ya no existe. Limpia el formulario o selecciona otro registro.");
                desbloquearConLimpiar(raiz,b);
                // La próxima acción explícita del usuario permite reevaluar los botones.
                for(var sel:tablas)sel.tabla().getSelectionModel().addListSelectionListener(new ListSelectionListener(){public void valueChanged(ListSelectionEvent e){if(!e.getValueIsAdjusting()&&sel.tabla().getSelectedRow()>=0){b.setEnabled(true);b.setToolTipText(null);sel.tabla().getSelectionModel().removeListSelectionListener(this);}}});
            }else if(c instanceof Container child)bloquearEscritura(child);
        }
    }
    private void desbloquearConLimpiar(Container parent,JButton bloqueado){
        for(Component c:parent.getComponents()){
            if(c instanceof JButton limpiar && limpiar.getText()!=null && limpiar.getText().matches("(?i).*(limpiar|nuevo).*")){
                limpiar.addActionListener(new java.awt.event.ActionListener(){public void actionPerformed(java.awt.event.ActionEvent e){bloqueado.setEnabled(true);bloqueado.setToolTipText(null);limpiar.removeActionListener(this);}});
            }else if(c instanceof Container child)desbloquearConLimpiar(child,bloqueado);
        }
    }
}
