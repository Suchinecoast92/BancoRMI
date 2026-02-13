package com.mycompany.bancormi;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface IBanco extends Remote {
    // Autenticación y sesiones
    boolean registrarUsuario(String username, String password) throws RemoteException;
    String login(String username, String password) throws RemoteException;
    void logout(String sessionId) throws RemoteException;
    String obtenerRol(String sessionId) throws RemoteException;

    // Operaciones de clientes/cuentas (requieren sesión)
    String registrarCliente(String sessionId, String nombre, String apellido, String cedula, double saldoInicial) throws RemoteException;
    double consultarSaldo(String sessionId, String numeroCuenta) throws RemoteException;
    boolean depositar(String sessionId, String numeroCuenta, double monto) throws RemoteException;
    boolean retirar(String sessionId, String numeroCuenta, double monto) throws RemoteException;
    boolean transferir(String sessionId, String cuentaOrigen, String cuentaDestino, double monto) throws RemoteException;
    List<Cliente> listarClientes(String sessionId) throws RemoteException;
    Cliente obtenerCliente(String sessionId, String numeroCuenta) throws RemoteException;

    // Operaciones administrativas (solo ADMIN)
    boolean actualizarCliente(String sessionId, String numeroCuenta, String nombre, String apellido, String cedula) throws RemoteException;
}
