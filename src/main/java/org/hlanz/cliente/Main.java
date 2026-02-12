package org.hlanz.cliente;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== QUIZ - CLIENTE ===");
        System.out.print("Ingresa tu nombre de usuario: ");
        String nombre = scanner.nextLine().trim();

        // Validar nombre
        if (nombre.isEmpty()) {
            nombre = "Usuario_" + System.currentTimeMillis() % 1000;
            System.out.println("Usando nombre: " + nombre);
        }

        // Validar que el nombre no contenga ':'
        if (nombre.contains(":")) {
            System.out.println("El nombre no puede contener el carácter ':'");
            scanner.close();
            return;
        }

        // Iniciar cliente
        ClienteQuiz cliente = new ClienteQuiz(nombre);
        cliente.iniciar();

        scanner.close();
    }
}