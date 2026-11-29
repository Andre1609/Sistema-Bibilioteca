package util;

import conexion.ConexionBD;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class MigradorContrasenas {

    public static void main(String[] args) {
        String consulta = "SELECT id_usuario, contrasena FROM usuarios";
        String actualizacion = "UPDATE usuarios SET contrasena = ? WHERE id_usuario = ?";
        int migradas = 0;
        try (Connection cn = ConexionBD.getConexion();
             PreparedStatement seleccionar = cn.prepareStatement(consulta);
             ResultSet rs = seleccionar.executeQuery();
             PreparedStatement actualizar = cn.prepareStatement(actualizacion)) {
            while (rs.next()) {
                String actual = rs.getString("contrasena");
                if (!CifradoContrasena.estaCifrada(actual)) {
                    actualizar.setString(1, CifradoContrasena.cifrar(actual));
                    actualizar.setInt(2, rs.getInt("id_usuario"));
                    actualizar.executeUpdate();
                    migradas++;
                }
            }
            System.out.println("Contraseñas cifradas: " + migradas);
        } catch (Exception e) {
            System.out.println("Error en la migración: " + e.getMessage());
        }
    }
}
