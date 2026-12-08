package org.ServicioTecnicoPOS;

import java.math.BigDecimal;

public class Cliente {
    private final String codigo;
    private final String nombre;
    private final BigDecimal limiteRepuestos;

    public Cliente(String codigo, String nombre,
                   BigDecimal limiteRepuestos) {
        if (codigo == null
                || !codigo.trim().matches("CLI-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "El código del cliente debe tener el formato CLI-0001.");
        }

        if (nombre == null
                || nombre.trim().isEmpty()
                || nombre.trim().length() > 80) {
            throw new IllegalArgumentException(
                    "El nombre del cliente debe tener entre 1 y 80 caracteres.");
        }

        if (limiteRepuestos == null
                || limiteRepuestos.compareTo(BigDecimal.ZERO) < 0
                || limiteRepuestos.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException(
                    "El límite de repuestos debe estar entre USD 0 y USD 1000.");
        }

        this.codigo = codigo.trim();
        this.nombre = nombre.trim();
        this.limiteRepuestos = limiteRepuestos;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public BigDecimal getLimiteRepuestos() {
        return limiteRepuestos;
    }
}