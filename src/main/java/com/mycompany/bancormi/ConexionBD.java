package com.mycompany.bancormi;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Clase para manejar la conexión a la base de datos MySQL
 * @author Moise
 */
public class ConexionBD {
    
    // Configuración de la base de datos
    private static final String URL = "jdbc:mysql://localhost:3306/BancoRMI";
    private static final String USUARIO = "root";
    private static final String CONTRASENA = ""; // Por defecto XAMPP usa contraseña vacía
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    
    // Singleton - una sola instancia de conexión
    private static Connection conexion = null;
    
    /**
     * Obtiene la conexión a la base de datos
     * @return Connection objeto de conexión
     * @throws SQLException si hay error en la conexión
     */
    public static Connection getConexion() throws SQLException {
        try {
            // Cargar el driver de MySQL
            Class.forName(DRIVER);
            
            // Si no hay conexión o está cerrada, crear una nueva
            if (conexion == null || conexion.isClosed()) {
                conexion = DriverManager.getConnection(URL, USUARIO, CONTRASENA);
                System.out.println("✅ Conexión a la base de datos establecida");
            }
            
            return conexion;
            
        } catch (ClassNotFoundException e) {
            System.err.println("❌ Error: Driver MySQL no encontrado");
            System.err.println("   Asegúrate de tener el conector MySQL en el proyecto");
            throw new SQLException("Driver no encontrado", e);
        } catch (SQLException e) {
            System.err.println("❌ Error al conectar con la base de datos");
            System.err.println("   URL: " + URL);
            System.err.println("   Usuario: " + USUARIO);
            throw e;
        }
    }
    
    /**
     * Cierra la conexión a la base de datos
     */
    public static void cerrarConexion() {
        try {
            if (conexion != null && !conexion.isClosed()) {
                conexion.close();
                System.out.println("✅ Conexión a la base de datos cerrada");
            }
        } catch (SQLException e) {
            System.err.println("❌ Error al cerrar la conexión: " + e.getMessage());
        }
    }
    
    /**
     * Verifica si la conexión está activa
     * @return true si está conectada, false en caso contrario
     */
    public static boolean isConectada() {
        try {
            return conexion != null && !conexion.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
