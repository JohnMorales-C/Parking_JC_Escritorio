package com.example.view;

import com.example.dao.VersionDatosDAO;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;

/** Comprueba la revisión en segundo plano; solo recarga la vista visible si cambió. */
final class ActualizacionAutomatica {
    private final JFrame ventana;
    private final javax.swing.Timer timer;
    private final Map<Container,String> versiones=new WeakHashMap<>();
    private Container vista;
    private Runnable recargar;
    private boolean ocupada,forzar;
    private final JLabel estado=new JLabel("Actualización automática · cada 3 s");
    ActualizacionAutomatica(JFrame ventana){
        this.ventana=ventana;timer=new javax.swing.Timer(3000,e->consultar());
        ventana.addWindowListener(new WindowAdapter(){public void windowOpened(WindowEvent e){timer.start();consultar();}public void windowClosed(WindowEvent e){timer.stop();vista=null;recargar=null;}});
        ventana.addWindowFocusListener(new WindowAdapter(){public void windowGainedFocus(WindowEvent e){forzar=true;consultar();}});
    }
    JLabel estado(){return estado;}
    void activar(Container vista,Runnable recargar){this.vista=vista;this.recargar=recargar;forzar=true;consultar();}
    private void consultar(){
        if(ocupada||vista==null||recargar==null||Boolean.TRUE.equals(((JComponent)vista).getClientProperty("guardando"))||!ventana.isShowing()||(ventana.getExtendedState()&Frame.ICONIFIED)!=0)return;
        for(Window w:ventana.getOwnedWindows())if(w.isVisible())return;
        ocupada=true;Container objetivo=vista;Runnable actualizar=recargar;boolean obligatorio=forzar;forzar=false;
        new SwingWorker<String,Void>(){
            protected String doInBackground(){return new VersionDatosDAO().consultar();}
            protected void done(){
                ocupada=false;if(!ventana.isDisplayable()||vista!=objetivo||Boolean.TRUE.equals(((JComponent)vista).getClientProperty("guardando")))return;
                try{String version=get();if(obligatorio||!version.equals(versiones.get(objetivo))){
                    if(DesplazamientoAnidado.enMovimiento()){forzar=true;return;}
                    for(Window w:ventana.getOwnedWindows())if(w.isVisible()){forzar=true;return;}
                    EstadoFormulario.conservar(objetivo,actualizar);versiones.put(objetivo,version);
                }estado.setText("Actualizado · comprobación cada 3 s");}
                catch(Exception e){estado.setText("Sin actualización automática · revisa la conexión o la sesión");}
            }
        }.execute();
    }
}
