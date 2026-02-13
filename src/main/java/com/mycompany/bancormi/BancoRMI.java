package com.mycompany.bancormi;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Servidor RMI del sistema bancario
 * @author Moise
 */
public class BancoRMI {

    public static void main(String[] args) {
        try {
            // Crear el registro RMI en el puerto 1099
            Registry registry = LocateRegistry.createRegistry(1099);
            
            // Crear la implementación del servicio bancario
            IBanco servicioBanco = new ImplementacionBanco();
            
            // Registrar el servicio con el nombre "ServicioBanco"
            registry.rebind("ServicioBanco", servicioBanco);
            
            System.out.println("===========================================");
            System.out.println("  Servidor Banco RMI iniciado exitosamente");
            System.out.println("  Puerto: 1099");
            System.out.println("  Servicio: ServicioBanco");
            System.out.println("===========================================");
            System.out.println("Esperando conexiones de clientes...\n");
            
        } catch (Exception e) {
            System.err.println("Error al iniciar el servidor:");
            e.printStackTrace();
        }
    }
}
