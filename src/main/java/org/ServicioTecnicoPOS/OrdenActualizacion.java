package org.ServicioTecnicoPOS;

import java.math.BigDecimal;

public class OrdenActualizacion extends OrdenServicio {
    private final String versionPrevia;
    private String resultadoPruebaInstalacion;

    public OrdenActualizacion(String codigo, Cliente cliente,
                              String serieEquipo,
                              BigDecimal manoObraEstimada,
                              String versionPrevia) {
        super(codigo, cliente, serieEquipo, manoObraEstimada);

        if (versionPrevia == null
                || versionPrevia.trim().isEmpty()
                || versionPrevia.trim().length() > 30) {
            throw new IllegalArgumentException(
                    "La versión previa debe tener entre 1 y 30 caracteres.");
        }

        this.versionPrevia = versionPrevia.trim();
        this.resultadoPruebaInstalacion = "PENDIENTE";
    }

    public String getVersionPrevia() {
        return versionPrevia;
    }

    public String getResultadoPruebaInstalacion() {
        return resultadoPruebaInstalacion;
    }

    public void registrarResultadoInstalacion(String resultado) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(getEstado())) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para registrar la instalación.");
        }

        if (!"PENDIENTE".equals(resultado)
                && !"CORRECTA".equals(resultado)
                && !"REQUIERE_REINTENTO".equals(resultado)) {
            throw new IllegalArgumentException(
                    "El resultado debe ser PENDIENTE, CORRECTA o REQUIERE_REINTENTO.");
        }

        this.resultadoPruebaInstalacion = resultado;
    }

    @Override
    public BigDecimal calcularCostoEstimado() {
        return getManoObraEstimada();
    }
    @Override
    public void registrarActualizacion(String nombreAplicacion,
                                       String versionInstalada,
                                       String procedenciaAplicacion) {
        super.registrarActualizacion(
                nombreAplicacion,
                versionInstalada,
                procedenciaAplicacion
        );

        this.resultadoPruebaInstalacion = "PENDIENTE";
    }

}
