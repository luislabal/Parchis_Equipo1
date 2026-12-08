package CONTROLADOR;

import parchis.red.ClienteRed;
import parchis.servidor.LanzadorServidor;
import parchis.servidor.ServidorParchis;
import MODELO.ModeloPartida;
import MODELO.Protocolo;
import java.io.IOException;
import parchis.red.AnuncioServidor;
import javax.swing.SwingUtilities;


public final class Aplicacion {

    public enum EstadoConexion { CONECTANDO, CONECTADO, DESCONECTADO }

    private static final ClienteRed RED = new ClienteRed();
    private static final ModeloPartida MODELO = new ModeloPartida(RED);
    private static final ControladorRegistro CTRL_REGISTRO = new ControladorRegistro(MODELO);
    private static final ControladorConfiguracion CTRL_CONFIGURACION = new ControladorConfiguracion(MODELO);
    private static final ControladorUnirse CTRL_UNIRSE = new ControladorUnirse(MODELO);
    private static final ControladorPartida CTRL_PARTIDA = new ControladorPartida(MODELO);
    private static final ControladorJuego CTRL_JUEGO = new ControladorJuego(MODELO);

    private static final String HOST_LOCAL = "localhost";
    private static final long ESPERA_ENTRE_INTENTOS_MS = 2500;
    private static final long ESPERA_ARRANQUE_SERVIDOR_MS = 6000;
    private static final Object CERROJO = new Object();

    private static volatile EstadoConexion estadoConexion = EstadoConexion.DESCONECTADO;
    private static volatile String servidorActual;
    private static Thread buscador;

    static {
        RED.setReceptor(linea -> SwingUtilities.invokeLater(() -> MODELO.procesarLinea(linea)));
    }

    private Aplicacion() { }

    public static ModeloPartida getModelo() { return MODELO; }
    public static ControladorRegistro getControladorRegistro() { return CTRL_REGISTRO; }
    public static ControladorConfiguracion getControladorConfiguracion() { return CTRL_CONFIGURACION; }
    public static ControladorUnirse getControladorUnirse() { return CTRL_UNIRSE; }
    public static ControladorPartida getControladorPartida() { return CTRL_PARTIDA; }
    public static ControladorJuego getControladorJuego() { return CTRL_JUEGO; }

    public static EstadoConexion getEstadoConexion() { return estadoConexion; }
    public static boolean estaConectado() { return estadoConexion == EstadoConexion.CONECTADO; }
    public static String getServidorActual() { return servidorActual; }

    public static void iniciarConexionAutomatica() {
        arrancarBuscador(EstadoConexion.CONECTANDO);
    }

    public static void alPerderConexion() {
        MODELO.reiniciarSesion();
        servidorActual = null;
        arrancarBuscador(EstadoConexion.DESCONECTADO);
    }

    private static synchronized void arrancarBuscador(EstadoConexion inicial) {
        cambiarEstado(inicial);
        if (buscador != null && buscador.isAlive()) return;
        buscador = new Thread(Aplicacion::buscarHastaConectar, "buscador-servidor");
        buscador.setDaemon(true);
        buscador.start();
    }

    private static void buscarHastaConectar() {
        while (true) {
            synchronized (CERROJO) {
                if (estadoConexion == EstadoConexion.CONECTADO) return;
                String direccion = intentarConexion();
                if (direccion != null) {
                    servidorActual = direccion;
                    cambiarEstado(EstadoConexion.CONECTADO);
                    return;
                }
                if (estadoConexion == EstadoConexion.CONECTANDO) cambiarEstado(EstadoConexion.DESCONECTADO);
            }
            try {
                Thread.sleep(ESPERA_ENTRE_INTENTOS_MS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private static String intentarConexion() {
        
        String local = HOST_LOCAL + ":" + Protocolo.PUERTO_POR_DEFECTO;
        try {
            conectar(local);
            System.out.println("[Conexión] Unido al servidor local (" + local + ")");
            return local;
        } catch (IOException ignored) { }

        String descubierto = AnuncioServidor.buscarServidor(1200);
        if (descubierto != null) {
            try {
                conectar(descubierto);
                System.out.println("[Conexión] Unido automáticamente a " + descubierto);
                return descubierto;
            } catch (IOException ex) {
                System.err.println("[Conexión] Encontré " + descubierto + " pero no pude conectar: " + ex.getMessage());
            }
        }

        // Nadie respondio: se levanta el servidor como proceso APARTE, para que cerrar esta ventana no lo tumbe.
        if (LanzadorServidor.lanzar(Protocolo.PUERTO_POR_DEFECTO)) {
            long limite = System.currentTimeMillis() + ESPERA_ARRANQUE_SERVIDOR_MS;
            while (System.currentTimeMillis() < limite) {
                try {
                    conectar(local);
                    System.out.println("[Conexión] Servidor independiente listo. Otros se unirán solos.");
                    return local;
                } catch (IOException ignored) { }
                try {
                    Thread.sleep(300);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
            System.err.println("[Conexión] El servidor independiente no respondió a tiempo.");
        }

        try {
            ServidorParchis.arrancar(Protocolo.PUERTO_POR_DEFECTO);
            conectar(local);
            System.out.println("[Conexión] Soy el servidor (modo respaldo, dentro de esta ventana).");
            return local;
        } catch (IOException ex) {
            System.err.println("No se pudo iniciar el servidor local: " + ex.getMessage());
            return null;
        }
    }

    private static void cambiarEstado(EstadoConexion nuevo) {
        if (estadoConexion == nuevo) return;
        estadoConexion = nuevo;
        SwingUtilities.invokeLater(() -> MODELO.notificarEstadoConexion(nuevo.name()));
    }

    public static void conectar(String direccion) throws IOException {
        String host = direccion.trim();
        int puerto = Protocolo.PUERTO_POR_DEFECTO;
        int i = host.lastIndexOf(':');
        if (i >= 0) {
            try {
                puerto = Integer.parseInt(host.substring(i + 1).trim());
            } catch (NumberFormatException ex) {
                throw new IOException("Puerto no valido: " + host.substring(i + 1));
            }
            host = host.substring(0, i).trim();
        }
        if (host.isEmpty()) throw new IOException("Escribe la direccion del servidor");
        RED.conectar(host, puerto);
        servidorActual = host + ":" + puerto;
        cambiarEstado(EstadoConexion.CONECTADO);
    }
}
