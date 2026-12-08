package org.ServicioTecnicoPOS;

import java.math.BigDecimal;
import java.time.LocalDate;

public abstract class OrdenServicio implements Cotizable {
    private final String codigo;
    private final LocalDate fechaIngreso;
    private final Cliente cliente;
    private final String serieEquipo;
    private final BigDecimal limiteRepuestosAplicado;

    private BigDecimal manoObraEstimada;
    private String estado;
    private String diagnostico;

    protected OrdenServicio(String codigo, Cliente cliente,
                            String serieEquipo,
                            BigDecimal manoObraEstimada) {
        if (codigo == null
                || !codigo.trim().matches("POS-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "El código de la orden debe tener el formato POS-0001.");
        }

        if (cliente == null) {
            throw new IllegalArgumentException(
                    "Debes asociar un cliente a la orden.");
        }

        if (serieEquipo == null
                || serieEquipo.trim().isEmpty()
                || serieEquipo.trim().length() > 40) {
            throw new IllegalArgumentException(
                    "La serie del equipo debe tener entre 1 y 40 caracteres.");
        }

        if (manoObraEstimada == null
                || manoObraEstimada.compareTo(BigDecimal.ZERO) < 0
                || manoObraEstimada.compareTo(new BigDecimal("500")) > 0) {
            throw new IllegalArgumentException(
                    "La mano de obra debe estar entre USD 0 y USD 500.");
        }

        this.codigo = codigo.trim();
        this.fechaIngreso = LocalDate.now();
        this.cliente = cliente;
        this.serieEquipo = serieEquipo.trim();
        this.limiteRepuestosAplicado = cliente.getLimiteRepuestos();
        this.manoObraEstimada = manoObraEstimada;
        this.estado = "RECIBIDA";
        this.diagnostico = "";
    }

    public String getCodigo() {
        return codigo;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public String getSerieEquipo() {
        return serieEquipo;
    }

    public BigDecimal getLimiteRepuestosAplicado() {
        return limiteRepuestosAplicado;
    }

    public BigDecimal getManoObraEstimada() {
        return manoObraEstimada;
    }

    public String getEstado() {
        return estado;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    @Override
    public abstract BigDecimal calcularCostoEstimado();

    public void verificarOrdenAbierta() {
        if ("CERRADA".equals(estado)) {
            throw new IllegalStateException(
                    "Una orden cerrada no puede editarse ni eliminarse.");
        }
    }

    public void iniciarDiagnostico() {
        verificarOrdenAbierta();

        if (!"RECIBIDA".equals(estado)) {
            throw new IllegalStateException(
                    "Solo puedes iniciar el diagnóstico de una orden recibida.");
        }

        estado = "EN_DIAGNOSTICO";
    }

    public void finalizarDiagnostico(String diagnostico) {
        verificarOrdenAbierta();

        if (!"EN_DIAGNOSTICO".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en diagnóstico para finalizar las pruebas.");
        }

        if (diagnostico == null
                || diagnostico.trim().isEmpty()
                || diagnostico.trim().length() > 250) {
            throw new IllegalArgumentException(
                    "El diagnóstico debe tener entre 1 y 250 caracteres.");
        }

        this.diagnostico = diagnostico.trim();
        estado = "EN_RESOLUCION";
    }
}
