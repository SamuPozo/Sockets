package org.hlanz.servidor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

class ManejadorCliente implements Runnable {
    private Socket clientSocket;
    private String nombreCliente;
    private PrintWriter salida;
    private BufferedReader entrada;
    private char respuestaActual;
    private long tiempoRespuesta;
    private boolean respondio;

    public ManejadorCliente(Socket socket) {
        this.clientSocket = socket;
        this.respondio = false;
    }

    @Override
    public void run() {
        try {
            entrada = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream())
            );
            salida = new PrintWriter(
                    clientSocket.getOutputStream(), true
            );

            // Esperar mensaje de conexión
            String mensajeConexion = entrada.readLine();
            if (mensajeConexion != null && mensajeConexion.startsWith("CONECTAR:")) {
                nombreCliente = mensajeConexion.split(":", 2)[1];
                System.out.println("Cliente conectado: " + nombreCliente +
                        " desde " + clientSocket.getInetAddress());

                // Confirmar conexión
                salida.println("BIENVENIDA:" + nombreCliente);

                // Registrar en el servidor
                ServidorQuiz.registrarCliente(this);

                // Mantener thread vivo esperando comandos del servidor
                String mensaje;
                while ((mensaje = entrada.readLine()) != null) {
                    if (mensaje.startsWith("RESPUESTA:")) {
                        procesarRespuesta(mensaje);
                    }
                }
            }

        } catch (IOException e) {
            System.err.println("Error con cliente " + nombreCliente + ": " +
                    e.getMessage());
        } finally {
            cerrarConexion();
        }
    }

    private void procesarRespuesta(String mensaje) {
        // Formato: RESPUESTA:A
        String[] partes = mensaje.split(":", 2);
        if (partes.length == 2) {
            char respuesta = partes[1].toUpperCase().charAt(0);
            registrarRespuesta(respuesta);
        }
    }

    public synchronized void registrarRespuesta(char respuesta) {
        if (!respondio) {
            this.respuestaActual = respuesta;
            this.tiempoRespuesta = System.currentTimeMillis();
            this.respondio = true;
            System.out.println(nombreCliente + " respondió: " + respuesta);
        }
    }

    public void enviarMensaje(String mensaje) {
        if (salida != null) {
            salida.println(mensaje);
        }
    }

    public synchronized void resetearRespuesta() {
        this.respondio = false;
        this.respuestaActual = ' ';
        this.tiempoRespuesta = 0;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    public synchronized char getRespuestaActual() {
        return respuestaActual;
    }

    public synchronized long getTiempoRespuesta() {
        return tiempoRespuesta;
    }

    public synchronized boolean haRespondido() {
        return respondio;
    }

    private void cerrarConexion() {
        try {
            if (nombreCliente != null) {
                ServidorQuiz.desconectarCliente(this);
                System.out.println("Cliente desconectado: " + nombreCliente);
            }
            if (clientSocket != null && !clientSocket.isClosed()) {
                clientSocket.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}