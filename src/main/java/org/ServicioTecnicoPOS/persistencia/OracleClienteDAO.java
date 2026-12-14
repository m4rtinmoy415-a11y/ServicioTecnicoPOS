package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleClienteDAO implements ClienteDAO {

    @Override
    public void guardar(Cliente cliente) throws SQLException {
        try (Connection conexion = ConexionOracle.obtenerConexion()) {
            guardar(conexion, cliente);
        }
    }

    void guardar(Connection conexion, Cliente cliente) throws SQLException {
        String sql = "INSERT INTO POS_CLIENTE "
                + "(CODIGO, NOMBRE, LIMITE_REPUESTOS) "
                + "VALUES (?, ?, ?)";

        try (PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, cliente.getCodigo());
            consulta.setString(2, cliente.getNombre());
            consulta.setBigDecimal(3, cliente.getLimiteRepuestos());

            consulta.executeUpdate();
        }
    }

    @Override
    public List<Cliente> listar() throws SQLException {
        List<Cliente> clientes = new ArrayList<>();

        String sql = "SELECT CODIGO, NOMBRE, LIMITE_REPUESTOS "
                + "FROM POS_CLIENTE ORDER BY NOMBRE, CODIGO";

        try (Connection conexion = ConexionOracle.obtenerConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {
                Cliente cliente = new Cliente(
                        resultado.getString("CODIGO"),
                        resultado.getString("NOMBRE"),
                        resultado.getBigDecimal("LIMITE_REPUESTOS")
                );

                clientes.add(cliente);
            }
        }

        return clientes;
    }
}
