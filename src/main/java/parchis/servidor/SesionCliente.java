package parchis.servidor;

import MODELO.Campos;
import MODELO.EstadoPartida;
import MODELO.Jugador;
import MODELO.Protocolo;
import parchis.servidor.Lobby;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import parchis.red.Conexion;

final class SesionCliente {

    private static final int MAX_LINEA = 2048;
    private static final int MAX_PENDIENTES = 500;
    private static final String CIERRE = "\u0000CIERRE";

    private final Conexion con;
    private final Lobby lobby;
    private final BlockingQueue<String> salida = new LinkedBlockingQueue<>();
    private volatile boolean cerrada;

    Jugador jugador;
    EstadoPartida sala;
    int solicitudSala = -1;

    SesionCliente(Conexion con, Lobby lobby) {
        this.con = con;
        this.lobby = lobby;
    }

    String direccion() {
        return con.descripcion();
    }

    void iniciar() {
        Thread escritor = new Thread(this::escribir, "escritor-" + direccion());
        escritor.setDaemon(true);
        escritor.start();
        Thread lector = new Thread(this::leer, "lector-" + direccion());
        lector.setDaemon(true);
        lector.start();
    }

   
    void enviar(String... campos) {
        if (cerrada) return;
        if (salida.size() > MAX_PENDIENTES) {   
            cerrar();
            return;
        }
        salida.add(Campos.empaquetar(campos));
    }

    void cerrar() {
        cerrada = true;
        salida.add(CIERRE);
        con.cerrar();
    }

    private void escribir() {
        try {
            while (true) {
                String m = salida.take();
                if (CIERRE.equals(m)) break;
                if (!con.enviar(m)) break;      
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        cerrar();
    }

    private void leer() {
        if (!lobby.conectar(this)) {
            cerrar();
            return;
        }
        try {
            String mensaje;
            while (!cerrada && (mensaje = con.leer()) != null) {   
                if (mensaje.length() > MAX_LINEA) break;           
                atender(mensaje.trim());
            }
        } catch (IOException ex) {
            // conexion cerrada o rota
        } finally {
            cerrar();
            lobby.desconectar(this);
        }
    }
     private void atender(String linea) {
        if (linea.isEmpty()) return;
        try {
            List<String> c = Campos.desempaquetar(linea);
            if (c.isEmpty()) return;
            switch (c.get(0)) {
                case Protocolo.REGISTRAR: lobby.registrar(this, arg(c, 1)); break;
                case Protocolo.CREAR: lobby.crear(this, arg(c, 1), arg(c, 2), entero(arg(c, 3))); break;
                case Protocolo.SALAS: lobby.enviarSalas(this); break;
                case Protocolo.UNIRSE: lobby.unirse(this, entero(arg(c, 1)), arg(c, 2)); break;
                case Protocolo.CANCELAR_SOLICITUD: lobby.cancelarSolicitud(this); break;
                case Protocolo.ACEPTAR: lobby.aceptar(this); break;
                case Protocolo.RECHAZAR: lobby.rechazar(this); break;
                case Protocolo.LISTO: lobby.listo(this, Boolean.parseBoolean(arg(c, 1).trim())); break;
                case Protocolo.INICIAR: lobby.iniciar(this, entero(arg(c, 1))); break;
                case Protocolo.ABANDONAR: lobby.abandonar(this, true); break;
                case Protocolo.TIRAR: lobby.tirar(this); break;
                case Protocolo.MOVER: lobby.mover(this, entero(arg(c, 1))); break;
                case Protocolo.TERMINAR: lobby.terminar(this); break;
                default: break;                             
            }
        } catch (RuntimeException ex) {
            System.err.println("Error atendiendo a " + direccion() + ": " + ex);
        }
    }
     
    private static String arg(List<String> c, int i) {
        return i < c.size() ? c.get(i) : "";
    }

    private static int entero(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
