package com.example.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.Map;
import com.example.security.Sesion;
import com.example.security.AccesoService;
import com.example.model.Cuenta;

/** Ventana única: Inicio y navegación reutilizan las vistas existentes. */
public class MainView extends JFrame {
    enum Seccion {
        INICIO("Inicio", "Tu parqueadero, en un solo lugar", KeyEvent.VK_I),
        INGRESOS("Ingresos y salidas", "Registra entradas y consulta los movimientos del parqueadero", KeyEvent.VK_N),
        CLIENTES("Clientes", "Consulta y administra la información de tus clientes", KeyEvent.VK_C),
        VEHICULOS("Vehículos", "Consulta y administra los vehículos registrados", KeyEvent.VK_V),
        TARIFAS("Tarifas", "Consulta y registra las tarifas del parqueadero", KeyEvent.VK_T),
        ESPACIOS("Espacios", "Administra los espacios y su disponibilidad", KeyEvent.VK_E),
        USUARIOS("Usuarios y roles", "Administra las cuentas y sus permisos de acceso", KeyEvent.VK_U),
        METODOS_PAGO("Métodos de pago", "Configura los medios disponibles para registrar cobros", KeyEvent.VK_P),
        INCIDENTES("Incidentes", "Registra y consulta novedades de cada visita al parqueadero", KeyEvent.VK_D),
        AUDITORIA("Auditoría", "Consulta quién realizó los cambios y cuándo", KeyEvent.VK_A);
        final String titulo;
        final String descripcion;
        final int tecla;
        Seccion(String titulo, String descripcion, int tecla) {
            this.titulo = titulo;
            this.descripcion = descripcion;
            this.tecla = tecla;
        }
    }

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel panelCentral = new JPanel(tarjetas);
    private final JLabel titulo = new JLabel();
    private final JLabel descripcion = new JLabel();
    private final Map<Seccion, JToggleButton> navegacion = new EnumMap<>(Seccion.class);
    private final Map<Seccion, Runnable> refrescos = new EnumMap<>(Seccion.class);
    private final Cuenta cuenta;
    private final Map<Seccion,JPanel> vistas=new EnumMap<>(Seccion.class);
    private final ActualizacionAutomatica automatica=new ActualizacionAutomatica(this);

    public MainView() {
        cuenta=Sesion.exigir();
        setTitle("Parking JC");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JPanel principal = new JPanel(new BorderLayout());
        principal.setBackground(TemaVisual.FONDO);
        principal.add(crearPanelLateral(), BorderLayout.WEST);
        JPanel contenido = new JPanel(new BorderLayout(0, 20));
        contenido.setBackground(TemaVisual.FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        contenido.add(crearEncabezado(), BorderLayout.NORTH);
        panelCentral.setOpaque(false);
        contenido.add(panelCentral, BorderLayout.CENTER);
        principal.add(contenido, BorderLayout.CENTER);
        setContentPane(principal);

        // Una instancia por vista: navegar no pierde formularios ni repite consultas.
        agregarVista(Seccion.CLIENTES, new ClienteView());
        agregarVista(Seccion.VEHICULOS, new VehiculoView());
        IngresoView ingresos = new IngresoView();
        agregarVista(Seccion.INGRESOS, ingresos);
        refrescos.put(Seccion.INGRESOS, ingresos::refrescar);
        IncidenteView incidentes=new IncidenteView();agregarVista(Seccion.INCIDENTES,incidentes);refrescos.put(Seccion.INCIDENTES,incidentes::refrescar);
        if(cuenta.administrador()) {
        agregarVista(Seccion.TARIFAS, new TarifaView());
        EspacioView espacios = new EspacioView();
        agregarVista(Seccion.ESPACIOS, espacios);
        refrescos.put(Seccion.ESPACIOS, espacios::refrescar);
        UsuarioView usuarios=new UsuarioView(this::cerrarSesion);
        agregarVista(Seccion.USUARIOS,usuarios);refrescos.put(Seccion.USUARIOS,usuarios::refrescar);
        MetodoPagoView metodos=new MetodoPagoView();agregarVista(Seccion.METODOS_PAGO,metodos);refrescos.put(Seccion.METODOS_PAGO,metodos::refrescar);
        AuditoriaView auditoria=new AuditoriaView();agregarVista(Seccion.AUDITORIA,auditoria);refrescos.put(Seccion.AUDITORIA,auditoria::refrescar);
        }
        JScrollPane inicio = new DesplazamientoAnidado(new InicioView(this::mostrarSeccion,cuenta.administrador()));
        inicio.setBorder(BorderFactory.createEmptyBorder());
        inicio.getVerticalScrollBar().setUnitIncrement(20);
        panelCentral.add(inicio, Seccion.INICIO.name());
        mostrarSeccion(Seccion.INICIO);
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(900, pantalla.width), Math.min(600, pantalla.height)));
        setSize(Math.min(1100, pantalla.width), Math.min(740, pantalla.height));
        setLocationRelativeTo(null);
    }

    private JPanel crearPanelLateral() {
        JPanel lateral = new JPanel(new BorderLayout(0, 32));
        lateral.setBackground(TemaVisual.NAVEGACION);
        lateral.setPreferredSize(new Dimension(220, 0));
        lateral.setBorder(BorderFactory.createEmptyBorder(28, 16, 20, 16));
        JPanel marca = new JPanel(new GridLayout(0, 1, 0, 6));
        marca.setOpaque(false);
        JLabel nombre = new JLabel("Parking JC");
        nombre.setForeground(Color.WHITE);
        nombre.setFont(nombre.getFont().deriveFont(Font.BOLD, 20f));
        JLabel leyenda = new JLabel("Gestión de parqueadero");
        leyenda.setForeground(new Color(0xB8C9DD));
        leyenda.setFont(leyenda.getFont().deriveFont(12f));
        marca.add(nombre);
        marca.add(leyenda);
        lateral.add(marca, BorderLayout.NORTH);
        JPanel opciones = new JPanel();
        opciones.setOpaque(false);
        opciones.setLayout(new BoxLayout(opciones, BoxLayout.Y_AXIS));
        ButtonGroup grupo = new ButtonGroup();
        int anchoNavegacion = 220;
        for (Seccion seccion : Seccion.values()) {
            if(!permitida(seccion,cuenta)) continue;
            JToggleButton boton = new JToggleButton(seccion.titulo);
            boton.setName("nav-" + seccion.name());
            boton.setHorizontalAlignment(SwingConstants.LEFT);
            boton.setMnemonic(seccion.tecla);
            boton.setAlignmentX(Component.LEFT_ALIGNMENT);
            TemaVisual.botonNavegacion(boton);
            Dimension natural = boton.getPreferredSize();
            int alto = Math.max(46, natural.height);
            Insets margen = boton.getInsets();
            int anchoTexto = boton.getFontMetrics(boton.getFont()).stringWidth(boton.getText());
            int ancho = Math.max(188, Math.max(natural.width, anchoTexto + margen.left + margen.right + 8));
            boton.setMinimumSize(new Dimension(ancho, alto));
            boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
            boton.setPreferredSize(new Dimension(ancho, alto));
            anchoNavegacion = Math.max(anchoNavegacion, ancho + 64);
            boton.addActionListener(e -> mostrarSeccion(seccion));
            grupo.add(boton);
            navegacion.put(seccion, boton);
            opciones.add(boton);
            opciones.add(Box.createVerticalStrut(8));
        }
        opciones.add(Box.createVerticalGlue());
        JScrollPane desplazamiento = new DesplazamientoAnidado(opciones,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setOpaque(false);
        desplazamiento.getViewport().setOpaque(false);
        desplazamiento.getVerticalScrollBar().setUnitIncrement(20);
        lateral.add(desplazamiento, BorderLayout.CENTER);
        lateral.setPreferredSize(new Dimension(anchoNavegacion, 0));
        JButton salir = new JButton("Salir del programa");
        TemaVisual.botonNavegacion(salir);
        salir.setHorizontalAlignment(SwingConstants.LEFT);
        salir.addActionListener(e -> System.exit(0));
        JPanel sesion=new JPanel(new GridLayout(0,1,0,8));sesion.setOpaque(false);
        JLabel identidad=new JLabel("<html>"+LoginView.escapar(cuenta.nombre())+"<br>"+LoginView.escapar(cuenta.rol())+"</html>");identidad.setForeground(Color.WHITE);sesion.add(identidad);
        JButton cambiar=new JButton("Cambiar mi contraseña"),cerrar=new JButton("Cerrar sesión");
        cambiar.setName("cambiar-clave");cerrar.setName("cerrar-sesion");
        cambiar.addActionListener(e->cambiarClave());cerrar.addActionListener(e->cerrarSesion());
        for(JButton b:new JButton[]{cambiar,cerrar,salir}) {TemaVisual.botonNavegacion(b);sesion.add(b);}
        lateral.add(sesion, BorderLayout.SOUTH);
        return lateral;
    }

    private JPanel crearEncabezado() {
        JPanel encabezado = new JPanel(new BorderLayout(0, 6));
        encabezado.setOpaque(false);
        titulo.setName("titulo-seccion");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 26f));
        descripcion.setForeground(new Color(0x526174));
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(descripcion, BorderLayout.CENTER);
        encabezado.add(automatica.estado(),BorderLayout.SOUTH);
        return encabezado;
    }

    private void agregarVista(Seccion seccion, JPanel vista) {
        vistas.put(seccion,vista);
        if(vista instanceof ClienteView v)refrescos.put(seccion,v::refrescar);
        if(vista instanceof VehiculoView v)refrescos.put(seccion,v::refrescar);
        if(vista instanceof TarifaView v)refrescos.put(seccion,v::refrescar);
        // El desplazamiento conserva accesibles los formularios heredados al reducir la ventana.
        if (!(vista instanceof Scrollable)) vista.setPreferredSize(new Dimension(760, 600));
        JScrollPane scroll = new DesplazamientoAnidado(vista);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getHorizontalScrollBar().setUnitIncrement(20);
        panelCentral.add(scroll, seccion.name());
    }

    private void mostrarSeccion(Seccion seccion) {
        try {
            if(!permitida(seccion,Sesion.exigir())) throw new IllegalStateException("Tu rol no permite acceder a esta sección.");
        } catch(RuntimeException e) {JOptionPane.showMessageDialog(this,e.getMessage());cerrarSesion();return;}
        automatica.activar(vistas.get(seccion),refrescos.get(seccion));
        tarjetas.show(panelCentral, seccion.name());
        navegacion.get(seccion).setSelected(true);
        titulo.setText(seccion.titulo);
        descripcion.setText("<html>" + seccion.descripcion + "</html>");
        descripcion.setToolTipText(seccion.descripcion);
        setTitle(seccion.titulo + " · Parking JC");
    }

    private boolean permitida(Seccion seccion,Cuenta c) {
        return c.administrador() || (seccion!=Seccion.USUARIOS && seccion!=Seccion.TARIFAS && seccion!=Seccion.ESPACIOS && seccion!=Seccion.METODOS_PAGO && seccion!=Seccion.AUDITORIA);
    }
    private void cerrarSesion() {Sesion.cerrar();dispose();new LoginView().setVisible(true);}
    private void cambiarClave() {
        JPasswordField anterior=new JPasswordField(),nueva=new JPasswordField(),repetida=new JPasswordField();
        JPanel campos=new JPanel(new GridLayout(0,1,0,8));
        campos.add(TemaVisual.campo("Contraseña actual",anterior));campos.add(TemaVisual.campo("Nueva contraseña (12–128 caracteres)",nueva));campos.add(TemaVisual.campo("Repite la nueva contraseña",repetida));
        if(JOptionPane.showConfirmDialog(this,campos,"Cambiar mi contraseña",JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION) return;
        char[] a=anterior.getPassword(),n=nueva.getPassword(),r=repetida.getPassword();anterior.setText("");nueva.setText("");repetida.setText("");
        setEnabled(false);
        new SwingWorker<Void,Void>() {
            protected Void doInBackground() {new AccesoService().cambiarClave(a,n,r);return null;}
            protected void done() {setEnabled(true);try {get();JOptionPane.showMessageDialog(MainView.this,"Contraseña actualizada. Inicia sesión nuevamente.");cerrarSesion();}
                catch(Exception e) {JOptionPane.showMessageDialog(MainView.this,e.getCause()==null?e.getMessage():e.getCause().getMessage());}}
        }.execute();
    }
}
