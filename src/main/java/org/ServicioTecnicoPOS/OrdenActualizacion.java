package org.ServicioTecnicoPOS;

import java.math.BigDecimal;
import java.time.LocalDate;

public class OrdenActualizacion extends OrdenServicio {
    private String versionPrevia;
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

    // Recuperación histórica: asigna los datos sin volver a ejecutar el flujo de edición.
    public OrdenActualizacion(String codigo, Cliente cliente, String serieEquipo,
                              BigDecimal manoObraEstimada, LocalDate fechaIngreso,
                              BigDecimal limiteRepuestosAplicado, String estado,
                              String diagnostico, String nombreAplicacion,
                              String versionInstalada, String procedenciaAplicacion,
                              boolean funcionamientoComprobado, String resultadoCierre,
                              String motivoBaja, LocalDate fechaAvisoCliente,
                              String versionPrevia, String resultadoPruebaInstalacion) {
        super(codigo, cliente, serieEquipo, manoObraEstimada, fechaIngreso,
                limiteRepuestosAplicado, estado, diagnostico, nombreAplicacion,
                versionInstalada, procedenciaAplicacion, funcionamientoComprobado,
                resultadoCierre, motivoBaja, fechaAvisoCliente);
        if (versionPrevia == null || versionPrevia.trim().isEmpty()
                || versionPrevia.trim().length() > 30) {
            throw new IllegalArgumentException("La versión previa debe tener entre 1 y 30 caracteres.");
        }
        validarResultado(resultadoPruebaInstalacion);
        if ("ENTREGADO".equals(resultadoCierre)
                && !"CORRECTA".equals(resultadoPruebaInstalacion)) {
            throw new IllegalArgumentException("Una orden entregada debe tener instalación CORRECTA.");
        }
        this.versionPrevia = versionPrevia.trim();
        this.resultadoPruebaInstalacion = resultadoPruebaInstalacion;
    }

    private void validarResultado(String resultado) {
        if (!"PENDIENTE".equals(resultado) && !"CORRECTA".equals(resultado)
                && !"REQUIERE_REINTENTO".equals(resultado)) {
            throw new IllegalArgumentException(
                    "El resultado debe ser PENDIENTE, CORRECTA o REQUIERE_REINTENTO.");
        }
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

        validarResultado(resultado);
        if (getNombreAplicacion().isEmpty()) {
            throw new IllegalStateException("Registra la actualización antes del resultado de instalación.");
        }

        this.resultadoPruebaInstalacion = resultado;
        if (!"CORRECTA".equals(resultado)) {
            invalidarFuncionamiento();
        }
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

    public void entregarEquipo() {
        verificarOrdenAbierta();

        if (!"CORRECTA".equals(resultadoPruebaInstalacion)) {
            throw new IllegalStateException(
                    "La prueba de instalación debe estar CORRECTA antes de entregar el equipo.");
        }

        super.cerrarComoEntregado();
    }

    public void actualizarVersionPrevia(String versionPrevia) {
        verificarOrdenAbierta();

        if (versionPrevia == null
                || versionPrevia.trim().isEmpty()
                || versionPrevia.trim().length() > 30) {
            throw new IllegalArgumentException(
                    "La versión previa debe tener entre 1 y 30 caracteres.");
        }

        if (!this.versionPrevia.equals(versionPrevia.trim())) {
            resultadoPruebaInstalacion = "PENDIENTE";
            invalidarFuncionamiento();
        }
        this.versionPrevia = versionPrevia.trim();
    }

}
