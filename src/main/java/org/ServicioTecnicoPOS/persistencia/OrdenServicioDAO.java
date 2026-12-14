package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Cliente;
import org.ServicioTecnicoPOS.OrdenServicio;

import java.sql.SQLException;
import java.util.List;

public interface OrdenServicioDAO {
    List<OrdenServicio> listar() throws SQLException;

    OrdenServicio buscar(String codigo) throws SQLException;

    void guardar(OrdenServicio orden) throws SQLException;

    void guardar(OrdenServicio orden, Cliente nuevoCliente) throws SQLException;

    void actualizar(OrdenServicio orden) throws SQLException;

    void eliminar(String codigo) throws SQLException;
}
