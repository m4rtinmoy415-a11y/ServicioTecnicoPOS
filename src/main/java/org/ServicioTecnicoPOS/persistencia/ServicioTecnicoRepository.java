package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Cliente;
import org.ServicioTecnicoPOS.OrdenServicio;
import org.ServicioTecnicoPOS.Repuesto;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Centraliza el acceso a datos utilizado por los controladores. */
public class ServicioTecnicoRepository {
    private final ClienteDAO clientes;
    private final RepuestoDAO repuestos;
    private final OrdenServicioDAO ordenes;

    public ServicioTecnicoRepository() {
        this(new OracleClienteDAO(), new OracleRepuestoDAO(), new OracleOrdenServicioDAO());
    }

    public ServicioTecnicoRepository(ClienteDAO clientes, RepuestoDAO repuestos, OrdenServicioDAO ordenes) {
        this.clientes = Objects.requireNonNull(clientes);
        this.repuestos = Objects.requireNonNull(repuestos);
        this.ordenes = Objects.requireNonNull(ordenes);
    }

    public List<Cliente> listarClientes() throws SQLException {
        return clientes.listar();
    }

    public void guardarCliente(Cliente cliente) throws SQLException {
        clientes.guardar(cliente);
    }

    public List<Repuesto> listarRepuestos() throws SQLException {
        return repuestos.listar();
    }

    public void guardarRepuesto(Repuesto repuesto) throws SQLException {
        repuestos.guardar(repuesto);
    }

    public List<OrdenServicio> listarOrdenes() throws SQLException {
        return ordenes.listar();
    }

    public OrdenServicio buscarOrden(String codigo) throws SQLException {
        return ordenes.buscar(codigo);
    }

    public void guardarOrden(OrdenServicio orden) throws SQLException {
        ordenes.guardar(orden);
    }

    public void guardarOrden(OrdenServicio orden, Cliente nuevoCliente) throws SQLException {
        ordenes.guardar(orden, nuevoCliente);
    }

    public void actualizarOrden(OrdenServicio orden) throws SQLException {
        ordenes.actualizar(orden);
    }

    public void eliminarOrden(String codigo) throws SQLException {
        ordenes.eliminar(codigo);
    }
}
