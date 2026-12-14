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

import java.math.BigDecimal;
import java.util.List;

public class OrdenFormularioController {
    @FXML private BorderPane raiz;
    @FXML private Label titulo;
    @FXML private Label descripcion;
    @FXML private TextField codigo;
    @FXML private ComboBox<String> tipo;
    @FXML private ComboBox<Cliente> cliente;
    @FXML private CheckBox nuevoCliente;
    @FXML private VBox datosCliente;
    @FXML private TextField codigoCliente;
    @FXML private TextField nombreCliente;
    @FXML private TextField limiteCliente;
    @FXML private TextField serie;
    @FXML private TextField manoObra;
    @FXML private VBox datosActualizacion;
    @FXML private TextField versionPrevia;
    @FXML private VBox datosHardware;
    @FXML private ComboBox<String> falla;
    @FXML private Label presupuesto;
    @FXML private Label mensaje;
    @FXML private ProgressIndicator progreso;

    private OrdenServicio orden;
    private Runnable alGuardar;
    private final ServicioTecnicoRepository repositorio = new ServicioTecnicoRepository();

    @FXML
    private void initialize() {
        tipo.setItems(FXCollections.observableArrayList("ACTUALIZACION", "HARDWARE"));
        tipo.setValue("ACTUALIZACION");
        tipo.setConverter(new StringConverter<>() {
            public String toString(String valor) { return Vista.texto(valor); }
            public String fromString(String valor) { return valor; }
        });
        falla.setItems(FXCollections.observableArrayList("CONECTOR_USB", "PANTALLA", "IMPRESORA", "CARCASA", "OTRA"));
        falla.setValue("OTRA");
        cliente.setConverter(new StringConverter<>() {
            public String toString(Cliente valor) {
                return valor == null ? "" : valor.getCodigo() + " · " + valor.getNombre();
            }
            public Cliente fromString(String valor) { return null; }
        });
        tipo.valueProperty().addListener((obs, a, b) -> actualizarCampos());
        nuevoCliente.selectedProperty().addListener((obs, a, b) -> actualizarCampos());
        cliente.valueProperty().addListener((obs, a, b) -> actualizarPresupuesto());
        limiteCliente.textProperty().addListener((obs, a, b) -> actualizarPresupuesto());
        actualizarCampos();
    }

    public void configurar(OrdenServicio orden, List<Cliente> clientes, Runnable alGuardar) {
        this.orden = orden;
        this.alGuardar = alGuardar;
        cliente.setItems(FXCollections.observableArrayList(clientes));
        if (orden == null) {
            if (!clientes.isEmpty()) cliente.setValue(clientes.getFirst());
            else nuevoCliente.setSelected(true);
        } else {
            titulo.setText("Editar " + orden.getCodigo());
            descripcion.setText("Corrige los datos de la orden. Se conservarán su código, estado y seguimiento.");
            codigo.setText(orden.getCodigo());
            codigo.setDisable(true);
            tipo.setValue(orden instanceof OrdenHardware ? "HARDWARE" : "ACTUALIZACION");
            tipo.setDisable(true);
            cliente.setValue(clientes.stream().filter(c -> c.getCodigo().equals(orden.getCliente().getCodigo()))
                    .findFirst().orElse(orden.getCliente()));
            cliente.setDisable(true);
            nuevoCliente.setVisible(false);
            nuevoCliente.setManaged(false);
            serie.setText(orden.getSerieEquipo());
            serie.setDisable(!"RECIBIDA".equals(orden.getEstado()));
            manoObra.setText(orden.getManoObraEstimada().toPlainString());
            if (orden instanceof OrdenActualizacion actualizacion) versionPrevia.setText(actualizacion.getVersionPrevia());
            if (orden instanceof OrdenHardware hardware) falla.setValue(hardware.getFallaDetectada());
        }
        actualizarCampos();
    }

    private void actualizarCampos() {
        boolean nuevo = nuevoCliente.isSelected() && orden == null;
        datosCliente.setVisible(nuevo);
        datosCliente.setManaged(nuevo);
        cliente.setDisable(nuevo || orden != null);
        boolean hardware = "HARDWARE".equals(tipo.getValue());
        datosHardware.setVisible(hardware);
        datosHardware.setManaged(hardware);
        datosActualizacion.setVisible(!hardware);
        datosActualizacion.setManaged(!hardware);
        actualizarPresupuesto();
    }

    private void actualizarPresupuesto() {
        if (orden != null) {
            presupuesto.setText("Presupuesto contractual aplicado: " + Vista.dinero(orden.getLimiteRepuestosAplicado())
                    + ". Se conserva el valor histórico.");
        } else if (nuevoCliente.isSelected()) {
            presupuesto.setText("El límite del cliente nuevo se aplicará a esta orden (solo repuestos).");
        } else {
            presupuesto.setText(cliente.getValue() == null ? "Selecciona un cliente."
                    : "Presupuesto contractual aplicado: " + Vista.dinero(cliente.getValue().getLimiteRepuestos())
                    + " · Solo repuestos; mano de obra por separado.");
        }
    }

    @FXML
    private void guardar() {
        try {
            Cliente nuevo = null;
            OrdenServicio aGuardar;
            BigDecimal importe = Vista.importe(manoObra.getText());
            String serieNueva = serie.getText();
            String versionAnterior = versionPrevia.getText();
            String fallaNueva = falla.getValue();
            if (orden == null) {
                Cliente elegido = cliente.getValue();
                if (nuevoCliente.isSelected()) {
                    nuevo = new Cliente(codigoCliente.getText(), nombreCliente.getText(), Vista.importe(limiteCliente.getText()));
                    elegido = nuevo;
                }
                aGuardar = "HARDWARE".equals(tipo.getValue())
                        ? new OrdenHardware(codigo.getText(), elegido, serie.getText(), importe, falla.getValue())
                        : new OrdenActualizacion(codigo.getText(), elegido, serie.getText(), importe, versionPrevia.getText());
            } else {
                aGuardar = orden;
            }
            Cliente clienteNuevo = nuevo;
            boolean registro = orden == null;
            Tareas.ejecutar(raiz, mensaje, progreso, "Guardando en Oracle…", () -> {
                if (registro) repositorio.guardarOrden(aGuardar, clienteNuevo);
                else {
                    // Recupera el seguimiento más reciente antes de aplicar solo los campos del formulario.
                    OrdenServicio actual = repositorio.buscarOrden(aGuardar.getCodigo());
                    if (actual == null) throw new IllegalStateException("La orden ya no existe. Actualiza la tabla.");
                    actual.actualizarManoObraEstimada(importe);
                    actual.actualizarSerieEquipo(serieNueva);
                    if (actual instanceof OrdenHardware hardware) hardware.actualizarFallaDetectada(fallaNueva);
                    if (actual instanceof OrdenActualizacion actualizacion) actualizacion.actualizarVersionPrevia(versionAnterior);
                    repositorio.actualizarOrden(actual);
                }
                return true;
            }, resultado -> {
                alGuardar.run();
                ((Stage) raiz.getScene().getWindow()).close();
            });
        } catch (IllegalArgumentException | IllegalStateException e) {
            mensaje.getStyleClass().remove("error");
            mensaje.getStyleClass().add("error");
            mensaje.setText(e.getMessage());
        }
    }

    @FXML
    private void cancelar() {
        ((Stage) raiz.getScene().getWindow()).close();
    }

    public boolean isOcupado() {
        return raiz.isDisable();
    }
}
