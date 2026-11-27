package com.example.security;

import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** PBKDF2-HMAC-SHA256 con sal aleatoria por clave; nunca almacena texto plano. */
public final class Claves {
    private static final int ITERACIONES=600_000;
    private static final SecureRandom RANDOM=new SecureRandom();
    private Claves() {}
    public static void validar(char[] clave) {
        if(clave==null || clave.length<12 || clave.length>128)
            throw new IllegalArgumentException("La contraseña debe tener entre 12 y 128 caracteres. Puedes usar una frase.");
    }
    public static String crear(char[] clave) {
        validar(clave);byte[] sal=new byte[16];RANDOM.nextBytes(sal);
        return "PBKDF2$"+ITERACIONES+"$"+Base64.getEncoder().encodeToString(sal)+"$"
                +Base64.getEncoder().encodeToString(derivar(clave,sal,ITERACIONES));
    }
    public static boolean verificar(char[] clave,String almacenada) {
        if(clave==null || clave.length>128 || almacenada==null) return false;
        try {
            String[] p=almacenada.split("\\$");
            if(p.length!=4 || !p[0].equals("PBKDF2")) return false;
            int vueltas=Integer.parseInt(p[1]);
            if(vueltas<600_000 || vueltas>2_000_000) return false;
            byte[] sal=Base64.getDecoder().decode(p[2]), esperado=Base64.getDecoder().decode(p[3]);
            return sal.length==16 && esperado.length==32 && MessageDigest.isEqual(esperado,derivar(clave,sal,vueltas));
        } catch(IllegalArgumentException e) { return false; }
    }
    private static byte[] derivar(char[] clave,byte[] sal,int vueltas) {
        PBEKeySpec spec=new PBEKeySpec(clave,sal,vueltas,256);
        try {return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}
        catch(GeneralSecurityException e) {throw new IllegalStateException("No se pudo proteger la contraseña.",e);}
        finally {spec.clearPassword();}
    }
}
