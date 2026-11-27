package com.example.security;

import com.example.dao.AccesoDAO;
import com.example.model.*;
import java.util.*;

public class AccesoService {
    private final AccesoDAO dao=new AccesoDAO();
    private int fallos;
    private long proximoIntento;
    private static final String HASH_FICTICIO=Claves.crear(UUID.randomUUID().toString().toCharArray());
    public boolean requiereConfiguracion() {return dao.requiereConfiguracion();}
    public synchronized Cuenta ingresar(String usuario,char[] clave) {
        Sesion.cerrar();
        try {
            if(System.nanoTime()<proximoIntento) throw new IllegalStateException("Espera unos segundos antes de volver a intentarlo.");
            var credencial=dao.credencial(texto(usuario,50,"Usuario"));
            boolean coincide=Claves.verificar(clave,credencial==null?HASH_FICTICIO:credencial.hash);
            if(!coincide || credencial==null || !credencial.cuenta.habilitada()) {
                fallos++;if(fallos>=5) proximoIntento=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(30);
                throw new IllegalArgumentException("Usuario o contraseña incorrectos, o cuenta sin acceso.");
            }
            fallos=0;proximoIntento=0;Sesion.iniciar(credencial);return credencial.cuenta;
        } finally {Arrays.fill(clave,'\0');}
    }
    public void configurar(String nombre,String usuario,char[] clave,char[] confirmacion) {
        try {confirmar(clave,confirmacion);dao.configurar(texto(nombre,80,"Nombre"),texto(usuario,50,"Usuario"),Claves.crear(clave));}
        finally {Arrays.fill(clave,'\0');Arrays.fill(confirmacion,'\0');}
    }
    public List<Cuenta> listar() {return dao.listar(Sesion.administrador().id());}
    public List<OpcionIngreso> roles() {return dao.roles(Sesion.administrador().id());}
    public void guardar(int id,String nombre,String usuario,int rol,char[] clave,char[] confirmacion) {
        try {
            int actor=Sesion.administrador().id();
            String hash=null;
            if(id==0 || clave.length>0 || confirmacion.length>0) {confirmar(clave,confirmacion);hash=Claves.crear(clave);}
            dao.guardar(actor,id,texto(nombre,80,"Nombre"),texto(usuario,50,"Usuario"),rol,hash);
        } finally {Arrays.fill(clave,'\0');Arrays.fill(confirmacion,'\0');}
    }
    public void cambiarClave(char[] anterior,char[] nueva,char[] confirmacion) {
        try {
            Cuenta cuenta=Sesion.exigir();var credencial=dao.credencial(cuenta.usuario());
            if(credencial==null || !Claves.verificar(anterior,credencial.hash)) throw new IllegalArgumentException("La contraseña actual es incorrecta.");
            confirmar(nueva,confirmacion);dao.cambiarClave(cuenta.id(),credencial.hash,Claves.crear(nueva));Sesion.cerrar();
        } finally {Arrays.fill(anterior,'\0');Arrays.fill(nueva,'\0');Arrays.fill(confirmacion,'\0');}
    }
    private static void confirmar(char[] clave,char[] confirmacion) {
        Claves.validar(clave);if(!Arrays.equals(clave,confirmacion)) throw new IllegalArgumentException("Las contraseñas no coinciden.");
    }
    private static String texto(String s,int max,String campo) {
        s=s==null?"":s.trim();if(s.isEmpty() || s.length()>max) throw new IllegalArgumentException(campo+": escribe entre 1 y "+max+" caracteres.");return s;
    }
}
