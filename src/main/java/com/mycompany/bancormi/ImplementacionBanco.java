package com.mycompany.bancormi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
 import java.util.Map;
 import java.util.UUID;
 import java.util.concurrent.ConcurrentHashMap;
 import java.security.MessageDigest;
 import java.security.NoSuchAlgorithmException;
 import java.nio.charset.StandardCharsets;

public class ImplementacionBanco extends UnicastRemoteObject implements IBanco {
 
    private final Map<String, String> sesionesRol = new ConcurrentHashMap<>(); // sessionId -> role
    private final Map<String, String> sesionesUsuario = new ConcurrentHashMap<>(); // sessionId -> username

    protected ImplementacionBanco() throws RemoteException {
        super();
        // Verificar conexión a la base de datos al iniciar
        try {
            Connection conn = ConexionBD.getConexion();
            ensureUsuariosTable(conn);
            seedAdmin(conn);
            System.out.println("✅ Implementación del banco conectada a la base de datos");
        } catch (SQLException e) {
            System.err.println("❌ Error al conectar con la base de datos: " + e.getMessage());
            throw new RemoteException("No se pudo conectar a la base de datos", e);
        }
    }
 
    private void ensureUsuariosTable(Connection conn) throws SQLException {
        String ddl = "CREATE TABLE IF NOT EXISTS usuarios (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "username VARCHAR(100) NOT NULL UNIQUE, " +
                "password_hash VARCHAR(255) NOT NULL, " +
                "rol ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER', " +
                "creado TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
        try (PreparedStatement ps = conn.prepareStatement(ddl)) {
            ps.execute();
        }
    }
 
    private void seedAdmin(Connection conn) throws SQLException {
        // Crear admin por defecto si no existe (usuario: admin / contraseña: admin)
        String q = "SELECT username FROM usuarios WHERE username = 'admin'";
        try (PreparedStatement ps = conn.prepareStatement(q); ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                String ins = "INSERT INTO usuarios (username, password_hash, rol) VALUES (?, ?, 'ADMIN')";
                try (PreparedStatement insPs = conn.prepareStatement(ins)) {
                    insPs.setString(1, "admin");
                    insPs.setString(2, hash("admin"));
                    insPs.executeUpdate();
                    System.out.println("ℹ️ Usuario ADMIN creado por defecto: admin/admin");
                }
            }
        }
    }
 
    private String hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
 
    private void requireSession(String sessionId) throws RemoteException {
        if (sessionId == null || !sesionesRol.containsKey(sessionId)) {
            throw new RemoteException("Sesión inválida o expirada. Inicie sesión nuevamente.");
        }
    }
 
    private void requireAdmin(String sessionId) throws RemoteException {
        requireSession(sessionId);
        String rol = sesionesRol.get(sessionId);
        if (!"ADMIN".equals(rol)) {
            throw new RemoteException("Permiso denegado: se requiere rol ADMIN.");
        }
    }

    @Override
    public synchronized String registrarCliente(String sessionId, String nombre, String apellido, String cedula, double saldoInicial) throws RemoteException {
        requireSession(sessionId);
        if (saldoInicial < 0) {
            throw new RemoteException("Error: El saldo inicial no puede ser negativo.");
        }
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            
            // Verificar si la cédula ya existe
            String sqlVerificar = "SELECT cedula FROM clientes WHERE cedula = ?";
            pstmt = conn.prepareStatement(sqlVerificar);
            pstmt.setString(1, cedula);
            rs = pstmt.executeQuery();
            
            if (rs.next()) {
                throw new RemoteException("Error: Ya existe un cliente con esa cédula.");
            }
            rs.close();
            pstmt.close();
            
            // Generar número de cuenta único basado en timestamp
            String numeroCuenta = String.valueOf(System.currentTimeMillis() % 100000000);
            
            // Insertar el nuevo cliente
            String sqlInsertar = "INSERT INTO clientes (numeroCuenta, nombre, apellido, cedula, saldo) VALUES (?, ?, ?, ?, ?)";
            pstmt = conn.prepareStatement(sqlInsertar);
            pstmt.setString(1, numeroCuenta);
            pstmt.setString(2, nombre);
            pstmt.setString(3, apellido);
            pstmt.setString(4, cedula);
            pstmt.setDouble(5, saldoInicial);
            pstmt.executeUpdate();
            
            System.out.println(String.format("Cliente registrado: %s %s - Cuenta: %s - Saldo: $%.2f", 
                    nombre, apellido, numeroCuenta, saldoInicial));
            return numeroCuenta;
            
        } catch (SQLException e) {
            System.err.println("Error SQL al registrar cliente: " + e.getMessage());
            throw new RemoteException("Error al registrar cliente en la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized double consultarSaldo(String sessionId, String numeroCuenta) throws RemoteException {
        requireSession(sessionId);
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            String sql = "SELECT saldo FROM clientes WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, numeroCuenta);
            rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getDouble("saldo");
            } else {
                throw new RemoteException("Error: Cuenta no encontrada.");
            }
            
        } catch (SQLException e) {
            System.err.println("Error SQL al consultar saldo: " + e.getMessage());
            throw new RemoteException("Error al consultar saldo en la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized boolean depositar(String sessionId, String numeroCuenta, double monto) throws RemoteException {
        requireSession(sessionId);
        if (monto <= 0) {
            throw new RemoteException("Error: El monto a depositar debe ser positivo.");
        }
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            conn.setAutoCommit(false); // Iniciar transacción
            
            // Obtener saldo actual
            String sqlSaldo = "SELECT saldo FROM clientes WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlSaldo);
            pstmt.setString(1, numeroCuenta);
            rs = pstmt.executeQuery();
            
            if (!rs.next()) {
                throw new RemoteException("Error: Cuenta no encontrada.");
            }
            
            double saldoAnterior = rs.getDouble("saldo");
            double saldoNuevo = saldoAnterior + monto;
            rs.close();
            pstmt.close();
            
            // Actualizar saldo
            String sqlUpdate = "UPDATE clientes SET saldo = ? WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlUpdate);
            pstmt.setDouble(1, saldoNuevo);
            pstmt.setString(2, numeroCuenta);
            pstmt.executeUpdate();
            pstmt.close();
            
            // Registrar transacción
            String sqlTransaccion = "INSERT INTO transacciones (numeroCuenta, tipoTransaccion, monto, saldoAnterior, saldoNuevo) VALUES (?, 'DEPOSITO', ?, ?, ?)";
            pstmt = conn.prepareStatement(sqlTransaccion);
            pstmt.setString(1, numeroCuenta);
            pstmt.setDouble(2, monto);
            pstmt.setDouble(3, saldoAnterior);
            pstmt.setDouble(4, saldoNuevo);
            pstmt.executeUpdate();
            
            conn.commit(); // Confirmar transacción
            System.out.println(String.format("Depósito de $%.2f en cuenta %s. Nuevo saldo: $%.2f", 
                    monto, numeroCuenta, saldoNuevo));
            return true;
            
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback(); // Revertir en caso de error
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.err.println("Error SQL al depositar: " + e.getMessage());
            throw new RemoteException("Error al depositar en la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) conn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized boolean retirar(String sessionId, String numeroCuenta, double monto) throws RemoteException {
        requireSession(sessionId);
        if (monto <= 0) {
            throw new RemoteException("Error: El monto a retirar debe ser positivo.");
        }
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            conn.setAutoCommit(false);
            
            // Obtener saldo actual
            String sqlSaldo = "SELECT saldo FROM clientes WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlSaldo);
            pstmt.setString(1, numeroCuenta);
            rs = pstmt.executeQuery();
            
            if (!rs.next()) {
                throw new RemoteException("Error: Cuenta no encontrada.");
            }
            
            double saldoAnterior = rs.getDouble("saldo");
            
            if (saldoAnterior < monto) {
                throw new RemoteException("Error: Saldo insuficiente.");
            }
            
            double saldoNuevo = saldoAnterior - monto;
            rs.close();
            pstmt.close();
            
            // Actualizar saldo
            String sqlUpdate = "UPDATE clientes SET saldo = ? WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlUpdate);
            pstmt.setDouble(1, saldoNuevo);
            pstmt.setString(2, numeroCuenta);
            pstmt.executeUpdate();
            pstmt.close();
            
            // Registrar transacción
            String sqlTransaccion = "INSERT INTO transacciones (numeroCuenta, tipoTransaccion, monto, saldoAnterior, saldoNuevo) VALUES (?, 'RETIRO', ?, ?, ?)";
            pstmt = conn.prepareStatement(sqlTransaccion);
            pstmt.setString(1, numeroCuenta);
            pstmt.setDouble(2, monto);
            pstmt.setDouble(3, saldoAnterior);
            pstmt.setDouble(4, saldoNuevo);
            pstmt.executeUpdate();
            
            conn.commit();
            System.out.println(String.format("Retiro de $%.2f de cuenta %s. Nuevo saldo: $%.2f", 
                    monto, numeroCuenta, saldoNuevo));
            return true;
            
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.err.println("Error SQL al retirar: " + e.getMessage());
            throw new RemoteException("Error al retirar de la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) conn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized boolean transferir(String sessionId, String cuentaOrigen, String cuentaDestino, double monto) throws RemoteException {
        requireSession(sessionId);
        if (monto <= 0) {
            throw new RemoteException("Error: El monto a transferir debe ser positivo.");
        }
        
        if (cuentaOrigen.equals(cuentaDestino)) {
            throw new RemoteException("Error: No se puede transferir a la misma cuenta.");
        }
        
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            conn.setAutoCommit(false);
            
            // Obtener saldo de cuenta origen
            String sqlSaldo = "SELECT saldo FROM clientes WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlSaldo);
            pstmt.setString(1, cuentaOrigen);
            rs = pstmt.executeQuery();
            
            if (!rs.next()) {
                throw new RemoteException("Error: Cuenta de origen no encontrada.");
            }
            
            double saldoOrigenAnterior = rs.getDouble("saldo");
            
            if (saldoOrigenAnterior < monto) {
                throw new RemoteException("Error: Saldo insuficiente en cuenta de origen.");
            }
            
            rs.close();
            pstmt.close();
            
            // Obtener saldo de cuenta destino
            pstmt = conn.prepareStatement(sqlSaldo);
            pstmt.setString(1, cuentaDestino);
            rs = pstmt.executeQuery();
            
            if (!rs.next()) {
                throw new RemoteException("Error: Cuenta de destino no encontrada.");
            }
            
            double saldoDestinoAnterior = rs.getDouble("saldo");
            rs.close();
            pstmt.close();
            
            // Calcular nuevos saldos
            double saldoOrigenNuevo = saldoOrigenAnterior - monto;
            double saldoDestinoNuevo = saldoDestinoAnterior + monto;
            
            // Actualizar cuenta origen
            String sqlUpdate = "UPDATE clientes SET saldo = ? WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sqlUpdate);
            pstmt.setDouble(1, saldoOrigenNuevo);
            pstmt.setString(2, cuentaOrigen);
            pstmt.executeUpdate();
            pstmt.close();
            
            // Actualizar cuenta destino
            pstmt = conn.prepareStatement(sqlUpdate);
            pstmt.setDouble(1, saldoDestinoNuevo);
            pstmt.setString(2, cuentaDestino);
            pstmt.executeUpdate();
            pstmt.close();
            
            // Registrar transacción de envío
            String sqlTransaccion = "INSERT INTO transacciones (numeroCuenta, tipoTransaccion, monto, cuentaRelacionada, saldoAnterior, saldoNuevo) VALUES (?, 'TRANSFERENCIA_ENVIADA', ?, ?, ?, ?)";
            pstmt = conn.prepareStatement(sqlTransaccion);
            pstmt.setString(1, cuentaOrigen);
            pstmt.setDouble(2, monto);
            pstmt.setString(3, cuentaDestino);
            pstmt.setDouble(4, saldoOrigenAnterior);
            pstmt.setDouble(5, saldoOrigenNuevo);
            pstmt.executeUpdate();
            pstmt.close();
            
            // Registrar transacción de recepción
            pstmt = conn.prepareStatement(sqlTransaccion.replace("TRANSFERENCIA_ENVIADA", "TRANSFERENCIA_RECIBIDA"));
            pstmt.setString(1, cuentaDestino);
            pstmt.setDouble(2, monto);
            pstmt.setString(3, cuentaOrigen);
            pstmt.setDouble(4, saldoDestinoAnterior);
            pstmt.setDouble(5, saldoDestinoNuevo);
            pstmt.executeUpdate();
            
            conn.commit();
            System.out.println(String.format("Transferencia de $%.2f desde cuenta %s hacia cuenta %s", 
                    monto, cuentaOrigen, cuentaDestino));
            return true;
            
        } catch (SQLException e) {
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            System.err.println("Error SQL al transferir: " + e.getMessage());
            throw new RemoteException("Error al transferir en la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
                if (conn != null) conn.setAutoCommit(true);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized List<Cliente> listarClientes(String sessionId) throws RemoteException {
        requireSession(sessionId);
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Cliente> listaClientes = new ArrayList<>();
        
        try {
            conn = ConexionBD.getConexion();
            String sql = "SELECT numeroCuenta, nombre, apellido, cedula, saldo FROM clientes ORDER BY numeroCuenta";
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Cliente cliente = new Cliente(
                    rs.getString("numeroCuenta"),
                    rs.getString("nombre"),
                    rs.getString("apellido"),
                    rs.getString("cedula"),
                    rs.getDouble("saldo")
                );
                listaClientes.add(cliente);
            }
            
            return listaClientes;
            
        } catch (SQLException e) {
            System.err.println("Error SQL al listar clientes: " + e.getMessage());
            throw new RemoteException("Error al listar clientes de la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public synchronized Cliente obtenerCliente(String sessionId, String numeroCuenta) throws RemoteException {
        requireSession(sessionId);
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        
        try {
            conn = ConexionBD.getConexion();
            String sql = "SELECT numeroCuenta, nombre, apellido, cedula, saldo FROM clientes WHERE numeroCuenta = ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, numeroCuenta);
            rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return new Cliente(
                    rs.getString("numeroCuenta"),
                    rs.getString("nombre"),
                    rs.getString("apellido"),
                    rs.getString("cedula"),
                    rs.getDouble("saldo")
                );
            } else {
                throw new RemoteException("Error: Cuenta no encontrada.");
            }
            
        } catch (SQLException e) {
            System.err.println("Error SQL al obtener cliente: " + e.getMessage());
            throw new RemoteException("Error al obtener cliente de la base de datos", e);
        } finally {
            try {
                if (rs != null) rs.close();
                if (pstmt != null) pstmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // ==== Autenticación y roles ====
    @Override
    public synchronized boolean registrarUsuario(String username, String password) throws RemoteException {
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = ConexionBD.getConexion();
            String sql = "INSERT INTO usuarios (username, password_hash, rol) VALUES (?, ?, 'USER')";
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, hash(password));
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            throw new RemoteException("No se pudo registrar el usuario: " + e.getMessage(), e);
        } finally {
            try { if (ps != null) ps.close(); } catch (SQLException ignored) {}
        }
    }

    @Override
    public synchronized String login(String username, String password) throws RemoteException {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = ConexionBD.getConexion();
            String sql = "SELECT rol, password_hash FROM usuarios WHERE username = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            if (!rs.next()) {
                throw new RemoteException("Usuario o contraseña incorrectos.");
            }
            String rol = rs.getString("rol");
            String hashDb = rs.getString("password_hash");
            if (!hash(password).equals(hashDb)) {
                throw new RemoteException("Usuario o contraseña incorrectos.");
            }
            String sessionId = UUID.randomUUID().toString();
            sesionesRol.put(sessionId, rol);
            sesionesUsuario.put(sessionId, username);
            return sessionId;
        } catch (SQLException e) {
            throw new RemoteException("Error al iniciar sesión", e);
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException ignored) {}
            try { if (ps != null) ps.close(); } catch (SQLException ignored) {}
        }
    }

    @Override
    public synchronized void logout(String sessionId) throws RemoteException {
        if (sessionId != null) {
            sesionesRol.remove(sessionId);
            sesionesUsuario.remove(sessionId);
        }
    }

    @Override
    public synchronized String obtenerRol(String sessionId) throws RemoteException {
        requireSession(sessionId);
        return sesionesRol.get(sessionId);
    }

    // Solo ADMIN
    @Override
    public synchronized boolean actualizarCliente(String sessionId, String numeroCuenta, String nombre, String apellido, String cedula) throws RemoteException {
        requireAdmin(sessionId);
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = ConexionBD.getConexion();
            String sql = "UPDATE clientes SET nombre = ?, apellido = ?, cedula = ? WHERE numeroCuenta = ?";
            ps = conn.prepareStatement(sql);
            ps.setString(1, nombre);
            ps.setString(2, apellido);
            ps.setString(3, cedula);
            ps.setString(4, numeroCuenta);
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new RemoteException("Error: Cuenta no encontrada.");
            }
            return true;
        } catch (SQLException e) {
            throw new RemoteException("No se pudo actualizar el cliente: " + e.getMessage(), e);
        } finally {
            try { if (ps != null) ps.close(); } catch (SQLException ignored) {}
        }
    }
}
