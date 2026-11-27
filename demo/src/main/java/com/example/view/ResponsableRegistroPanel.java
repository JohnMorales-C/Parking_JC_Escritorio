package com.example.view;

import com.example.dao.ResponsableDAO;
import java.awt.BorderLayout;
import java.util.List;
import java.util.function.IntSupplier;
import javax.swing.*;

/** Consulta al seleccionar: una respuesta atrasada nunca reemplaza otro registro. */
public final class ResponsableRegistroPanel extends JPanel {
    private final JTextArea texto=new JTextArea(5,40);
    private long version;
    public ResponsableRegistroPanel(JTable tabla,String entidad,IntSupplier id) {
        super(new BorderLayout());setOpaque(false);
        texto.setEditable(false);texto.setOpaque(false);texto.setLineWrap(true);texto.setWrapStyleWord(true);
        add(texto,BorderLayout.CENTER);mostrar("Selecciona un registro para ver su responsable.");
        Runnable cargar=()->{
            long actual=++version;
            if(tabla.getSelectedRow()<0){mostrar("Selecciona un registro para ver su responsable.");return;}
            final int clave;
            try{clave=id.getAsInt();}catch(RuntimeException e){mostrar("Selecciona un registro.");return;}
            mostrar("Consultando responsable…");
            new SwingWorker<List<ResponsableDAO.Autor>,Void>() {
                protected List<ResponsableDAO.Autor> doInBackground(){return new ResponsableDAO().consultar(entidad,clave);}
                protected void done(){
                    if(actual!=version)return;
                    try{
                        var autores=get();StringBuilder b=new StringBuilder();
                        if(autores.stream().noneMatch(a->a.momento().equals("Creacion")))b.append("Creación: sin responsable registrado (dato anterior a la auditoría).\n");
                        for(var a:autores)b.append(a.momento().equals("Creacion")?"Registrado por: ":"Última operación por: ").append(a.nombre()).append(" (").append(a.usuario()).append(")\nPerfil: ").append(a.rol()).append(" · Origen: ").append(a.origen()).append(" · Fecha: ").append(a.fecha()).append('\n');
                        mostrar(b.toString());
                    }catch(Exception e){mostrar("No se pudo consultar el responsable. Actualiza el listado o inicia sesión nuevamente.");}
                }
            }.execute();
        };
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting())cargar.run();});
        tabla.getModel().addTableModelListener(e->cargar.run());
    }
    private void mostrar(String valor){
        if(texto.getText().equals(valor))return;
        PosicionDesplazamiento.conservar(this,()->{texto.setText(valor);texto.setCaretPosition(0);});
    }
}
