package com.example.view;

import java.awt.*;
import java.util.*;
import javax.swing.*;

/** Conserva las posiciones ante cambios de texto/modelos y sus ajustes diferidos del cursor. */
final class PosicionDesplazamiento {
    private PosicionDesplazamiento(){}
    static void conservar(Component origen,Runnable accion){
        Map<JViewport,Point> posiciones=new IdentityHashMap<>();
        capturar(origen,posiciones);
        for(Container c=origen.getParent();c!=null;c=c.getParent())if(c instanceof JViewport viewport)posiciones.put(viewport,viewport.getViewPosition());
        long movimiento=DesplazamientoAnidado.movimientoUsuario();
        Runnable restaurar=()->{
            if(movimiento!=DesplazamientoAnidado.movimientoUsuario())return;
            posiciones.forEach((viewport,p)->{
                Dimension view=viewport.getViewSize(),extent=viewport.getExtentSize();
                viewport.setViewPosition(new Point(Math.min(p.x,Math.max(0,view.width-extent.width)),Math.min(p.y,Math.max(0,view.height-extent.height))));
            });
        };
        try{accion.run();}finally{restaurar.run();SwingUtilities.invokeLater(restaurar);}
    }
    private static void capturar(Component c,Map<JViewport,Point> posiciones){
        if(c instanceof JViewport viewport)posiciones.put(viewport,viewport.getViewPosition());
        if(c instanceof Container parent)for(Component child:parent.getComponents())capturar(child,posiciones);
    }
}
