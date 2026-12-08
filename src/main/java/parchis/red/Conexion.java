package parchis.red;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;


public class Conexion {
    private final Socket socket;
    private final DataInputStream entrada;
    private final DataOutputStream salida;
    private volatile boolean cerrada;

    public Conexion(Socket socket) throws IOException {
        this.socket = socket;
        this.socket.setTcpNoDelay(true);
        this.socket.setKeepAlive(true);
        this.entrada = new DataInputStream(socket.getInputStream());
        this.salida = new DataOutputStream(socket.getOutputStream());
    }

    public static Conexion conectar(String host, int puerto) throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, puerto), 4000);
        return new Conexion(s);
    }

  
    public synchronized boolean enviar(String mensaje) {
        if (cerrada) return false;
        try {
            salida.writeUTF(mensaje);
            salida.flush();
            return true;
        } catch (IOException e) {
            cerrar();
            return false;
        }
    }

    
    public String leer() throws IOException {
        try {
            return entrada.readUTF();
        } catch (EOFException e) {
            return null;
        }
    }

    public String direccion() {
        return socket.getInetAddress().getHostAddress();
    }

   
    public String descripcion() {
        return String.valueOf(socket.getRemoteSocketAddress());
    }

    public boolean estaAbierta() {
        return !cerrada && socket.isConnected() && !socket.isClosed();
    }

    public void cerrar() {
        cerrada = true;
        try { socket.close(); } catch (IOException ignorada) {}
    }
}
