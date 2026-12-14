package org.ServicioTecnicoPOS.persistencia;

import org.ServicioTecnicoPOS.Repuesto;

import java.sql.SQLException;
import java.util.List;

public interface RepuestoDAO {
    void guardar(Repuesto repuesto) throws SQLException;

    List<Repuesto> listar() throws SQLException;
}
