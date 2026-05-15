package es.um.redes.nanoFiles.tcp.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class NFServer implements Runnable {
    // Debe ser public para que NFControllerLogicP2P lo vea
    public static final int PORT = 10000; 
    private ServerSocket serverSocket;
    private volatile boolean stopServer = false; // Flag para detener el bucle de forma segura

    public NFServer() throws IOException {
        this.serverSocket = new ServerSocket();
        /* * Reutilizar dirección permite reiniciar el servidor rápido sin esperar 
         * al timeout del sistema operativo (TIME_WAIT).
         */
        this.serverSocket.setReuseAddress(true);
        // Se vincula al puerto 0 para que sea un puerto variable que permita que se conecten mas de un NanoFiles a la vez
        this.serverSocket.bind(new InetSocketAddress(0));
    }
    /**
     * Constructor que enlaza a un puerto concreto (ej: modo test con PORT=10000).
     */
    public NFServer(int port) throws IOException {
        this.serverSocket = new ServerSocket();
        this.serverSocket.setReuseAddress(true);
        this.serverSocket.bind(new InetSocketAddress(port));
    }

    @Override
    public void run() {
        // El controlador llama a run() para ejecutarlo en un hilo
        this.test();
    }

    public void test() {
        try {
            if (serverSocket == null || !serverSocket.isBound()) {
                System.err.println("[fileServerTestMode] Failed to run file server...");
                return;
            }
            System.out.println("[fileServerTestMode] NFServer running on " + serverSocket.getLocalSocketAddress());

            while (true) {
                // Acepta conexiones de clientes
                Socket clientSocket = serverSocket.accept(); 
                serveFilesToClient(clientSocket);
            }
        } catch (IOException e) {
            System.err.println("Server exception: " + e.getMessage());
        }
    }

    private void serveFilesToClient(Socket socket) {
        // Lógica para atender al cliente
        /*try {
            socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }*/
    	NFServerThread thread = new NFServerThread(socket);
        thread.start();
    }
    /**
     * Devuelve el puerto en el que escucha el servidor
     */
    public int getPort() {
        return (serverSocket != null) ? serverSocket.getLocalPort() : 0;
    }

    /**
     * Detiene el servidor cerrando el socket
     */
    public void stopServer() {
        stopServer = true;
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close(); // Esto forzará una excepción en accept() y saldrá del bucle
            } catch (IOException e) {
                System.err.println("* [NFServer] Error closing server socket: " + e.getMessage());
            }
        }
    }

    /**
     * Comprueba si el servidor está activo
     */
    public boolean isAlive() {
        return serverSocket != null && !serverSocket.isClosed() && serverSocket.isBound();
    }
}