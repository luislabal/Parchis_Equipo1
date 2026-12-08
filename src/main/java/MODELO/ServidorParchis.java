package MODELO;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import parchis.red.Conexion;
import parchis.red.Descubrimiento;


public final class ServidorParchis {

    private static ServerSocket servidor;
    private static Thread anunciante;
    private static Lobby lobbyActual;

    private ServidorParchis() { }

   
    public static synchronized void arrancar(int puerto) throws IOException {
        if (servidor != null && !servidor.isClosed()) return;
        final Lobby lobby = new Lobby(new ReglasJuego());
        lobbyActual = lobby;
     
        final ServerSocket ss = new ServerSocket(puerto, 50, null);
        servidor = ss;
        Thread aceptador = new Thread(() -> {
            while (!ss.isClosed()) {
                try {
                    Socket cliente = ss.accept();
                    new SesionCliente(new Conexion(cliente), lobby).iniciar();
                } catch (IOException ex) {
                    if (!ss.isClosed()) System.err.println("Error aceptando conexión: " + ex);
                }
            }
        }, "aceptador");
        aceptador.setDaemon(true);
        aceptador.start();

      
        if (anunciante == null || !anunciante.isAlive()) {
            anunciante = Descubrimiento.iniciarAnunciante(puerto);
        }
        System.out.println("[Servidor] Listo en puerto " + puerto + " (red local, conexión automática)");
    }

    /** Clientes conectados ahora mismo (0 si el servidor no esta activo). */
    public static synchronized int clientesConectados() {
        return lobbyActual == null ? 0 : lobbyActual.totalConectados();
    }

    public static synchronized boolean estaActivo() {
        return servidor != null && !servidor.isClosed();
    }
}
