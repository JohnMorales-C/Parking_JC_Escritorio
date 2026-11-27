package com.example.view;

import javax.swing.*;
import java.awt.Dimension;

/** La ruta alternativa usa el mismo flujo funcional, sin solicitar IDs. */
public class SalidaView extends JFrame {
    public SalidaView() { this(new IngresoView()); }
    SalidaView(IngresoView movimientos) {
        setTitle("Ingresos y salidas · Parking JC");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        add(new DesplazamientoAnidado(movimientos));
        setMinimumSize(new Dimension(600,500));
        setSize(1000,740); setLocationRelativeTo(null);
    }
}