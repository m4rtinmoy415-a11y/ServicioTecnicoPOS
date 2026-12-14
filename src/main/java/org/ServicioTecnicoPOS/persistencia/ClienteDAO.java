package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Cliente;

import java.sql.SQLException;
import java.util.List;

public interface ClienteDAO {
    void guardar(Cliente cliente) throws SQLException;

    List<Cliente> listar() throws SQLException;
}
