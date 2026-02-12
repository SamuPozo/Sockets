package org.hlanz.servidor;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class ServidorQuiz {
    private static final int PUERTO = 8080;
    private static final int MAX_CLIENTES = 10;
    private static final int TIEMPO_ESPERA_RESPUESTAS = 30000; // 30 segundos

    // Lista thread-safe de clientes conectados
    private static List<ManejadorCliente> clientesConectados =
            new CopyOnWriteArrayList<>();

    // Lista de preguntas del quiz
    private static List<Pregunta> preguntas = new ArrayList<>();

    // Tiempo de inicio de la pregunta actual
    private static long tiempoInicioPregunta;

    public static void main(String[] args) {
        // Cargar preguntas
        cargarPreguntas();

        ExecutorService pool = Executors.newFixedThreadPool(MAX_CLIENTES);

        System.out.println("=== SERVIDOR QUIZ ===");
        System.out.println("Puerto: " + PUERTO);
        System.out.println("Esperando clientes...\n");

        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            // Thread para aceptar clientes
            Thread aceptadorClientes = new Thread(() -> {
                while (true) {
                    try {
                        Socket clientSocket = serverSocket.accept();
                        pool.execute(new ManejadorCliente(clientSocket));
                    } catch (IOException e) {
                        System.err.println("Error aceptando cliente: " +
                                e.getMessage());
                    }
                }
            });
            aceptadorClientes.start();

            // Esperar a que se conecten clientes
            System.out.println("Esperando clientes (presiona ENTER para comenzar)...");
            new Scanner(System.in).nextLine();

            // Iniciar quiz
            iniciarQuiz();

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            pool.shutdown();
        }
    }

    private static void cargarPreguntas() {
        preguntas.add(new Pregunta(
                "¿Cuál es la capital de España?",
                "Madrid", "Barcelona", "Sevilla", "Valencia",
                'A'
        ));

        preguntas.add(new Pregunta(
                "¿En qué año se descubrió América?",
                "1492", "1500", "1482", "1520",
                'A'
        ));

        preguntas.add(new Pregunta(
                "¿Cuál es el lenguaje de programación creado por James Gosling?",
                "Python", "Java", "C++", "JavaScript",
                'B'
        ));

        preguntas.add(new Pregunta(
                "¿Cuántos planetas tiene el sistema solar?",
                "7", "8", "9", "10",
                'B'
        ));

        preguntas.add(new Pregunta(
                "¿Qué protocolo usa HTTP por defecto?",
                "UDP", "TCP", "ICMP", "FTP",
                'B'
        ));
    }

    private static void iniciarQuiz() {
        System.out.println("\n=== INICIANDO QUIZ ===");
        System.out.println("Clientes conectados: " + clientesConectados.size());

        for (int i = 0; i < preguntas.size(); i++) {
            Pregunta pregunta = preguntas.get(i);

            System.out.println("\n--- Pregunta " + (i + 1) + " de " +
                    preguntas.size() + " ---");
            System.out.println(pregunta.getTexto());
            System.out.println("A) " + pregunta.getOpcionA());
            System.out.println("B) " + pregunta.getOpcionB());
            System.out.println("C) " + pregunta.getOpcionC());
            System.out.println("D) " + pregunta.getOpcionD());
            System.out.println("Respuesta correcta: " + pregunta.getRespuestaCorrecta());

            // Resetear respuestas de todos los clientes
            for (ManejadorCliente cliente : clientesConectados) {
                cliente.resetearRespuesta();
            }

            // Enviar pregunta a todos los clientes
            enviarATodos(pregunta.toProtocolo());

            // Registrar tiempo de inicio
            tiempoInicioPregunta = System.currentTimeMillis();

            // Esperar respuestas
            esperarRespuestas();

            // Calcular y enviar ranking
            enviarRanking(pregunta.getRespuestaCorrecta());

            // Esperar comando NEXT para siguiente pregunta
            if (i < preguntas.size() - 1) {
                System.out.println("\nPresiona ENTER para siguiente pregunta...");
                new Scanner(System.in).nextLine();
                enviarATodos("NEXT");
            }
        }

        // Finalizar quiz
        System.out.println("\n=== QUIZ FINALIZADO ===");
        enviarATodos("FIN");
    }

    private static void esperarRespuestas() {
        System.out.println("\nEsperando respuestas...");
        long tiempoInicio = System.currentTimeMillis();

        while (System.currentTimeMillis() - tiempoInicio < TIEMPO_ESPERA_RESPUESTAS) {
            boolean todosRespondieron = true;

            for (ManejadorCliente cliente : clientesConectados) {
                if (!cliente.haRespondido()) {
                    todosRespondieron = false;
                    break;
                }
            }

            if (todosRespondieron) {
                System.out.println("Todos los clientes han respondido");
                break;
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    private static void enviarRanking(char respuestaCorrecta) {
        System.out.println("\n=== RANKING ===");

        // Filtrar solo respuestas correctas y ordenar por tiempo
        List<ManejadorCliente> ranking = new ArrayList<>();

        for (ManejadorCliente cliente : clientesConectados) {
            if (cliente.haRespondido() &&
                    cliente.getRespuestaActual() == respuestaCorrecta) {
                ranking.add(cliente);
            }
        }

        // Ordenar por tiempo de respuesta
        ranking.sort((c1, c2) ->
                Long.compare(c1.getTiempoRespuesta(), c2.getTiempoRespuesta())
        );

        // Construir mensaje de ranking
        StringBuilder mensajeRanking = new StringBuilder("RANKING:");

        for (int i = 0; i < ranking.size(); i++) {
            ManejadorCliente cliente = ranking.get(i);
            long tiempoRespuesta = cliente.getTiempoRespuesta() - tiempoInicioPregunta;

            System.out.println((i + 1) + ". " + cliente.getNombreCliente() +
                    " - " + tiempoRespuesta + " ms");

            if (i > 0) {
                mensajeRanking.append(":");
            }
            mensajeRanking.append((i + 1))
                    .append("-")
                    .append(cliente.getNombreCliente())
                    .append("-")
                    .append(tiempoRespuesta);
        }

        // Enviar ranking a todos
        enviarATodos(mensajeRanking.toString());
    }

    private static void enviarATodos(String mensaje) {
        for (ManejadorCliente cliente : clientesConectados) {
            cliente.enviarMensaje(mensaje);
        }
    }

    public static synchronized void registrarCliente(ManejadorCliente cliente) {
        clientesConectados.add(cliente);
        System.out.println("Total clientes: " + clientesConectados.size());
    }

    public static synchronized void desconectarCliente(ManejadorCliente cliente) {
        clientesConectados.remove(cliente);
        System.out.println("Total clientes: " + clientesConectados.size());
    }
}