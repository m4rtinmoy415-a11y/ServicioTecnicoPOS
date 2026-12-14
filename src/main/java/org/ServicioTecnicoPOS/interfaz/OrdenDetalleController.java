package org.ServicioTecnicoPOS.interfaz;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.ServicioTecnicoPOS.*;
import org.ServicioTecnicoPOS.persistencia.ServicioTecnicoRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

public class OrdenDetalleController {
    @FXML private BorderPane raiz;
    @FXML private Label titulo;
    @FXML private Label cliente;
    @FXML private Label estado;
    @FXML private Label equipo;
    @FXML private Label limite;
    @FXML private Label costoRepuestos;
    @FXML private Label manoObra;
    @FXML private Label total;
    @FXML private Label aviso;
    @FXML private TextArea diagnostico;
    @FXML private Button iniciarBoton;
    @FXML private Button diagnosticoBoton;
    @FXML private Button finalizarBoton;
    @FXML private VBox datosHardware;
    @FXML private Label falla;
    @FXML private ComboBox<String> reparabilidad;
    @FXML private Button reparabilidadBoton;
    @FXML private Tab repuestosTab;
    @FXML private ComboBox<Repuesto> catalogo;
    @FXML private ListView<Repuesto> repuestos;
    @FXML private Button agregarBoton;
    @FXML private Button quitarBoton;
    @FXML private TextField aplicacion;
    @FXML private TextField version;
    @FXML private ComboBox<String> procedencia;
    @FXML private Button actualizacionBoton;
    @FXML private VBox datosInstalacion;
    @FXML private Label versionAnterior;
    @FXML private ComboBox<String> instalacion;
    @FXML private Button instalacionBoton;
    @FXML private CheckBox funcionamiento;
    @FXML private Button funcionamientoBoton;
    @FXML private Button entregarBoton;
    @FXML private VBox datosBaja;
    @FXML private ComboBox<String> motivoBaja;
    @FXML private DatePicker fechaAviso;
    @FXML private Button bajaBoton;
    @FXML private Label cierre;
    @FXML private Label mensaje;
    @FXML private ProgressIndicator progreso;

    private OrdenServicio orden;
    private Runnable alGuardar;
    private final ServicioTecnicoRepository repositorio = new ServicioTecnicoRepository();

    @FXML
    private void initialize() {
        reparabilidad.setItems(FXCollections.observableArrayList("PENDIENTE", "REPARABLE", "IRREPARABLE"));
        procedencia.setItems(FXCollections.observableArrayList("CLIENTE", "DESARROLLO"));
        instalacion.setItems(FXCollections.observableArrayList("PENDIENTE", "CORRECTA", "REQUIERE_REINTENTO"));
        motivoBaja.setItems(FXCollections.observableArrayList("IRREPARABLE", "PRESUPUESTO_EXCEDIDO"));
        catalogo.setConverter(new StringConverter<>() {
            public String toString(Repuesto r) { return descripcion(r); }
            public Repuesto fromString(String valor) { return null; }
        });
        repuestos.setCellFactory(lista -> new ListCell<>() {
            protected void updateItem(Repuesto r, boolean vacia) {
                super.updateItem(r, vacia);
                setText(vacia || r == null ? null : descripcion(r));
            }
        });
        repuestos.setPlaceholder(new Label("Todavía no se agregaron repuestos."));
        repuestos.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> {
            if (orden != null) quitarBoton.setDisable(!"EN_RESOLUCION".equals(orden.getEstado()) || b == null);
        });
    }

    private String descripcion(Repuesto r) {
        return r == null ? "" : r.getCodigo() + " · " + r.getNombre() + " · " + Vista.dinero(r.getCostoUnitario());
    }

    public void configurar(OrdenServicio orden, List<Repuesto> repuestosCatalogo, Runnable alGuardar) {
        this.orden = orden;
        this.alGuardar = alGuardar;
        catalogo.setItems(FXCollections.observableArrayList(repuestosCatalogo));
        if (!repuestosCatalogo.isEmpty()) catalogo.setValue(repuestosCatalogo.getFirst());
        mostrar();
    }

    private void mostrar() {
        boolean hardware = orden instanceof OrdenHardware;
        boolean recibida = "RECIBIDA".equals(orden.getEstado());
        boolean enDiagnostico = "EN_DIAGNOSTICO".equals(orden.getEstado());
        boolean resolucion = "EN_RESOLUCION".equals(orden.getEstado());
        boolean cerrada = "CERRADA".equals(orden.getEstado());
        titulo.setText(orden.getCodigo() + " · " + (hardware ? "Hardware" : "Actualización"));
        cliente.setText(orden.getCliente().getNombre() + " · " + orden.getCliente().getCodigo());
        estado.setText(Vista.texto(orden.getEstado()));
        equipo.setText("Serie: " + orden.getSerieEquipo() + " · Ingreso: "
                + orden.getFechaIngreso().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        limite.setText(Vista.dinero(orden.getLimiteRepuestosAplicado()));
        costoRepuestos.setText(Vista.dinero(hardware ? ((OrdenHardware) orden).calcularCostoRepuestos() : java.math.BigDecimal.ZERO));
        manoObra.setText(Vista.dinero(orden.getManoObraEstimada()));
        total.setText(Vista.dinero(orden.calcularCostoEstimado()));
        diagnostico.setText(orden.getDiagnostico());
        diagnostico.setDisable(recibida || cerrada);
        iniciarBoton.setDisable(!recibida);
        diagnosticoBoton.setDisable(!enDiagnostico && !resolucion);
        finalizarBoton.setDisable(!enDiagnostico);
        datosHardware.setVisible(hardware);
        datosHardware.setManaged(hardware);
        repuestosTab.setDisable(!hardware);
        datosInstalacion.setVisible(!hardware);
        datosInstalacion.setManaged(!hardware);
        datosBaja.setVisible(hardware);
        datosBaja.setManaged(hardware);
        boolean puedeEntregar = resolucion && orden.isFuncionamientoComprobado()
                && !orden.getNombreAplicacion().isEmpty();
        if (orden instanceof OrdenHardware h) {
            falla.setText("Falla registrada: " + Vista.texto(h.getFallaDetectada()));
            reparabilidad.setValue(h.getReparabilidad());
            reparabilidad.setDisable(!enDiagnostico && !resolucion);
            reparabilidadBoton.setDisable(!enDiagnostico && !resolucion);
            repuestos.getItems().setAll(h.getRepuestos());
            agregarBoton.setDisable(!resolucion || !"REPARABLE".equals(h.getReparabilidad()));
            catalogo.setDisable(agregarBoton.isDisable());
            quitarBoton.setDisable(!resolucion || repuestos.getSelectionModel().getSelectedItem() == null);
            motivoBaja.setValue(orden.getMotivoBaja().isEmpty()
                    ? ("IRREPARABLE".equals(h.getReparabilidad()) ? "IRREPARABLE"
                    : h.superaPresupuesto() ? "PRESUPUESTO_EXCEDIDO" : null) : orden.getMotivoBaja());
            motivoBaja.setDisable(!resolucion);
            fechaAviso.setValue(orden.getFechaAvisoCliente() == null ? LocalDate.now() : orden.getFechaAvisoCliente());
            fechaAviso.setDisable(!resolucion);
            bajaBoton.setDisable(!resolucion || "PENDIENTE".equals(h.getReparabilidad())
                    || !("IRREPARABLE".equals(h.getReparabilidad()) || h.superaPresupuesto()));
            puedeEntregar &= "REPARABLE".equals(h.getReparabilidad()) && !h.superaPresupuesto();
            aviso.setText(h.superaPresupuesto() ? "Los repuestos superan el presupuesto aplicado. Corresponde registrar la baja y avisar al cliente."
                    : "IRREPARABLE".equals(h.getReparabilidad()) ? "Equipo irreparable. Registra la baja y el aviso al cliente."
                    : "La entrega requiere equipo reparable, repuestos dentro del límite, actualización y funcionamiento comprobado.");
        } else if (orden instanceof OrdenActualizacion a) {
            versionAnterior.setText("Versión previa: " + a.getVersionPrevia());
            instalacion.setValue(a.getResultadoPruebaInstalacion());
            instalacion.setDisable(!resolucion || orden.getNombreAplicacion().isEmpty());
            instalacionBoton.setDisable(instalacion.isDisable());
            puedeEntregar &= "CORRECTA".equals(a.getResultadoPruebaInstalacion());
            aviso.setText("La entrega requiere actualización registrada, instalación CORRECTA y funcionamiento comprobado.");
        }
        aplicacion.setText(orden.getNombreAplicacion());
        version.setText(orden.getVersionInstalada());
        procedencia.setValue(orden.getProcedenciaAplicacion().isEmpty() ? "CLIENTE" : orden.getProcedenciaAplicacion());
        aplicacion.setDisable(!resolucion);
        version.setDisable(!resolucion);
        procedencia.setDisable(!resolucion);
        actualizacionBoton.setDisable(!resolucion);
        funcionamiento.setSelected(orden.isFuncionamientoComprobado());
        funcionamiento.setDisable(!resolucion || orden.getNombreAplicacion().isEmpty());
        funcionamientoBoton.setDisable(funcionamiento.isDisable());
        entregarBoton.setDisable(!puedeEntregar);
        cierre.setText(cerrada ? "Cierre: " + Vista.texto(orden.getResultadoCierre())
                + ("BAJA".equals(orden.getResultadoCierre()) ? " · " + Vista.texto(orden.getMotivoBaja())
                + " · Aviso: " + orden.getFechaAvisoCliente().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "")
                + ". Esta orden está protegida contra modificaciones."
                : "Las acciones guardan directamente en Oracle. Los estados solo avanzan una etapa.");
    }

    private void cambiar(Consumer<OrdenServicio> cambio) {
        String codigo = orden.getCodigo();
        Tareas.ejecutar(raiz, mensaje, progreso, "Guardando y recuperando la orden en Oracle…", () -> {
            OrdenServicio actual = repositorio.buscarOrden(codigo);
            if (actual == null) throw new IllegalStateException("La orden ya no existe. Actualiza la tabla.");
            cambio.accept(actual);
            repositorio.actualizarOrden(actual);
            return repositorio.buscarOrden(codigo);
        }, actual -> {
            if (actual == null) { mensaje.setText("La orden ya no existe. Cierra esta ventana y actualiza la tabla."); return; }
            orden = actual;
            mostrar();
            alGuardar.run();
            mensaje.setText("Cambios guardados en Oracle.");
        });
    }

    @FXML private void iniciarDiagnostico() { cambiar(OrdenServicio::iniciarDiagnostico); }
    @FXML private void guardarDiagnostico() {
        String texto = diagnostico.getText();
        cambiar(o -> o.actualizarDiagnostico(texto));
    }
    @FXML private void finalizarDiagnostico() {
        String texto = diagnostico.getText();
        cambiar(o -> o.finalizarDiagnostico(texto));
    }
    @FXML private void guardarReparabilidad() {
        String valor = reparabilidad.getValue();
        cambiar(o -> ((OrdenHardware) o).registrarReparabilidad(valor));
    }
    @FXML private void agregarRepuesto() {
        Repuesto elegido = catalogo.getValue();
        cambiar(o -> ((OrdenHardware) o).agregarRepuesto(elegido));
    }
    @FXML private void quitarRepuesto() {
        Repuesto elegido = repuestos.getSelectionModel().getSelectedItem();
        if (elegido != null) cambiar(o -> ((OrdenHardware) o).quitarRepuesto(elegido.getTipo()));
    }
    @FXML private void guardarActualizacion() {
        String nombre = aplicacion.getText();
        String versionNueva = version.getText();
        String origen = procedencia.getValue();
        cambiar(o -> o.registrarActualizacion(nombre, versionNueva, origen));
    }
    @FXML private void guardarInstalacion() {
        String resultado = instalacion.getValue();
        cambiar(o -> ((OrdenActualizacion) o).registrarResultadoInstalacion(resultado));
    }
    @FXML private void guardarFuncionamiento() {
        boolean correcto = funcionamiento.isSelected();
        cambiar(o -> o.registrarFuncionamiento(correcto));
    }
    @FXML private void entregar() {
        if (Vista.confirmar(raiz.getScene().getWindow(), "Entregar " + orden.getCodigo(),
                "Se cerrará la orden como ENTREGADO. Después no podrá editarse ni eliminarse.")) {
            cambiar(OrdenServicio::entregarEquipo);
        }
    }
    @FXML private void darDeBaja() {
        String motivo = motivoBaja.getValue();
        LocalDate fecha = fechaAviso.getValue();
        if (Vista.confirmar(raiz.getScene().getWindow(), "Dar de baja " + orden.getCodigo(),
                "Confirma que se avisó al cliente. La orden se cerrará como BAJA y quedará protegida.")) {
            cambiar(o -> {
                o.registrarDatosBaja(motivo, fecha);
                ((OrdenHardware) o).darDeBaja();
            });
        }
    }
    @FXML private void cerrar() { ((Stage) raiz.getScene().getWindow()).close(); }
    public boolean isOcupado() { return raiz.isDisable(); }
}
