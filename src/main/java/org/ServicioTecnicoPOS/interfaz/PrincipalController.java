package org.ServicioTecnicoPOS.interfaz;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.ServicioTecnicoPOS.*;
import org.ServicioTecnicoPOS.persistencia.ServicioTecnicoRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public class PrincipalController {
    @FXML private BorderPane raiz;
    @FXML private TableView<OrdenServicio> tablaOrdenes;
    @FXML private TableColumn<OrdenServicio, String> columnaCodigo;
    @FXML private TableColumn<OrdenServicio, String> columnaTipo;
    @FXML private TableColumn<OrdenServicio, String> columnaCliente;
    @FXML private TableColumn<OrdenServicio, String> columnaEstado;
    @FXML private TableColumn<OrdenServicio, BigDecimal> columnaCosto;
    @FXML private TextField buscador;
    @FXML private Label mensaje;
    @FXML private Label resumen;
    @FXML private Label seleccion;
    @FXML private Button gestionarBoton;
    @FXML private Button editarBoton;
    @FXML private Button eliminarBoton;
    @FXML private ProgressIndicator progreso;

    private final ServicioTecnicoRepository repositorio = new ServicioTecnicoRepository();
    private final ObservableList<OrdenServicio> ordenes = FXCollections.observableArrayList();
    private List<Cliente> clientes = List.of();
    private List<Repuesto> catalogo = List.of();

    @FXML
    private void initialize() {
        columnaCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodigo()));
        columnaTipo.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() instanceof OrdenHardware ? "Hardware" : "Actualización"));
        columnaCliente.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCliente().getNombre() + " · " + c.getValue().getCliente().getCodigo()));
        columnaEstado.setCellValueFactory(c -> new SimpleStringProperty(Vista.texto(c.getValue().getEstado())));
        columnaCosto.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().calcularCostoEstimado()));
        columnaCosto.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal costo, boolean vacia) {
                super.updateItem(costo, vacia);
                setText(vacia || costo == null ? null : Vista.dinero(costo));
            }
        });
        FilteredList<OrdenServicio> filtradas = new FilteredList<>(ordenes);
        buscador.textProperty().addListener((obs, anterior, valor) -> {
            String filtro = valor.trim().toLowerCase(Locale.ROOT);
            filtradas.setPredicate(o -> (o.getCodigo() + " " + o.getCliente().getCodigo() + " "
                    + o.getCliente().getNombre()).toLowerCase(Locale.ROOT).contains(filtro));
            resumen.setText(filtradas.size() + " de " + ordenes.size() + " órdenes");
        });
        javafx.collections.transformation.SortedList<OrdenServicio> ordenadas =
                new javafx.collections.transformation.SortedList<>(filtradas);
        ordenadas.comparatorProperty().bind(tablaOrdenes.comparatorProperty());
        tablaOrdenes.setItems(ordenadas);
        tablaOrdenes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaOrdenes.setPlaceholder(new Label("No hay órdenes para mostrar. Registra una nueva o cambia la búsqueda."));
        tablaOrdenes.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(OrdenServicio orden, boolean vacia) {
                super.updateItem(orden, vacia);
                getStyleClass().removeAll("recibida", "diagnostico", "resolucion", "cerrada");
                if (!vacia && orden != null) {
                    getStyleClass().add(switch (orden.getEstado()) {
                        case "EN_DIAGNOSTICO" -> "diagnostico";
                        case "EN_RESOLUCION" -> "resolucion";
                        case "CERRADA" -> "cerrada";
                        default -> "recibida";
                    });
                }
            }
        });
        tablaOrdenes.getSelectionModel().selectedItemProperty().addListener((obs, a, b) -> actualizarSeleccion());
        tablaOrdenes.setOnMouseClicked(evento -> {
            if (evento.getClickCount() == 2 && tablaOrdenes.getSelectionModel().getSelectedItem() != null) gestionar();
        });
        actualizarSeleccion();
        recargar();
    }

    public boolean isOcupado() {
        return raiz.isDisable();
    }

    @FXML
    public void recargar() {
        String codigo = tablaOrdenes.getSelectionModel().getSelectedItem() == null ? null
                : tablaOrdenes.getSelectionModel().getSelectedItem().getCodigo();
        Tareas.ejecutar(raiz, mensaje, progreso, "Consultando órdenes en Oracle…", () -> {
            Datos datos = new Datos();
            datos.clientes = repositorio.listarClientes();
            datos.catalogo = repositorio.listarRepuestos();
            datos.ordenes = repositorio.listarOrdenes();
            return datos;
        }, datos -> {
            clientes = datos.clientes;
            catalogo = datos.catalogo;
            ordenes.setAll(datos.ordenes);
            if (codigo != null) ordenes.stream().filter(o -> codigo.equals(o.getCodigo()))
                    .findFirst().ifPresent(o -> tablaOrdenes.getSelectionModel().select(o));
            resumen.setText(tablaOrdenes.getItems().size() + " de " + ordenes.size() + " órdenes");
            mensaje.setText("Datos actualizados desde Oracle.");
            actualizarSeleccion();
        });
    }

    @FXML
    private void nuevaOrden() {
        abrirFormulario(null);
    }

    @FXML
    private void editar() {
        OrdenServicio elegida = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (elegida == null || "CERRADA".equals(elegida.getEstado())) return;
        Tareas.ejecutar(raiz, mensaje, progreso, "Recuperando la orden…", () -> repositorio.buscarOrden(elegida.getCodigo()),
                actual -> {
                    if (actual == null) { mensaje.setText("La orden ya no existe. Actualiza la tabla."); return; }
                    if ("CERRADA".equals(actual.getEstado())) {
                        mensaje.setText("La orden fue cerrada y ya no puede editarse.");
                        recargar();
                    } else abrirFormulario(actual);
                });
    }

    private void abrirFormulario(OrdenServicio orden) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(AplicacionPOS.VISTAS + "orden-formulario.fxml"));
            Parent vista = loader.load();
            OrdenFormularioController controlador = loader.getController();
            controlador.configurar(orden, clientes, this::recargar);
            Stage ventana = secundaria(vista, orden == null ? "Registrar orden" : "Editar " + orden.getCodigo(), 650, 730);
            ventana.setOnCloseRequest(e -> { if (controlador.isOcupado()) e.consume(); });
            ventana.show();
        } catch (IOException e) {
            mensaje.setText("No se pudo abrir el formulario: " + e.getMessage());
        }
    }

    @FXML
    private void gestionar() {
        OrdenServicio elegida = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (elegida == null) return;
        Tareas.ejecutar(raiz, mensaje, progreso, "Recuperando la orden…", () -> repositorio.buscarOrden(elegida.getCodigo()),
                actual -> {
                    if (actual == null) { mensaje.setText("La orden ya no existe. Actualiza la tabla."); return; }
                    try {
                        FXMLLoader loader = new FXMLLoader(getClass().getResource(AplicacionPOS.VISTAS + "orden-detalle.fxml"));
                        Parent vista = loader.load();
                        OrdenDetalleController controlador = loader.getController();
                        controlador.configurar(actual, catalogo, this::recargar);
                        Stage ventana = secundaria(vista, "Gestionar " + actual.getCodigo(), 890, 790);
                        ventana.setOnCloseRequest(e -> { if (controlador.isOcupado()) e.consume(); });
                        ventana.show();
                    } catch (IOException e) {
                        mensaje.setText("No se pudo abrir la orden: " + e.getMessage());
                    }
                });
    }

    @FXML
    private void eliminar() {
        OrdenServicio elegida = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (elegida == null || "CERRADA".equals(elegida.getEstado())) return;
        if (!Vista.confirmar(raiz.getScene().getWindow(), "Eliminar orden " + elegida.getCodigo(),
                "Se eliminarán la orden y sus datos relacionados. El cliente y el catálogo se conservarán.")) return;
        Tareas.ejecutar(raiz, mensaje, progreso, "Eliminando la orden…", () -> {
            repositorio.eliminarOrden(elegida.getCodigo());
            return true;
        }, resultado -> recargar());
    }

    private Stage secundaria(Parent contenido, String titulo, int ancho, int alto) {
        Stage ventana = new Stage();
        ventana.initOwner(raiz.getScene().getWindow());
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setTitle(titulo);
        ventana.setScene(new Scene(contenido, ancho, alto));
        ventana.setMinWidth(ancho - 80);
        ventana.setMinHeight(600);
        return ventana;
    }

    private void actualizarSeleccion() {
        OrdenServicio orden = tablaOrdenes.getSelectionModel().getSelectedItem();
        boolean cerrada = orden != null && "CERRADA".equals(orden.getEstado());
        gestionarBoton.setDisable(orden == null);
        editarBoton.setDisable(orden == null || cerrada);
        eliminarBoton.setDisable(orden == null || cerrada);
        seleccion.setText(orden == null ? "Selecciona una orden para continuar."
                : orden.getCodigo() + " · " + (cerrada ? "Cerrada: consulta disponible, edición bloqueada."
                : "Abre la gestión para avanzar al siguiente estado."));
    }

    private static class Datos {
        private List<Cliente> clientes;
        private List<Repuesto> catalogo;
        private List<OrdenServicio> ordenes;
    }
}
