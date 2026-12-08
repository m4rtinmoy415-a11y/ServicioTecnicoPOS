package org.ServicioTecnicoPOS;

import java.math.BigDecimal;

public class Repuesto {
    private final String codigo;
    private final String nombre;
    private final String tipo;
    private final BigDecimal costoUnitario;

    public Repuesto(String codigo, String nombre, String tipo,
                    BigDecimal costoUnitario) {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El código del repuesto es obligatorio.");
        }

        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre del repuesto es obligatorio.");
        }

        if (!"CONECTOR_USB".equals(tipo)
                && !"PANTALLA".equals(tipo)
                && !"IMPRESORA".equals(tipo)
                && !"CARCASAS".equals(tipo)) {
            throw new IllegalArgumentException(
                    "El tipo debe ser CONECTOR_USB, PANTALLA, IMPRESORA o CARCASAS.");
        }

        if (costoUnitario == null
                || costoUnitario.compareTo(BigDecimal.ZERO) <= 0
                || costoUnitario.compareTo(new BigDecimal("60")) > 0) {
            throw new IllegalArgumentException(
                    "Indica un costo mayor que USD 0 y de hasta USD 60.");
        }

        this.codigo = codigo.trim();
        this.nombre = nombre.trim();
        this.tipo = tipo;
        this.costoUnitario = costoUnitario;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getTipo() {
        return tipo;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }
}