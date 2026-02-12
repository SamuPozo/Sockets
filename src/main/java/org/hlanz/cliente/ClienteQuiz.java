package org.hlanz.cliente;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClienteQuiz {
    private static final String HOST = "localhost";
    private static final int PUERTO = 8080;

    private String nombreUsuario;
    private Socket socket;
    private PrintWriter salida;
    private BufferedReader entrada;
    private Scanner scanner;

    public ClienteQuiz(String nombre) {
        this.nombreUsuario = nombre;
        this.scanner = new Scanner(System.in);
    }

    public void iniciar() {
        try {
            // Conectar al servidor
            socket = new Socket(HOST, PUERTO);
            salida = new PrintWriter(socket.getOutputStream(), true);
            entrada = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
            );

            System.out.println("\n=== CLIENTE QUIZ ===");
            System.out.println("Conectado a " + HOST + ":" + PUERTO);

            // Enviar mensaje de conexión
            salida.println("CONECTAR:" + nombreUsuario);

            // Leer respuesta del servidor
            String respuesta = entrada.readLine();
            if (respuesta != null && respuesta.startsWith("BIENVENIDA:")) {
                System.out.println("Bienvenido al quiz!");
                System.out.println("Esperando a que comience el quiz...\n");
            }

            // Bucle principal del quiz
            String mensaje;
            while ((mensaje = entrada.readLine()) != null) {
                if (mensaje.startsWith("PREGUNTA:")) {
                    procesarPregunta(mensaje);
                } else if (mensaje.startsWith("RANKING:")) {
                    mostrarRanking(mensaje);
                } else if (mensaje.equals("NEXT")) {
                    System.out.println("\n--- Siguiente pregunta ---\n");
                } else if (mensaje.equals("FIN")) {
                    System.out.println("\n=== QUIZ FINALIZADO ===");
                    System.out.println("Gracias por participar!");
                    break;
                }
            }

        } catch (IOException e) {
            System.err.println("Error de conexión: " + e.getMessage());
        } finally {
            cerrarConexion();
        }
    }

    private void procesarPregunta(String mensaje) {
        // Formato: PREGUNTA:texto:A:opcionA:B:opcionB:C:opcionC:D:opcionD:correcta
        String[] partes = mensaje.split(":", 11);

        if (partes.length >= 10) {
            String texto = partes[1];
            String opcionA = partes[3];
            String opcionB = partes[5];
            String opcionC = partes[7];
            String opcionD = partes[9];

            // Mostrar pregunta
            System.out.println("\n" + texto);
            System.out.println("A) " + opcionA);
            System.out.println("B) " + opcionB);
            System.out.println("C) " + opcionC);
            System.out.println("D) " + opcionD);

            // Solicitar respuesta
            char respuesta = ' ';
            boolean valida = false;

            while (!valida) {
                System.out.print("\nTu respuesta (A/B/C/D): ");
                String input = scanner.nextLine().trim().toUpperCase();

                if (input.length() == 1) {
                    respuesta = input.charAt(0);
                    if (respuesta == 'A' || respuesta == 'B' ||
                            respuesta == 'C' || respuesta == 'D') {
                        valida = true;
                    } else {
                        System.out.println("Error: Solo se permiten A, B, C o D");
                    }
                } else {
                    System.out.println("Error: Ingresa solo una letra (A/B/C/D)");
                }
            }

            // Enviar respuesta al servidor
            salida.println("RESPUESTA:" + respuesta);
            System.out.println("Respuesta enviada. Esperando resultados...");
        }
    }

    private void mostrarRanking(String mensaje) {
        // Formato: RANKING:1-Nombre1-tiempo1:2-Nombre2-tiempo2:...
        System.out.println("\n=== RANKING ===");

        String[] partes = mensaje.split(":", 2);
        if (partes.length == 2 && !partes[1].isEmpty()) {
            String[] posiciones = partes[1].split(":");

            for (String posicion : posiciones) {
                String[] datos = posicion.split("-");
                if (datos.length == 3) {
                    String puesto = datos[0];
                    String nombre = datos[1];
                    String tiempo = datos[2];

                    System.out.println(puesto + ". " + nombre + " - " +
                            tiempo + " ms");
                }
            }
        } else {
            System.out.println("No hubo respuestas correctas");
        }

        System.out.println();
    }

    private void cerrarConexion() {
        try {
            if (scanner != null) {
                scanner.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}