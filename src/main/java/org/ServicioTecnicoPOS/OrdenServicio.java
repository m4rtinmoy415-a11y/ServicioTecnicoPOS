package org.ServicioTecnicoPOS;

import java.math.BigDecimal;
import java.time.LocalDate;

public abstract class OrdenServicio implements Cotizable {
    private final String codigo;
    private final LocalDate fechaIngreso;
    private final Cliente cliente;
    private String serieEquipo;
    private final BigDecimal limiteRepuestosAplicado;

    private BigDecimal manoObraEstimada;
    private String estado;
    private String diagnostico;

    private String nombreAplicacion = "";
    private String versionInstalada = "";
    private String procedenciaAplicacion = "";
    private boolean funcionamientoComprobado;

    private String resultadoCierre = "PENDIENTE";
    private String motivoBaja = "";
    private LocalDate fechaAvisoCliente;

    protected OrdenServicio(String codigo, Cliente cliente,
                            String serieEquipo,
                            BigDecimal manoObraEstimada) {
        this(codigo, cliente, serieEquipo, manoObraEstimada,
                LocalDate.now(),
                cliente == null ? null : cliente.getLimiteRepuestos(),
                "RECIBIDA", "", "", "", "", false,
                "PENDIENTE", "", null);
    }

    protected OrdenServicio(String codigo, Cliente cliente,
                            String serieEquipo,
                            BigDecimal manoObraEstimada,
                            LocalDate fechaIngreso,
                            BigDecimal limiteRepuestosAplicado,
                            String estado, String diagnostico,
                            String nombreAplicacion,
                            String versionInstalada,
                            String procedenciaAplicacion,
                            boolean funcionamientoComprobado,
                            String resultadoCierre,
                            String motivoBaja,
                            LocalDate fechaAvisoCliente) {
        if (codigo == null || !codigo.trim().matches("POS-[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "El código de la orden debe tener el formato POS-0001.");
        }

        if (cliente == null) {
            throw new IllegalArgumentException(
                    "Debes asociar un cliente a la orden.");
        }

        if (serieEquipo == null || serieEquipo.trim().isEmpty()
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

        if (fechaIngreso == null) {
            throw new IllegalArgumentException(
                    "La fecha de ingreso es obligatoria.");
        }

        if (limiteRepuestosAplicado == null
                || limiteRepuestosAplicado.compareTo(BigDecimal.ZERO) < 0
                || limiteRepuestosAplicado.compareTo(new BigDecimal("1000")) > 0) {
            throw new IllegalArgumentException(
                    "El límite de repuestos debe estar entre USD 0 y USD 1000.");
        }

        if (!"RECIBIDA".equals(estado)
                && !"EN_DIAGNOSTICO".equals(estado)
                && !"EN_RESOLUCION".equals(estado)
                && !"CERRADA".equals(estado)) {
            throw new IllegalArgumentException("El estado de la orden no es válido.");
        }

        diagnostico = diagnostico == null ? "" : diagnostico.trim();
        nombreAplicacion = nombreAplicacion == null ? "" : nombreAplicacion.trim();
        versionInstalada = versionInstalada == null ? "" : versionInstalada.trim();
        procedenciaAplicacion = procedenciaAplicacion == null
                ? "" : procedenciaAplicacion.trim();
        motivoBaja = motivoBaja == null ? "" : motivoBaja.trim();

        if (diagnostico.length() > 250
                || (("EN_RESOLUCION".equals(estado) || "CERRADA".equals(estado))
                && diagnostico.isEmpty())) {
            throw new IllegalArgumentException(
                    "El diagnóstico debe tener entre 1 y 250 caracteres "
                            + "desde la resolución.");
        }

        boolean tieneActualizacion = !nombreAplicacion.isEmpty()
                || !versionInstalada.isEmpty()
                || !procedenciaAplicacion.isEmpty()
                || funcionamientoComprobado;

        if (tieneActualizacion
                && (nombreAplicacion.isEmpty() || nombreAplicacion.length() > 80
                || versionInstalada.isEmpty() || versionInstalada.length() > 30
                || (!"CLIENTE".equals(procedenciaAplicacion)
                && !"DESARROLLO".equals(procedenciaAplicacion)))) {
            throw new IllegalArgumentException(
                    "Los datos de la actualización están incompletos o no son válidos.");
        }

        if (!motivoBaja.isEmpty()
                && !"IRREPARABLE".equals(motivoBaja)
                && !"PRESUPUESTO_EXCEDIDO".equals(motivoBaja)) {
            throw new IllegalArgumentException("El motivo de baja no es válido.");
        }

        boolean cerrada = "CERRADA".equals(estado);

        if ((!cerrada && !"PENDIENTE".equals(resultadoCierre))
                || (cerrada && !"ENTREGADO".equals(resultadoCierre)
                && !"BAJA".equals(resultadoCierre))) {
            throw new IllegalArgumentException(
                    "El resultado de cierre no coincide con el estado de la orden.");
        }

        if (cerrada && "ENTREGADO".equals(resultadoCierre)
                && !funcionamientoComprobado) {
            throw new IllegalArgumentException(
                    "Un equipo entregado debe tener su funcionamiento comprobado.");
        }

        if (cerrada && "BAJA".equals(resultadoCierre)
                && (motivoBaja.isEmpty() || fechaAvisoCliente == null)) {
            throw new IllegalArgumentException(
                    "Una baja debe incluir el motivo y la fecha de aviso al cliente.");
        }

        this.codigo = codigo.trim();
        this.cliente = cliente;
        this.serieEquipo = serieEquipo.trim();
        this.manoObraEstimada = manoObraEstimada;
        this.fechaIngreso = fechaIngreso;
        this.limiteRepuestosAplicado = limiteRepuestosAplicado;
        this.estado = estado;
        this.diagnostico = diagnostico;
        this.nombreAplicacion = nombreAplicacion;
        this.versionInstalada = versionInstalada;
        this.procedenciaAplicacion = procedenciaAplicacion;
        this.funcionamientoComprobado = funcionamientoComprobado;
        this.resultadoCierre = resultadoCierre;
        this.motivoBaja = motivoBaja;
        this.fechaAvisoCliente = fechaAvisoCliente;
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

    public String getNombreAplicacion() {
        return nombreAplicacion;
    }

    public String getVersionInstalada() {
        return versionInstalada;
    }

    public String getProcedenciaAplicacion() {
        return procedenciaAplicacion;
    }

    public boolean isFuncionamientoComprobado() {
        return funcionamientoComprobado;
    }

    public String getResultadoCierre() {
        return resultadoCierre;
    }

    public String getMotivoBaja() {
        return motivoBaja;
    }

    public LocalDate getFechaAvisoCliente() {
        return fechaAvisoCliente;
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

    public void registrarActualizacion(String nombreAplicacion,
                                       String versionInstalada,
                                       String procedenciaAplicacion) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para registrar la actualización.");
        }

        if (nombreAplicacion == null
                || nombreAplicacion.trim().isEmpty()
                || nombreAplicacion.trim().length() > 80) {
            throw new IllegalArgumentException(
                    "El nombre de la aplicación debe tener entre 1 y 80 caracteres.");
        }

        if (versionInstalada == null
                || versionInstalada.trim().isEmpty()
                || versionInstalada.trim().length() > 30) {
            throw new IllegalArgumentException(
                    "La versión instalada debe tener entre 1 y 30 caracteres.");
        }

        if (!"CLIENTE".equals(procedenciaAplicacion)
                && !"DESARROLLO".equals(procedenciaAplicacion)) {
            throw new IllegalArgumentException(
                    "La procedencia debe ser CLIENTE o DESARROLLO.");
        }

        this.nombreAplicacion = nombreAplicacion.trim();
        this.versionInstalada = versionInstalada.trim();
        this.procedenciaAplicacion = procedenciaAplicacion;
        this.funcionamientoComprobado = false;
    }

    public void registrarFuncionamiento(boolean funcionaCorrectamente) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para comprobar el funcionamiento.");
        }

        if (nombreAplicacion.isEmpty()
                || versionInstalada.isEmpty()
                || procedenciaAplicacion.isEmpty()) {
            throw new IllegalStateException(
                    "Debes registrar la actualización antes de comprobar el funcionamiento.");
        }

        this.funcionamientoComprobado = funcionaCorrectamente;
    }

    public void registrarDatosBaja(String motivo, LocalDate fechaAviso) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para registrar los datos de baja.");
        }

        if (!"IRREPARABLE".equals(motivo)
                && !"PRESUPUESTO_EXCEDIDO".equals(motivo)) {
            throw new IllegalArgumentException(
                    "El motivo debe ser IRREPARABLE o PRESUPUESTO_EXCEDIDO.");
        }

        if (fechaAviso == null) {
            throw new IllegalArgumentException(
                    "Debes registrar la fecha del aviso al cliente.");
        }

        this.motivoBaja = motivo;
        this.fechaAvisoCliente = fechaAviso;
    }

    protected final void cerrarComoEntregado() {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución antes de cerrar.");
        }

        if (nombreAplicacion.isEmpty()
                || versionInstalada.isEmpty()
                || procedenciaAplicacion.isEmpty()) {
            throw new IllegalStateException(
                    "Debes registrar la actualización antes de entregar el equipo.");
        }

        if (!funcionamientoComprobado) {
            throw new IllegalStateException(
                    "Debes comprobar el funcionamiento antes de entregar el equipo.");
        }

        resultadoCierre = "ENTREGADO";
        motivoBaja = "";
        fechaAvisoCliente = null;
        estado = "CERRADA";
    }

    protected final void cerrarComoBaja() {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(estado)) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución antes de cerrar.");
        }

        if (motivoBaja.isEmpty() || fechaAvisoCliente == null) {
            throw new IllegalStateException(
                    "Registra el motivo de la baja y la fecha del aviso al cliente antes de cerrar la orden.");
        }

        resultadoCierre = "BAJA";
        estado = "CERRADA";
    }

    public abstract void entregarEquipo();

    public void actualizarManoObraEstimada(BigDecimal manoObraEstimada) {
        verificarOrdenAbierta();

        if (manoObraEstimada == null
                || manoObraEstimada.compareTo(BigDecimal.ZERO) < 0
                || manoObraEstimada.compareTo(new BigDecimal("500")) > 0) {
            throw new IllegalArgumentException(
                    "La mano de obra debe estar entre USD 0 y USD 500.");
        }

        this.manoObraEstimada = manoObraEstimada;
    }

    public void actualizarSerieEquipo(String serieEquipo) {
        verificarOrdenAbierta();
        if (serieEquipo == null || serieEquipo.trim().isEmpty()
                || serieEquipo.trim().length() > 40) {
            throw new IllegalArgumentException(
                    "La serie del equipo debe tener entre 1 y 40 caracteres.");
        }
        if (!this.serieEquipo.equals(serieEquipo.trim())
                && !"RECIBIDA".equals(estado)) {
            throw new IllegalStateException(
                    "La serie solo se puede corregir antes de iniciar el diagnóstico.");
        }
        this.serieEquipo = serieEquipo.trim();
    }

    protected void invalidarFuncionamiento() {
        funcionamientoComprobado = false;
    }

    public void actualizarDiagnostico(String diagnostico) {
        verificarOrdenAbierta();

        if ("RECIBIDA".equals(estado)) {
            throw new IllegalStateException(
                    "Debes iniciar el diagnóstico antes de registrarlo.");
        }

        if (diagnostico == null
                || diagnostico.trim().isEmpty()
                || diagnostico.trim().length() > 250) {
            throw new IllegalArgumentException(
                    "El diagnóstico debe tener entre 1 y 250 caracteres.");
        }

        this.diagnostico = diagnostico.trim();
    }
}
