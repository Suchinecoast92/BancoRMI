package com.mycompany.bancormi;

import java.io.Serializable;

public class Cliente implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String numeroCuenta;
    private String nombre;
    private String apellido;
    private String cedula;
    private double saldo;

    public Cliente(String numeroCuenta, String nombre, String apellido, String cedula, double saldoInicial) {
        this.numeroCuenta = numeroCuenta;
        this.nombre = nombre;
        this.apellido = apellido;
        this.cedula = cedula;
        this.saldo = saldoInicial;
    }

    // Getters y Setters
    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public void setNumeroCuenta(String numeroCuenta) {
        this.numeroCuenta = numeroCuenta;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public double getSaldo() {
        return saldo;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }

    @Override
    public String toString() {
        return String.format("Cuenta: %s | Cliente: %s %s | Cédula: %s | Saldo: $%.2f",
                numeroCuenta, nombre, apellido, cedula, saldo);
    }
}
