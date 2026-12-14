package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Repuesto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OracleRepuestoDAO implements RepuestoDAO {

    @Override
    public void guardar(Repuesto repuesto) throws SQLException {
        String sql = "INSERT INTO POS_REPUESTO "
                + "(CODIGO, NOMBRE, TIPO, COSTO_UNITARIO) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection conexion = ConexionOracle.obtenerConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql)) {

            consulta.setString(1, repuesto.getCodigo());
            consulta.setString(2, repuesto.getNombre());
            consulta.setString(3, repuesto.getTipo());
            consulta.setBigDecimal(4, repuesto.getCostoUnitario());

            consulta.executeUpdate();
        }
    }

    @Override
    public List<Repuesto> listar() throws SQLException {
        List<Repuesto> repuestos = new ArrayList<>();

        String sql = "SELECT CODIGO, NOMBRE, TIPO, COSTO_UNITARIO "
                + "FROM POS_REPUESTO ORDER BY TIPO, NOMBRE, CODIGO";

        try (Connection conexion = ConexionOracle.obtenerConexion();
             PreparedStatement consulta = conexion.prepareStatement(sql);
             ResultSet resultado = consulta.executeQuery()) {

            while (resultado.next()) {
                Repuesto repuesto = new Repuesto(
                        resultado.getString("CODIGO"),
                        resultado.getString("NOMBRE"),
                        resultado.getString("TIPO"),
                        resultado.getBigDecimal("COSTO_UNITARIO")
                );

                repuestos.add(repuesto);
            }
        }

        return repuestos;
    }
}
