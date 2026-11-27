package com.example;

import com.example.security.*;
import com.example.dao.AccesoDAO;
import com.example.model.*;
import com.example.service.*;
import java.util.*;

/** Login, permisos y administración reales SOLO en el esquema aislado. */
public class AccesoIntegracionTest {
    static void exigir(boolean ok,String mensaje) {ModulosIntegracionTest.exigir(ok,mensaje);}
    static void rechazar(Runnable accion) {ModulosIntegracionTest.rechazar(accion,"acceso no permitido");}
    static char[] clave() {return "Clave-ficticia-para-pruebas!".toCharArray();}
    static char[] nueva() {return "Otra-frase-ficticia-segura!".toCharArray();}
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();AccesoService acceso=new AccesoService();
        int admin=Sesion.exigir().id();
        exigir(!acceso.requiereConfiguracion(),"Primer administrador cierra configuracion");
        rechazar(()->acceso.configurar("Otro","otro_admin",clave(),clave()));
        String hash1=Claves.crear(clave()),hash2=Claves.crear(clave());
        exigir(!hash1.equals(hash2) && Claves.verificar(clave(),hash1),"Sal distinta y verificacion");
        exigir(!Claves.verificar(nueva(),hash1) && !Claves.verificar(clave(),"texto plano"),"Rechazar clave incorrecta y formato antiguo");
        rechazar(()->acceso.ingresar("pruebas","sin_acceso_real".toCharArray()));
        rechazar(()->new ClienteService().listar());
        IntegracionDB.iniciarSesionPruebas();
        int operador=acceso.roles().stream().filter(r->r.etiqueta().equals("Operador")).findFirst().orElseThrow().id();
        int rolAdmin=Sesion.exigir().idRol();
        rechazar(()->acceso.guardar(admin,"Admin",IntegracionDB.USUARIO_PRUEBA,0,new char[0],new char[0]));
        rechazar(()->acceso.guardar(admin,"Admin",IntegracionDB.USUARIO_PRUEBA,operador,new char[0],new char[0]));
        String usuario="operador_"+Long.toString(System.nanoTime(),36);
        acceso.guardar(0,"Operador ficticio",usuario,operador,clave(),clave());
        int id=acceso.listar().stream().filter(c->c.usuario().equals(usuario)).findFirst().orElseThrow().id();
        rechazar(()->acceso.guardar(0,"Duplicado",usuario,operador,clave(),clave()));
        char[] incorrecta="Clave-invalida-123!".toCharArray();rechazar(()->acceso.ingresar(usuario,incorrecta));
        exigir(incorrecta[0]=='\0',"Limpiar clave recibida");
        acceso.ingresar(usuario,clave());
        exigir(!Sesion.exigir().administrador(),"Sesion operador");
        exigir(!new ClienteService().listar().isEmpty(),"Operador consulta clientes");
        rechazar(acceso::listar);rechazar(()->new TarifaService().crear(new Tarifa()));
        rechazar(()->new EspacioService().crear(new Espacio()));
        rechazar(()->new AccesoDAO().guardar(id,0,"Intruso","intruso",rolAdmin,hash1));
        int vehiculo=new VehiculoService().listar().stream().filter(v->v.getIdTipo()==1).findFirst().orElseThrow().getIdVehiculo();
        int espacio=new CatalogoIngresoService().espaciosDisponibles(vehiculo).get(0).id();
        Ingreso i=ModulosIntegracionTest.ingreso(vehiculo,espacio);i.setIdUsuario(admin);
        IngresoService ingresos=new IngresoService();ingresos.registrarIngreso(i);
        Ingreso activo=ingresos.obtenerIngresoActivo(vehiculo);
        exigir(activo.getIdUsuario()==id,"Ignorar responsable manipulado: usar sesion");
        ingresos.registrarSalida(activo.getIdIngreso(),java.time.LocalDateTime.now(),ingresos.tarifasParaSalida(activo.getIdIngreso()).get(0).getIdTarifa(),1);
        acceso.cambiarClave(clave(),nueva(),nueva());rechazar(Sesion::exigir);
        rechazar(()->acceso.ingresar(usuario,clave()));acceso.ingresar(usuario,nueva());
        // Simula otro administrador que deshabilita esta cuenta mientras tiene sesion.
        new AccesoDAO().guardar(admin,id,"Operador ficticio",usuario,0,null);
        rechazar(()->new ClienteService().listar());rechazar(()->acceso.ingresar(usuario,nueva()));
        IntegracionDB.iniciarSesionPruebas();
        acceso.guardar(id,"Operador reactivado",usuario,operador,new char[0],new char[0]);
        acceso.ingresar(usuario,nueva());exigir(Sesion.exigir().habilitada(),"Reactivar conserva contraseña");
        new AccesoDAO().guardar(admin,id,"Operador reactivado",usuario,operador,hash1);
        rechazar(Sesion::exigir);acceso.ingresar(usuario,clave());
        Sesion.cerrar();rechazar(()->new VehiculoService().listar());
        IntegracionDB.iniciarSesionPruebas();
        AccesoService limitado=new AccesoService();
        for(int n=0;n<5;n++) rechazar(()->limitado.ingresar("no_existe",clave()));
        rechazar(()->limitado.ingresar(IntegracionDB.USUARIO_PRUEBA,IntegracionDB.CLAVE_PRUEBA.toCharArray()));
        IntegracionDB.iniciarSesionPruebas();
        System.out.println("OK: hashes, login, cierre, permisos Java/SQL, ultimo administrador, cuentas sin acceso, reactivacion, restablecimiento, limite de intentos y responsable automatico.");
    }
}
