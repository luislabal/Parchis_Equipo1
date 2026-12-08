package parchis.red;

import MODELO.Protocolo;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;

/**
 * Descubrimiento automático del servidor en la red local mediante UDP broadcast.
 * - El servidor responde a "PARCHIS_BUSCAR" con "PARCHIS_AQUI;puerto".
 * - Los clientes preguntan por broadcast y se conectan al primero que responda.
 */
public final class Descubrimiento {

    private Descubrimiento() { }

    /**
     * Busca un servidor en la red local. Devuelve "ip:puerto" o null si nadie responde.
     * Timeout total aprox. timeoutMs.
     */
    public static String buscarServidor(int timeoutMs) {
        byte[] pregunta = Protocolo.MSG_BUSCAR.getBytes(StandardCharsets.UTF_8);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            socket.setSoTimeout(Math.max(200, timeoutMs / 3));

            // Enviar a broadcast global y a broadcasts de cada interfaz
            DatagramPacket envio = new DatagramPacket(
                    pregunta, pregunta.length,
                    InetAddress.getByName("255.255.255.255"),
                    Protocolo.PUERTO_DESCUBRIMIENTO);
            try { socket.send(envio); } catch (Exception ignored) { }
            enviarABroadcastsLocales(socket, pregunta);

            long limite = System.currentTimeMillis() + timeoutMs;
            byte[] buf = new byte[256];
            while (System.currentTimeMillis() < limite) {
                try {
                    DatagramPacket resp = new DatagramPacket(buf, buf.length);
                    socket.receive(resp);
                    String texto = new String(resp.getData(), 0, resp.getLength(), StandardCharsets.UTF_8).trim();
                    if (texto.startsWith(Protocolo.MSG_AQUI)) {
                        String host = resp.getAddress().getHostAddress();
                        int puerto = Protocolo.PUERTO_POR_DEFECTO;
                        int sep = texto.indexOf(';');
                        if (sep > 0) {
                            try { puerto = Integer.parseInt(texto.substring(sep + 1).trim()); } catch (NumberFormatException ignored) { }
                        }
                        // No devolver loopback si estamos buscando en red (salvo que sea la única)
                        return host + ":" + puerto;
                    }
                } catch (SocketTimeoutException e) {
                    // reenviar y seguir hasta agotar timeout
                    try { socket.send(envio); } catch (Exception ignored) { }
                    enviarABroadcastsLocales(socket, pregunta);
                }
            }
        } catch (Exception ex) {
            System.err.println("[Descubrimiento] Error buscando: " + ex.getMessage());
        }
        return null;
    }

    /**
     * Arranca un hilo daemon que responde a las búsquedas UDP mientras el servidor TCP esté activo.
     */
    public static Thread iniciarAnunciante(int puertoTcp) {
        Thread t = new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket(null)) {
                socket.setReuseAddress(true);
                socket.bind(new InetSocketAddress(Protocolo.PUERTO_DESCUBRIMIENTO));
                socket.setBroadcast(true);
                byte[] buf = new byte[128];
                String respuesta = Protocolo.MSG_AQUI + ";" + puertoTcp;
                byte[] respBytes = respuesta.getBytes(StandardCharsets.UTF_8);
                System.out.println("[Descubrimiento] Anunciando servidor en UDP " + Protocolo.PUERTO_DESCUBRIMIENTO);
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                        socket.receive(pkt);
                        String msg = new String(pkt.getData(), 0, pkt.getLength(), StandardCharsets.UTF_8).trim();
                        if (Protocolo.MSG_BUSCAR.equals(msg)) {
                            DatagramPacket out = new DatagramPacket(
                                    respBytes, respBytes.length,
                                    pkt.getAddress(), pkt.getPort());
                            socket.send(out);
                        }
                    } catch (Exception e) {
                        if (Thread.currentThread().isInterrupted()) break;
                    }
                }
            } catch (Exception ex) {
                System.err.println("[Descubrimiento] No se pudo anunciar: " + ex.getMessage());
            }
        }, "parchis-anunciante");
        t.setDaemon(true);
        t.start();
        return t;
    }

    private static void enviarABroadcastsLocales(DatagramSocket socket, byte[] pregunta) {
        try {
            Enumeration<NetworkInterface> ifaces = NetworkInterface.getNetworkInterfaces();
            for (NetworkInterface ni : Collections.list(ifaces)) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                ni.getInterfaceAddresses().forEach(ia -> {
                    InetAddress b = ia.getBroadcast();
                    if (b != null) {
                        try {
                            socket.send(new DatagramPacket(
                                    pregunta, pregunta.length, b, Protocolo.PUERTO_DESCUBRIMIENTO));
                        } catch (Exception ignored) { }
                    }
                });
            }
        } catch (SocketException ignored) { }
    }
}
