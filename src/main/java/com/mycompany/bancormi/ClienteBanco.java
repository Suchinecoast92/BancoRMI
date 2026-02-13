package com.mycompany.bancormi;

import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Scanner;

/**
 * Cliente RMI para el sistema bancario
 * @author Moise
 */
public class ClienteBanco {

    public static void main(String[] args) {
        try {
            // Conectar al registro RMI
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            IBanco banco = (IBanco) registry.lookup("ServicioBanco");

            Scanner sc = new Scanner(System.in);
            int opcion;
            String sessionId;
            String rol;

            System.out.println("===========================================");
            System.out.println("  BIENVENIDO AL SISTEMA BANCARIO RMI");
            System.out.println("===========================================\n");

            sessionId = autenticar(banco, sc);
            rol = banco.obtenerRol(sessionId);
            System.out.println("Sesión iniciada. Rol: " + rol + "\n");

            do {
                mostrarMenu();
                System.out.print("Elige una opción: ");
                opcion = sc.nextInt();
                sc.nextLine(); // Limpiar buffer

                switch (opcion) {
                    case 1 -> registrarCliente(banco, sc, sessionId);
                    case 2 -> consultarSaldo(banco, sc, sessionId);
                    case 3 -> depositar(banco, sc, sessionId);
                    case 4 -> retirar(banco, sc, sessionId);
                    case 5 -> transferir(banco, sc, sessionId);
                    case 6 -> listarClientes(banco, sessionId);
                    case 7 -> consultarInfoCliente(banco, sc, sessionId);
                    case 8 -> {
                        banco.logout(sessionId);
                        System.out.println("\n¡Gracias por usar el sistema bancario! Hasta pronto.\n");
                    }
                    case 9 -> actualizarCliente(banco, sc, sessionId);
                    default -> System.out.println("❌ Opción no válida. Intenta de nuevo.\n");
                }

            } while (opcion != 8);

            sc.close();

        } catch (Exception e) {
            System.err.println("Error al conectar con el servidor:");
            e.printStackTrace();
        }
    }

    private static void mostrarMenu() {
        System.out.println("╔═══════════════════════════════════════════╗");
        System.out.println("║           MENÚ PRINCIPAL                  ║");
        System.out.println("╠═══════════════════════════════════════════╣");
        System.out.println("║ 1. Registrar nuevo cliente                ║");
        System.out.println("║ 2. Consultar saldo                        ║");
        System.out.println("║ 3. Depositar dinero                       ║");
        System.out.println("║ 4. Retirar dinero                         ║");
        System.out.println("║ 5. Transferir entre cuentas               ║");
        System.out.println("║ 6. Listar todos los clientes              ║");
        System.out.println("║ 7. Consultar información de cliente       ║");
        System.out.println("║ 8. Salir                                  ║");
        System.out.println("║ 9. Actualizar cliente (solo ADMIN)        ║");
        System.out.println("╚═══════════════════════════════════════════╝");
    }

    private static String autenticar(IBanco banco, Scanner sc) {
        while (true) {
            System.out.println("Seleccione una opción:");
            System.out.println("1) Registrarse");
            System.out.println("2) Iniciar sesión");
            System.out.print("> ");
            String op = sc.nextLine();
            try {
                if ("1".equals(op)) {
                    System.out.print("Usuario: ");
                    String u = sc.nextLine();
                    System.out.print("Contraseña: ");
                    String p = sc.nextLine();
                    if (banco.registrarUsuario(u, p)) {
                        System.out.println("Registro exitoso. Ahora inicie sesión.\n");
                    }
                } else if ("2".equals(op)) {
                    System.out.print("Usuario: ");
                    String u = sc.nextLine();
                    System.out.print("Contraseña: ");
                    String p = sc.nextLine();
                    String sessionId = banco.login(u, p);
                    return sessionId;
                } else {
                    System.out.println("Opción inválida.\n");
                }
            } catch (Exception e) {
                System.out.println("❌ Error: " + e.getMessage() + "\n");
            }
        }
    }

    private static void registrarCliente(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- REGISTRAR NUEVO CLIENTE ---");
            System.out.print("Nombre: ");
            String nombre = sc.nextLine();
            System.out.print("Apellido: ");
            String apellido = sc.nextLine();
            System.out.print("Cédula: ");
            String cedula = sc.nextLine();
            System.out.print("Saldo inicial: $");
            double saldo = sc.nextDouble();
            sc.nextLine(); // Limpiar buffer

            String numeroCuenta = banco.registrarCliente(sessionId, nombre, apellido, cedula, saldo);
            System.out.println("✅ Cliente registrado exitosamente!");
            System.out.println("📋 Número de cuenta asignado: " + numeroCuenta);
            System.out.println("💰 Saldo inicial: $" + String.format("%.2f", saldo) + "\n");

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void consultarSaldo(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- CONSULTAR SALDO ---");
            System.out.print("Número de cuenta: ");
            String cuenta = sc.nextLine();

            double saldo = banco.consultarSaldo(sessionId, cuenta);
            System.out.println("💰 Saldo actual: $" + String.format("%.2f", saldo) + "\n");

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void depositar(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- DEPOSITAR DINERO ---");
            System.out.print("Número de cuenta: ");
            String cuenta = sc.nextLine();
            System.out.print("Monto a depositar: $");
            double monto = sc.nextDouble();
            sc.nextLine(); // Limpiar buffer

            if (banco.depositar(sessionId, cuenta, monto)) {
                double nuevoSaldo = banco.consultarSaldo(sessionId, cuenta);
                System.out.println("✅ Depósito realizado exitosamente!");
                System.out.println("💰 Nuevo saldo: $" + String.format("%.2f", nuevoSaldo) + "\n");
            }

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void retirar(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- RETIRAR DINERO ---");
            System.out.print("Número de cuenta: ");
            String cuenta = sc.nextLine();
            System.out.print("Monto a retirar: $");
            double monto = sc.nextDouble();
            sc.nextLine(); // Limpiar buffer

            if (banco.retirar(sessionId, cuenta, monto)) {
                double nuevoSaldo = banco.consultarSaldo(sessionId, cuenta);
                System.out.println("✅ Retiro realizado exitosamente!");
                System.out.println("💰 Nuevo saldo: $" + String.format("%.2f", nuevoSaldo) + "\n");
            }

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void transferir(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- TRANSFERIR DINERO ---");
            System.out.print("Cuenta de origen: ");
            String cuentaOrigen = sc.nextLine();
            System.out.print("Cuenta de destino: ");
            String cuentaDestino = sc.nextLine();
            System.out.print("Monto a transferir: $");
            double monto = sc.nextDouble();
            sc.nextLine(); // Limpiar buffer

            if (banco.transferir(sessionId, cuentaOrigen, cuentaDestino, monto)) {
                System.out.println("✅ Transferencia realizada exitosamente!");
                double saldoOrigen = banco.consultarSaldo(sessionId, cuentaOrigen);
                double saldoDestino = banco.consultarSaldo(sessionId, cuentaDestino);
                System.out.println("💰 Saldo cuenta origen: $" + String.format("%.2f", saldoOrigen));
                System.out.println("💰 Saldo cuenta destino: $" + String.format("%.2f", saldoDestino) + "\n");
            }

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void listarClientes(IBanco banco, String sessionId) {
        try {
            System.out.println("\n--- LISTA DE CLIENTES ---");
            List<Cliente> clientes = banco.listarClientes(sessionId);

            if (clientes.isEmpty()) {
                System.out.println("📋 No hay clientes registrados.\n");
            } else {
                System.out.println("📋 Total de clientes: " + clientes.size());
                System.out.println("─────────────────────────────────────────────────────────────────────");
                for (Cliente c : clientes) {
                    System.out.println("  " + c);
                }
                System.out.println("─────────────────────────────────────────────────────────────────────\n");
            }

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void consultarInfoCliente(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- INFORMACIÓN DEL CLIENTE ---");
            System.out.print("Número de cuenta: ");
            String cuenta = sc.nextLine();

            Cliente cliente = banco.obtenerCliente(sessionId, cuenta);
            System.out.println("\n📋 Información del cliente:");
            System.out.println("─────────────────────────────────────────");
            System.out.println("  Nombre: " + cliente.getNombre() + " " + cliente.getApellido());
            System.out.println("  Cédula: " + cliente.getCedula());
            System.out.println("  Número de cuenta: " + cliente.getNumeroCuenta());
            System.out.println("  Saldo: $" + String.format("%.2f", cliente.getSaldo()));
            System.out.println("─────────────────────────────────────────\n");

        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }

    private static void actualizarCliente(IBanco banco, Scanner sc, String sessionId) {
        try {
            System.out.println("\n--- ACTUALIZAR CLIENTE (ADMIN) ---");
            System.out.print("Número de cuenta: ");
            String cuenta = sc.nextLine();
            System.out.print("Nuevo nombre: ");
            String nombre = sc.nextLine();
            System.out.print("Nuevo apellido: ");
            String apellido = sc.nextLine();
            System.out.print("Nueva cédula: ");
            String cedula = sc.nextLine();

            if (banco.actualizarCliente(sessionId, cuenta, nombre, apellido, cedula)) {
                System.out.println("✅ Cliente actualizado correctamente.\n");
            }
        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage() + "\n");
        }
    }
}
