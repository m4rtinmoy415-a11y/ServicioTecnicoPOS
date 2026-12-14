package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Cliente;
import org.ServicioTecnicoPOS.OrdenActualizacion;
import org.ServicioTecnicoPOS.OrdenHardware;
import org.ServicioTecnicoPOS.OrdenServicio;
import org.ServicioTecnicoPOS.Repuesto;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OracleOrdenServicioDAO implements OrdenServicioDAO {
    private static final String CONSULTA = """
            SELECT o.*, c.NOMBRE AS NOMBRE_CLIENTE, c.LIMITE_REPUESTOS,
                   a.VERSION_PREVIA, a.RESULTADO_PRUEBA_INSTALACION,
                   h.FALLA_DETECTADA, h.REPARABILIDAD
            FROM POS_ORDEN_SERVICIO o
            JOIN POS_CLIENTE c ON c.CODIGO = o.CODIGO_CLIENTE
            LEFT JOIN POS_ORDEN_ACTUALIZACION a ON a.CODIGO_ORDEN = o.CODIGO
            LEFT JOIN POS_ORDEN_HARDWARE h ON h.CODIGO_ORDEN = o.CODIGO
            """;

    @Override
    public List<OrdenServicio> listar() throws SQLException {
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            // La misma instantánea para las órdenes y sus repuestos.
            conexion.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conexion.setAutoCommit(false);
            try {
                Map<String, List<Repuesto>> repuestos = leerRepuestos(conexion, null);
                List<OrdenServicio> ordenes = new ArrayList<>();
                try (PreparedStatement consulta = conexion.prepareStatement(
                        CONSULTA + " ORDER BY o.FECHA_INGRESO DESC, o.CODIGO DESC");
                     ResultSet resultado = consulta.executeQuery()) {
                    while (resultado.next()) {
                        ordenes.add(reconstruir(resultado,
                                repuestos.getOrDefault(resultado.getString("CODIGO"), List.of())));
                    }
                }
                conexion.commit();
                return ordenes;
            } catch (SQLException | RuntimeException e) {
                revertir(conexion, e);
                throw e;
            }
        }
    }

    @Override
    public OrdenServicio buscar(String codigo) throws SQLException {
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            conexion.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            conexion.setAutoCommit(false);
            try {
                List<Repuesto> repuestos = leerRepuestos(conexion, codigo)
                        .getOrDefault(codigo, List.of());
                OrdenServicio orden = null;
                try (PreparedStatement consulta = conexion.prepareStatement(CONSULTA + " WHERE o.CODIGO = ?")) {
                    consulta.setString(1, codigo);
                    try (ResultSet resultado = consulta.executeQuery()) {
                        if (resultado.next()) {
                            orden = reconstruir(resultado, repuestos);
                        }
                    }
                }
                conexion.commit();
                return orden;
            } catch (SQLException | RuntimeException e) {
                revertir(conexion, e);
                throw e;
            }
        }
    }

    @Override
    public void guardar(OrdenServicio orden) throws SQLException {
        guardar(orden, null);
    }

    // Si el cliente es nuevo, ambas inserciones forman una única transacción.
    @Override
    public void guardar(OrdenServicio orden, Cliente nuevoCliente) throws SQLException {
        validarOrden(orden);
        if (!"RECIBIDA".equals(orden.getEstado())) {
            throw new IllegalStateException("Una orden nueva debe comenzar en RECIBIDA.");
        }
        if (nuevoCliente != null && !nuevoCliente.getCodigo().equals(orden.getCliente().getCodigo())) {
            throw new IllegalArgumentException("El cliente nuevo debe coincidir con el de la orden.");
        }
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                if (nuevoCliente != null) {
                    new OracleClienteDAO().guardar(conexion, nuevoCliente);
                }
                guardarDatosGenerales(conexion, orden);
                guardarDatosEspecificos(conexion, orden, false);
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                revertir(conexion, e);
                throw e;
            }
        }
    }

    @Override
    public void actualizar(OrdenServicio orden) throws SQLException {
        validarOrden(orden);
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                // Bloquea la fila y consulta el estado real, antes de aceptar el cierre.
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "SELECT * FROM POS_ORDEN_SERVICIO WHERE CODIGO = ? FOR UPDATE WAIT 5")) {
                    consulta.setString(1, orden.getCodigo());
                    try (ResultSet actual = consulta.executeQuery()) {
                        if (!actual.next()) {
                            throw new IllegalStateException("La orden ya no existe. Actualiza la tabla.");
                        }
                        validarTransicion(actual.getString("ESTADO"), orden.getEstado());
                        if (!tipo(orden).equals(actual.getString("TIPO_ORDEN"))
                                || !orden.getCliente().getCodigo().equals(actual.getString("CODIGO_CLIENTE"))
                                || !orden.getFechaIngreso().equals(actual.getDate("FECHA_INGRESO").toLocalDate())
                                || orden.getLimiteRepuestosAplicado().compareTo(
                                        actual.getBigDecimal("LIMITE_REPUESTOS_APLICADO")) != 0) {
                            throw new IllegalStateException(
                                    "El tipo, cliente, fecha y presupuesto aplicado deben conservarse.");
                        }
                        if (!"RECIBIDA".equals(actual.getString("ESTADO"))
                                && !orden.getSerieEquipo().equals(actual.getString("SERIE_EQUIPO"))) {
                            throw new IllegalStateException("La serie no puede cambiar después de iniciar el diagnóstico.");
                        }
                    }
                }
                String sql = """
                        UPDATE POS_ORDEN_SERVICIO SET
                        SERIE_EQUIPO = ?, MANO_OBRA_ESTIMADA = ?, ESTADO = ?, DIAGNOSTICO = ?,
                        NOMBRE_APLICACION = ?, VERSION_INSTALADA = ?, PROCEDENCIA_APLICACION = ?,
                        FUNCIONAMIENTO_COMPROBADO = ?, RESULTADO_CIERRE = ?, MOTIVO_BAJA = ?,
                        FECHA_AVISO_CLIENTE = ? WHERE CODIGO = ?
                        """;
                try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
                    consulta.setString(1, orden.getSerieEquipo());
                    consulta.setBigDecimal(2, orden.getManoObraEstimada());
                    completarSeguimiento(consulta, 3, orden);
                    consulta.setString(12, orden.getCodigo());
                    consulta.executeUpdate();
                }
                guardarDatosEspecificos(conexion, orden, true);
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                revertir(conexion, e);
                throw e;
            }
        }
    }

    @Override
    public void eliminar(String codigo) throws SQLException {
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "SELECT ESTADO FROM POS_ORDEN_SERVICIO WHERE CODIGO = ? FOR UPDATE WAIT 5")) {
                    consulta.setString(1, codigo);
                    try (ResultSet resultado = consulta.executeQuery()) {
                        if (!resultado.next()) {
                            throw new IllegalStateException("La orden ya no existe. Actualiza la tabla.");
                        }
                        if ("CERRADA".equals(resultado.getString(1))) {
                            throw new IllegalStateException("Una orden cerrada no puede editarse ni eliminarse.");
                        }
                    }
                }
                // Las claves foráneas existentes eliminan en cascada el detalle y sus repuestos.
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "DELETE FROM POS_ORDEN_SERVICIO WHERE CODIGO = ?")) {
                    consulta.setString(1, codigo);
                    consulta.executeUpdate();
                }
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                revertir(conexion, e);
                throw e;
            }
        }
    }

    private void validarOrden(OrdenServicio orden) {
        if (!(orden instanceof OrdenActualizacion) && !(orden instanceof OrdenHardware)) {
            throw new IllegalArgumentException("Debes indicar una orden de actualización o hardware.");
        }
    }

    private String tipo(OrdenServicio orden) {
        return orden instanceof OrdenHardware ? "HARDWARE" : "ACTUALIZACION";
    }

    private void validarTransicion(String anterior, String siguiente) {
        if ("CERRADA".equals(anterior)) {
            throw new IllegalStateException("Una orden cerrada no puede editarse ni eliminarse.");
        }
        List<String> estados = List.of("RECIBIDA", "EN_DIAGNOSTICO", "EN_RESOLUCION", "CERRADA");
        int desde = estados.indexOf(anterior);
        int hasta = estados.indexOf(siguiente);
        if (desde < 0 || hasta < desde || hasta > desde + 1) {
            throw new IllegalStateException(
                    "El estado almacenado cambió o se intentó saltar una etapa. Vuelve a abrir la orden.");
        }
    }

    private void guardarDatosGenerales(Connection conexion, OrdenServicio orden) throws SQLException {
        String sql = """
                INSERT INTO POS_ORDEN_SERVICIO (
                CODIGO, TIPO_ORDEN, FECHA_INGRESO, CODIGO_CLIENTE, SERIE_EQUIPO,
                LIMITE_REPUESTOS_APLICADO, MANO_OBRA_ESTIMADA, ESTADO, DIAGNOSTICO,
                NOMBRE_APLICACION, VERSION_INSTALADA, PROCEDENCIA_APLICACION,
                FUNCIONAMIENTO_COMPROBADO, RESULTADO_CIERRE, MOTIVO_BAJA, FECHA_AVISO_CLIENTE)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            consulta.setString(1, orden.getCodigo());
            consulta.setString(2, tipo(orden));
            consulta.setDate(3, Date.valueOf(orden.getFechaIngreso()));
            consulta.setString(4, orden.getCliente().getCodigo());
            consulta.setString(5, orden.getSerieEquipo());
            consulta.setBigDecimal(6, orden.getLimiteRepuestosAplicado());
            consulta.setBigDecimal(7, orden.getManoObraEstimada());
            completarSeguimiento(consulta, 8, orden);
            consulta.executeUpdate();
        }
    }

    private void completarSeguimiento(PreparedStatement consulta, int inicio, OrdenServicio orden)
            throws SQLException {
        consulta.setString(inicio, orden.getEstado());
        consulta.setString(inicio + 1, orden.getDiagnostico());
        consulta.setString(inicio + 2, orden.getNombreAplicacion());
        consulta.setString(inicio + 3, orden.getVersionInstalada());
        consulta.setString(inicio + 4, orden.getProcedenciaAplicacion());
        consulta.setInt(inicio + 5, orden.isFuncionamientoComprobado() ? 1 : 0);
        consulta.setString(inicio + 6, orden.getResultadoCierre());
        consulta.setString(inicio + 7, orden.getMotivoBaja());
        if (orden.getFechaAvisoCliente() == null) {
            consulta.setNull(inicio + 8, Types.DATE);
        } else {
            consulta.setDate(inicio + 8, Date.valueOf(orden.getFechaAvisoCliente()));
        }
    }

    private void guardarDatosEspecificos(Connection conexion, OrdenServicio orden, boolean actualizar)
            throws SQLException {
        if (orden instanceof OrdenActualizacion actualizacion) {
            String sql = actualizar
                    ? "UPDATE POS_ORDEN_ACTUALIZACION SET VERSION_PREVIA = ?, RESULTADO_PRUEBA_INSTALACION = ? WHERE CODIGO_ORDEN = ?"
                    : "INSERT INTO POS_ORDEN_ACTUALIZACION (VERSION_PREVIA, RESULTADO_PRUEBA_INSTALACION, CODIGO_ORDEN) VALUES (?, ?, ?)";
            try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
                consulta.setString(1, actualizacion.getVersionPrevia());
                consulta.setString(2, actualizacion.getResultadoPruebaInstalacion());
                consulta.setString(3, orden.getCodigo());
                if (consulta.executeUpdate() != 1) {
                    throw new SQLException("No se encontró el detalle de actualización.");
                }
            }
        } else if (orden instanceof OrdenHardware hardware) {
            String sql = actualizar
                    ? "UPDATE POS_ORDEN_HARDWARE SET FALLA_DETECTADA = ?, REPARABILIDAD = ? WHERE CODIGO_ORDEN = ?"
                    : "INSERT INTO POS_ORDEN_HARDWARE (FALLA_DETECTADA, REPARABILIDAD, CODIGO_ORDEN) VALUES (?, ?, ?)";
            try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
                consulta.setString(1, hardware.getFallaDetectada());
                consulta.setString(2, hardware.getReparabilidad());
                consulta.setString(3, orden.getCodigo());
                if (consulta.executeUpdate() != 1) {
                    throw new SQLException("No se encontró el detalle de hardware.");
                }
            }
            if (actualizar) {
                try (PreparedStatement consulta = conexion.prepareStatement(
                        "DELETE FROM POS_ORDEN_REPUESTO WHERE CODIGO_ORDEN = ?")) {
                    consulta.setString(1, orden.getCodigo());
                    consulta.executeUpdate();
                }
            }
            guardarRepuestos(conexion, hardware);
        }
    }

    private void guardarRepuestos(Connection conexion, OrdenHardware orden) throws SQLException {
        String sql = """
                INSERT INTO POS_ORDEN_REPUESTO (CODIGO_ORDEN, CODIGO_REPUESTO, TIPO_REPUESTO)
                SELECT ?, CODIGO, TIPO FROM POS_REPUESTO
                WHERE CODIGO = ? AND TIPO = ? AND COSTO_UNITARIO = ?
                """;
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            for (Repuesto repuesto : orden.getRepuestos()) {
                consulta.setString(1, orden.getCodigo());
                consulta.setString(2, repuesto.getCodigo());
                consulta.setString(3, repuesto.getTipo());
                consulta.setBigDecimal(4, repuesto.getCostoUnitario());
                if (consulta.executeUpdate() != 1) {
                    throw new IllegalArgumentException("El repuesto o su precio no coincide con el catálogo. Recarga la orden.");
                }
            }
        }
    }

    private Map<String, List<Repuesto>> leerRepuestos(Connection conexion, String codigo) throws SQLException {
        Map<String, List<Repuesto>> porOrden = new HashMap<>();
        String sql = """
                SELECT d.CODIGO_ORDEN, r.CODIGO, r.NOMBRE, r.TIPO, r.COSTO_UNITARIO
                FROM POS_ORDEN_REPUESTO d JOIN POS_REPUESTO r
                ON r.CODIGO = d.CODIGO_REPUESTO AND r.TIPO = d.TIPO_REPUESTO
                """ + (codigo == null ? "" : " WHERE d.CODIGO_ORDEN = ?") + " ORDER BY r.TIPO";
        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
            if (codigo != null) consulta.setString(1, codigo);
            try (ResultSet resultado = consulta.executeQuery()) {
                while (resultado.next()) {
                    Repuesto repuesto = new Repuesto(resultado.getString("CODIGO"), resultado.getString("NOMBRE"),
                            resultado.getString("TIPO"), resultado.getBigDecimal("COSTO_UNITARIO"));
                    porOrden.computeIfAbsent(resultado.getString("CODIGO_ORDEN"), c -> new ArrayList<>()).add(repuesto);
                }
            }
        }
        return porOrden;
    }

    private OrdenServicio reconstruir(ResultSet r, List<Repuesto> repuestos) throws SQLException {
        Cliente cliente = new Cliente(r.getString("CODIGO_CLIENTE"), r.getString("NOMBRE_CLIENTE"),
                r.getBigDecimal("LIMITE_REPUESTOS"));
        Date aviso = r.getDate("FECHA_AVISO_CLIENTE");
        LocalDate fechaAviso = aviso == null ? null : aviso.toLocalDate();
        if ("ACTUALIZACION".equals(r.getString("TIPO_ORDEN"))) {
            return new OrdenActualizacion(r.getString("CODIGO"), cliente, r.getString("SERIE_EQUIPO"),
                    r.getBigDecimal("MANO_OBRA_ESTIMADA"), r.getDate("FECHA_INGRESO").toLocalDate(),
                    r.getBigDecimal("LIMITE_REPUESTOS_APLICADO"), r.getString("ESTADO"), r.getString("DIAGNOSTICO"),
                    r.getString("NOMBRE_APLICACION"), r.getString("VERSION_INSTALADA"),
                    r.getString("PROCEDENCIA_APLICACION"), r.getInt("FUNCIONAMIENTO_COMPROBADO") == 1,
                    r.getString("RESULTADO_CIERRE"), r.getString("MOTIVO_BAJA"), fechaAviso,
                    r.getString("VERSION_PREVIA"), r.getString("RESULTADO_PRUEBA_INSTALACION"));
        }
        if ("HARDWARE".equals(r.getString("TIPO_ORDEN"))) {
            return new OrdenHardware(r.getString("CODIGO"), cliente, r.getString("SERIE_EQUIPO"),
                    r.getBigDecimal("MANO_OBRA_ESTIMADA"), r.getDate("FECHA_INGRESO").toLocalDate(),
                    r.getBigDecimal("LIMITE_REPUESTOS_APLICADO"), r.getString("ESTADO"), r.getString("DIAGNOSTICO"),
                    r.getString("NOMBRE_APLICACION"), r.getString("VERSION_INSTALADA"),
                    r.getString("PROCEDENCIA_APLICACION"), r.getInt("FUNCIONAMIENTO_COMPROBADO") == 1,
                    r.getString("RESULTADO_CIERRE"), r.getString("MOTIVO_BAJA"), fechaAviso,
                    r.getString("FALLA_DETECTADA"), r.getString("REPARABILIDAD"), repuestos);
        }
        throw new SQLException("Tipo de orden desconocido: " + r.getString("CODIGO"));
    }

    private void revertir(Connection conexion, Exception causa) {
        try {
            conexion.rollback();
        } catch (SQLException error) {
            causa.addSuppressed(error);
        }
    }
}
