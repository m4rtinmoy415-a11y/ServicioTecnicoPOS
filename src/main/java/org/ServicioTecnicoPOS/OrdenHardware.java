package org.ServicioTecnicoPOS;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrdenHardware extends OrdenServicio {
    private String fallaDetectada;
    private String reparabilidad;
    private final List<Repuesto> repuestos;

    public OrdenHardware(String codigo, Cliente cliente,
                         String serieEquipo,
                         BigDecimal manoObraEstimada,
                         String fallaDetectada) {
        super(codigo, cliente, serieEquipo, manoObraEstimada);

        if (!"CARCASA".equals(fallaDetectada)
                && !"PANTALLA".equals(fallaDetectada)
                && !"CONECTOR_USB".equals(fallaDetectada)
                && !"IMPRESORA".equals(fallaDetectada)
                && !"OTRA".equals(fallaDetectada)) {
            throw new IllegalArgumentException(
                    "La falla debe ser CARCASA, PANTALLA, CONECTOR_USB, IMPRESORA u OTRA.");
        }

        this.fallaDetectada = fallaDetectada;
        this.reparabilidad = "PENDIENTE";
        this.repuestos = new ArrayList<>();
    }

    public String getFallaDetectada() {
        return fallaDetectada;
    }

    // Recuperación directa, incluso de órdenes cerradas, sin llamar a sus mutadores.
    public OrdenHardware(String codigo, Cliente cliente, String serieEquipo,
                         BigDecimal manoObraEstimada, LocalDate fechaIngreso,
                         BigDecimal limiteRepuestosAplicado, String estado,
                         String diagnostico, String nombreAplicacion,
                         String versionInstalada, String procedenciaAplicacion,
                         boolean funcionamientoComprobado, String resultadoCierre,
                         String motivoBaja, LocalDate fechaAvisoCliente,
                         String fallaDetectada, String reparabilidad, List<Repuesto> repuestos) {
        super(codigo, cliente, serieEquipo, manoObraEstimada, fechaIngreso,
                limiteRepuestosAplicado, estado, diagnostico, nombreAplicacion,
                versionInstalada, procedenciaAplicacion, funcionamientoComprobado,
                resultadoCierre, motivoBaja, fechaAvisoCliente);
        validarFalla(fallaDetectada);
        if (!"PENDIENTE".equals(reparabilidad) && !"REPARABLE".equals(reparabilidad)
                && !"IRREPARABLE".equals(reparabilidad)) {
            throw new IllegalArgumentException("La reparabilidad almacenada no es válida.");
        }
        this.fallaDetectada = fallaDetectada;
        this.reparabilidad = reparabilidad;
        this.repuestos = new ArrayList<>();
        if (repuestos != null) {
            for (Repuesto repuesto : repuestos) {
                if (repuesto == null || this.repuestos.stream()
                        .anyMatch(r -> r.getTipo().equals(repuesto.getTipo()))) {
                    throw new IllegalArgumentException("Solo se admite un repuesto por tipo.");
                }
                this.repuestos.add(repuesto);
            }
        }
        if ("ENTREGADO".equals(resultadoCierre)
                && (!"REPARABLE".equals(reparabilidad) || superaPresupuesto())) {
            throw new IllegalArgumentException("El hardware entregado debe ser reparable y estar dentro del presupuesto.");
        }
        if ("BAJA".equals(resultadoCierre)
                && !("IRREPARABLE".equals(motivoBaja) && "IRREPARABLE".equals(reparabilidad))
                && !("PRESUPUESTO_EXCEDIDO".equals(motivoBaja) && superaPresupuesto())) {
            throw new IllegalArgumentException("La baja almacenada no coincide con el diagnóstico o el presupuesto.");
        }
    }

    private void validarFalla(String falla) {
        if (!"CARCASA".equals(falla) && !"PANTALLA".equals(falla)
                && !"CONECTOR_USB".equals(falla) && !"IMPRESORA".equals(falla)
                && !"OTRA".equals(falla)) {
            throw new IllegalArgumentException(
                    "La falla debe ser CARCASA, PANTALLA, CONECTOR_USB, IMPRESORA u OTRA.");
        }
    }

    public String getReparabilidad() {
        return reparabilidad;
    }

    public List<Repuesto> getRepuestos() {
        return new ArrayList<>(repuestos);
    }

    public void registrarReparabilidad(String reparabilidad) {
        verificarOrdenAbierta();

        if (!"EN_DIAGNOSTICO".equals(getEstado())
                && !"EN_RESOLUCION".equals(getEstado())) {
            throw new IllegalStateException(
                    "Debes iniciar el diagnóstico antes de registrar la reparabilidad.");
        }

        if (!"PENDIENTE".equals(reparabilidad)
                && !"REPARABLE".equals(reparabilidad)
                && !"IRREPARABLE".equals(reparabilidad)) {
            throw new IllegalArgumentException(
                    "La reparabilidad debe ser PENDIENTE, REPARABLE o IRREPARABLE.");
        }

        if (!this.reparabilidad.equals(reparabilidad)) {
            invalidarFuncionamiento();
        }
        this.reparabilidad = reparabilidad;
    }

    public void agregarRepuesto(Repuesto repuesto) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(getEstado())) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para presupuestar repuestos.");
        }

        if (!"REPARABLE".equals(reparabilidad)) {
            throw new IllegalStateException(
                    "El equipo debe estar registrado como reparable.");
        }

        if (repuesto == null) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un repuesto del catálogo.");
        }

        for (Repuesto existente : repuestos) {
            if (existente.getTipo().equals(repuesto.getTipo())) {
                throw new IllegalArgumentException(
                        "La orden ya tiene un repuesto del tipo "
                                + repuesto.getTipo() + ".");
            }
        }

        repuestos.add(repuesto);

        if (!getNombreAplicacion().isEmpty()) {
            registrarFuncionamiento(false);
        }
    }

    public BigDecimal calcularCostoRepuestos() {
        BigDecimal total = BigDecimal.ZERO;

        for (Repuesto repuesto : repuestos) {
            total = total.add(repuesto.getCostoUnitario());
        }

        return total;
    }

    public boolean superaPresupuesto() {
        return calcularCostoRepuestos()
                .compareTo(getLimiteRepuestosAplicado()) > 0;
    }

    @Override
    public BigDecimal calcularCostoEstimado() {
        return getManoObraEstimada().add(calcularCostoRepuestos());
    }

    public void entregarEquipo() {
        verificarOrdenAbierta();

        if (!"REPARABLE".equals(reparabilidad)) {
            throw new IllegalStateException(
                    "El equipo debe estar registrado como reparable para entregarlo.");
        }

        if (superaPresupuesto()) {
            throw new IllegalStateException(
                    "Los repuestos superan el presupuesto contractual; corresponde registrar la baja.");
        }

        super.cerrarComoEntregado();
    }

    public void darDeBaja() {
        verificarOrdenAbierta();

        if ("PENDIENTE".equals(reparabilidad)) {
            throw new IllegalStateException(
                    "Debes determinar la reparabilidad antes de dar de baja el equipo.");
        }

        String motivo = getMotivoBaja();

        if ("IRREPARABLE".equals(motivo)) {
            if (!"IRREPARABLE".equals(reparabilidad)) {
                throw new IllegalStateException(
                        "El motivo de baja no coincide con la reparabilidad registrada.");
            }
        } else if ("PRESUPUESTO_EXCEDIDO".equals(motivo)) {
            if (!superaPresupuesto()) {
                throw new IllegalStateException(
                        "Los repuestos no superan el presupuesto contractual.");
            }
        } else {
            throw new IllegalStateException(
                    "Debes registrar un motivo de baja válido.");
        }

        super.cerrarComoBaja();
    }

    public void quitarRepuesto(String tipo) {
        verificarOrdenAbierta();

        if (!"EN_RESOLUCION".equals(getEstado())) {
            throw new IllegalStateException(
                    "La orden debe estar en resolución para modificar los repuestos.");
        }

        if (tipo == null || tipo.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes indicar el tipo de repuesto que deseas quitar.");
        }

        for (int i = 0; i < repuestos.size(); i++) {
            if (repuestos.get(i).getTipo().equals(tipo.trim())) {
                repuestos.remove(i);

                if (!getNombreAplicacion().isEmpty()) {
                    registrarFuncionamiento(false);
                }

                return;
            }
        }

        throw new IllegalArgumentException(
                "La orden no contiene un repuesto del tipo indicado.");
    }

    public void actualizarFallaDetectada(String fallaDetectada) {
        verificarOrdenAbierta();

        if (!"CARCASA".equals(fallaDetectada)
                && !"PANTALLA".equals(fallaDetectada)
                && !"CONECTOR_USB".equals(fallaDetectada)
                && !"IMPRESORA".equals(fallaDetectada)
                && !"OTRA".equals(fallaDetectada)) {
            throw new IllegalArgumentException(
                    "La falla debe ser CARCASA, PANTALLA, CONECTOR_USB, IMPRESORA u OTRA.");
        }

        if (!this.fallaDetectada.equals(fallaDetectada)) {
            invalidarFuncionamiento();
        }
        this.fallaDetectada = fallaDetectada;
    }
}
