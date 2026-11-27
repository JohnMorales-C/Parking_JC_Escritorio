package com.example.view;

import com.example.security.*;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.Callable;

/** Login y alta inicial. Las claves se escriben localmente, nunca se imprimen. */
public class LoginView extends JFrame {
    private final AccesoService acceso;
    private final JTextField nombre=new JTextField(),usuario=new JTextField();
    private final JPasswordField clave=new JPasswordField(),confirmacion=new JPasswordField();
    private final JLabel titulo=TemaVisual.titulo("Iniciar sesión"),estado=new JLabel("Comprobando acceso…");
    private final JButton entrar=new JButton("Entrar"),reintentar=new JButton("Actualizar");
    private final JPanel campoNombre=TemaVisual.campo("Tu nombre",nombre),campoConfirmacion=TemaVisual.campo("Repite la contraseña",confirmacion);
    private boolean inicial;
    public LoginView() {
        this(new AccesoService());
    }
    LoginView(AccesoService acceso) {
        this.acceso=acceso;
        setTitle("Acceso · Parking JC");setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel exterior=new JPanel(new GridBagLayout());exterior.setBackground(TemaVisual.FONDO);
        JPanel tarjeta=TemaVisual.tarjeta();tarjeta.setPreferredSize(new Dimension(440,490));
        tarjeta.add(titulo,BorderLayout.NORTH);
        JPanel campos=new JPanel(new GridLayout(0,1,0,10));campos.setOpaque(false);
        nombre.setName("login-nombre");usuario.setName("login-usuario");clave.setName("login-clave");confirmacion.setName("login-confirmacion");
        campos.add(campoNombre);campos.add(TemaVisual.campo("Usuario",usuario));
        campos.add(TemaVisual.campo("Contraseña",clave));campos.add(campoConfirmacion);
        tarjeta.add(campos,BorderLayout.CENTER);
        JPanel pie=new JPanel(new BorderLayout(0,12));pie.setOpaque(false);estado.setName("login-estado");pie.add(estado,BorderLayout.NORTH);
        JPanel botones=new JPanel(new FlowLayout(FlowLayout.RIGHT));botones.setOpaque(false);
        entrar.setName("login-entrar");reintentar.setName("login-actualizar");TemaVisual.accionPrincipal(entrar);
        botones.add(reintentar);botones.add(entrar);pie.add(botones,BorderLayout.SOUTH);tarjeta.add(pie,BorderLayout.SOUTH);
        exterior.add(tarjeta);setContentPane(exterior);setMinimumSize(new Dimension(490,560));setSize(570,620);setLocationRelativeTo(null);
        getRootPane().setDefaultButton(entrar);entrar.addActionListener(e->enviar());reintentar.addActionListener(e->comprobar());
        comprobar();
    }
    private void comprobar() {
        tarea(()->acceso.requiereConfiguracion(),resultado->{
            inicial=resultado;campoNombre.setVisible(inicial);campoConfirmacion.setVisible(inicial);
            titulo.setText(inicial?"Configura tu administrador":"Iniciar sesión");entrar.setText(inicial?"Crear administrador":"Entrar");
            estado.setText(inicial?"<html>Primera configuración. Elige una contraseña de 12 a 128 caracteres.</html>":"<html>Escribe tus datos para entrar a Parking JC.</html>");
            revalidate();repaint();usuario.requestFocusInWindow();
        });
    }
    private void enviar() {
        String n=nombre.getText(),u=usuario.getText();char[] p=clave.getPassword(),confirm=confirmacion.getPassword();
        clave.setText("");confirmacion.setText("");boolean configurando=inicial;
        tarea(()->{
            try {if(configurando) acceso.configurar(n,u,p,confirm);else acceso.ingresar(u,p);return configurando;}
            finally {java.util.Arrays.fill(p,'\0');java.util.Arrays.fill(confirm,'\0');}
        },configurado->{
            if(configurado) {comprobar();}
            else {try {MainView principal=new MainView();principal.setVisible(true);dispose();}
                catch(RuntimeException e) {Sesion.cerrar();estado.setText("<html>No se pudo abrir el programa. Revisa la conexión e inténtalo nuevamente.</html>");}}
        });
    }
    private <T> void tarea(Callable<T> accion,java.util.function.Consumer<T> alCompletar) {
        entrar.setEnabled(false);reintentar.setEnabled(false);estado.setText("Procesando…");
        new SwingWorker<T,Void>() {
            protected T doInBackground() throws Exception {return accion.call();}
            protected void done() {
                entrar.setEnabled(true);reintentar.setEnabled(true);
                try {alCompletar.accept(get());}
                catch(Exception e) {Throwable causa=e.getCause()==null?e:e.getCause();estado.setText("<html>"+escapar(causa.getMessage())+"</html>");}
            }
        }.execute();
    }
    static String escapar(String s) {return s==null?"No se pudo completar la operación.":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");}
}
