package com.example.view;

import com.example.IntegracionDB;
import com.example.security.*;
import com.example.model.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.imageio.ImageIO;

/** Interfaz real: login, usuarios, permisos y cierre. Solo esquema aislado. */
public class AccesoViewIntegracionTest {
    static void exigir(boolean ok,String mensaje) {if(!ok) throw new AssertionError(mensaje);}
    static Component buscar(Container c,String nombre) {return IngresoViewSmokeTest.buscar(c,nombre);}
    static void edt(Runnable r) throws Exception {SwingUtilities.invokeAndWait(r);}
    static void esperar(java.util.function.BooleanSupplier condicion) throws Exception {
        long fin=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(20);
        while(System.nanoTime()<fin) {
            AtomicBoolean listo=new AtomicBoolean();edt(()->listo.set(condicion.getAsBoolean()));if(listo.get()) return;Thread.sleep(100);
        }
        throw new AssertionError("La interfaz no termino la operacion");
    }
    static void texto(Container c,String campo,String valor) {((javax.swing.text.JTextComponent)buscar(c,campo)).setText(valor);}
    static void click(Container c,String nombre) {((AbstractButton)buscar(c,nombre)).doClick();}
    static MainView principal() {for(Window w:Window.getWindows()) if(w instanceof MainView m && m.isShowing()) return m;return null;}
    static void foto(JFrame f,String archivo) {
        f.validate();Container c=f.getContentPane();BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();
        try {Files.createDirectories(Path.of("target/acceso"));ImageIO.write(img,"png",Path.of("target/acceso",archivo+".png").toFile());}
        catch(Exception e) {throw new RuntimeException(e);}
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();Sesion.cerrar();
        final LoginView[] login=new LoginView[1];
        try {
            // Configuración inicial: prueba de pantalla sin alterar cuentas habituales ni aisladas.
            edt(()->{TemaVisual.instalar();login[0]=new LoginView(new AccesoService(){public boolean requiereConfiguracion(){return true;}});login[0].setVisible(true);});
            esperar(()->((JButton)buscar(login[0],"login-entrar")).isEnabled());
            edt(()->{exigir(buscar(login[0],"login-nombre").isShowing(),"Nombre visible en configuracion inicial");foto(login[0],"configuracion-inicial");login[0].dispose();
                login[0]=new LoginView();login[0].setVisible(true);});
            esperar(()->((JButton)buscar(login[0],"login-entrar")).isEnabled());
            edt(()->{exigir(!buscar(login[0],"login-nombre").isShowing(),"Login normal sin alta inicial");foto(login[0],"login");
                texto(login[0],"login-usuario",IntegracionDB.USUARIO_PRUEBA);texto(login[0],"login-clave","Clave-equivocada-123");click(login[0],"login-entrar");});
            esperar(()->((JButton)buscar(login[0],"login-entrar")).isEnabled());
            edt(()->{exigir(principal()==null,"Clave incorrecta no abre menu");exigir(((JPasswordField)buscar(login[0],"login-clave")).getPassword().length==0,"Limpiar contraseña");
                texto(login[0],"login-clave",IntegracionDB.CLAVE_PRUEBA);click(login[0],"login-entrar");});
            esperar(()->principal()!=null);
            MainView main=principal();
            String cuenta="ui_operador_"+Long.toString(System.nanoTime(),36);String pass="Frase-ficticia-UI-2026!";
            edt(()->{
                exigir(buscar(main,"nav-USUARIOS")!=null,"Administrador ve usuarios");click(main,"nav-USUARIOS");
                texto(main,"usuario-nombre","Operador de interfaz");texto(main,"usuario-cuenta",cuenta);
                texto(main,"usuario-clave",pass);texto(main,"usuario-confirmacion",pass);
                JComboBox<?> roles=(JComboBox<?>)buscar(main,"usuario-rol");
                for(int i=0;i<roles.getItemCount();i++) if(roles.getItemAt(i).toString().equals("Operador")) roles.setSelectedIndex(i);
                click(main,"guardar-usuario");
            });
            esperar(()->((JButton)buscar(main,"guardar-usuario")).isEnabled());
            edt(()->{
                JTable tabla=(JTable)buscar(main,"tabla-usuarios");boolean existe=false;
                for(int i=0;i<tabla.getRowCount();i++) if(tabla.getValueAt(i,1).equals(cuenta)) {existe=true;tabla.setRowSelectionInterval(i,i);}
                exigir(existe,"Usuario creado desde formulario");exigir(tabla.getColumnCount()==4,"Tabla sin hash ni clave");foto(main,"usuarios");
                main.setSize(900,650);main.validate();foto(main,"usuarios-estrecho");click(main,"cerrar-sesion");
            });
            exigir(!main.isDisplayable(),"Cerrar sesion destruye vistas anteriores");
            for(Window w:Window.getWindows()) if(w instanceof LoginView l && l.isShowing()) login[0]=l;
            esperar(()->((JButton)buscar(login[0],"login-entrar")).isEnabled());
            edt(()->{texto(login[0],"login-usuario",cuenta);texto(login[0],"login-clave",pass);click(login[0],"login-entrar");});
            esperar(()->principal()!=null);MainView operador=principal();
            edt(()->{
                exigir(buscar(operador,"nav-USUARIOS")==null && buscar(operador,"nav-TARIFAS")==null && buscar(operador,"nav-ESPACIOS")==null,"Operador no ve administracion");
                exigir(buscar(operador,"nav-METODOS_PAGO")==null && buscar(operador,"nav-INCIDENTES")!=null,"Operador reporta incidentes sin administrar pagos");
                click(operador,"nav-INGRESOS");JComboBox<?> responsable=(JComboBox<?>)buscar(operador,"entrada-usuario");
                exigir(!responsable.isEnabled() && responsable.getItemCount()==1 && responsable.getSelectedItem().toString().equals("Operador de interfaz"),"Responsable de sesion fijo");
                foto(operador,"operador");click(operador,"cerrar-sesion");
            });
            try {Sesion.exigir();throw new AssertionError("Sesion debe estar cerrada");} catch(IllegalStateException esperado) {}
            System.out.println("OK: configuracion inicial, login fallido/correcto, crear usuario, roles, responsable fijo, logout y capturas.");
        } finally {edt(()->{for(Window w:Window.getWindows()) w.dispose();});Sesion.cerrar();}
    }
}
