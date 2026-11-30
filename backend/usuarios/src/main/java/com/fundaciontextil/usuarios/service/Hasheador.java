package com.fundaciontextil.usuarios.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Hasheador {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 120_000;
    private static final int LARGO_HASH_BITS = 256;
    private static final int LARGO_SAL_BYTES = 16;
    private static final String SAL_RUT = "fundacion-textil-circular-rut-v1";
    private static final SecureRandom AZAR = new SecureRandom();

    private Hasheador() {
    }

    public static String generarSal() {
        byte[] bytes = new byte[LARGO_SAL_BYTES];
        AZAR.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static String hashClave(String clave, String sal) {
        return pbkdf2(clave, sal.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean claveCoincide(String clave, String sal, String hashGuardado) {
        return MessageDigest.isEqual(
                hashClave(clave, sal).getBytes(StandardCharsets.UTF_8),
                hashGuardado.getBytes(StandardCharsets.UTF_8));
    }

    public static String hashRut(String rut) {
        return pbkdf2(Rut.normalizar(rut), SAL_RUT.getBytes(StandardCharsets.UTF_8));
    }

    private static String pbkdf2(String texto, byte[] sal) {
        PBEKeySpec especificacion = new PBEKeySpec(texto.toCharArray(), sal, ITERACIONES, LARGO_HASH_BITS);
        try {
            byte[] bytes = SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).getEncoded();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            especificacion.clearPassword();
        }
    }
}
