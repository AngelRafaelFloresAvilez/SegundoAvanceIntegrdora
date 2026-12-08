package com.proyecto.servicio;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Las contraseñas no se guardan tal cual: se guarda un hash PBKDF2 (SHA-256) con sal aleatoria,
 * con el formato pbkdf2$iteraciones$sal$hash. Para validar el login se calcula el hash de lo que
 * escribió el usuario con la misma sal y se compara.
 */
public class Contrasenas {

    private static final String PREFIJO = "pbkdf2";
    private static final int ITERACIONES = 120000;
    private static final SecureRandom AZAR = new SecureRandom();

    public static String cifrar(String contrasena) {
        byte[] sal = new byte[16];
        AZAR.nextBytes(sal);
        byte[] hash = calcular(contrasena, sal, ITERACIONES);
        return PREFIJO + "$" + ITERACIONES + "$" + Base64.getEncoder().encodeToString(sal)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificar(String contrasena, String guardada) {
        if (contrasena == null || !estaCifrada(guardada)) {
            return false;
        }
        String[] partes = guardada.split("\\$");
        int iteraciones = Integer.parseInt(partes[1]);
        byte[] sal = Base64.getDecoder().decode(partes[2]);
        byte[] esperado = Base64.getDecoder().decode(partes[3]);
        return MessageDigest.isEqual(esperado, calcular(contrasena, sal, iteraciones));
    }

    public static boolean estaCifrada(String guardada) {
        return guardada != null && guardada.startsWith(PREFIJO + "$") && guardada.split("\\$").length == 4;
    }

    private static byte[] calcular(String contrasena, byte[] sal, int iteraciones) {
        try {
            PBEKeySpec spec = new PBEKeySpec(contrasena.toCharArray(), sal, iteraciones, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo cifrar la contraseña", e);
        }
    }
}
