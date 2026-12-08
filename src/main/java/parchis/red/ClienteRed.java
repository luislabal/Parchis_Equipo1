package parchis.red;

import MODELO.Campos;
import MODELO.EventoModelo;
import MODELO.IServidorRemoto;
import java.io.IOException;
import java.util.function.Consumer;
import parchis.red.Conexion;

public final class ClienteRed implements IServidorRemoto {

    private volatile Conexion conexion;
    private volatile Consumer<String> receptor = linea -> { };
    private volatile boolean cerradoAdrede;
    private boolean avisoPerdida;

    public void setReceptor(Consumer<String> receptor) {
        this.receptor = receptor;
    }

    public boolean estaConectado() {
        Conexion c = conexion;
        return c != null && c.estaAbierta();
    }

    public void conectar(String host, int puerto) throws IOException {
        cerrar();
        cerradoAdrede = false;
        avisoPerdida = false;
        final Conexion c = Conexion.conectar(host, puerto);
        conexion = c;
        Thread lector = new Thread(() -> leer(c), "cliente-red");
        lector.setDaemon(true);
        lector.start();
    }

    private void leer(Conexion mia) {
        try {
            String mensaje;
            while ((mensaje = mia.leer()) != null) {
                receptor.accept(mensaje);
            }
        } catch (IOException ex) {
           
        }
        if (mia == conexion) {
            avisarPerdida("Se cerro la conexión con el servidor");
        }
    }

    private synchronized void avisarPerdida(String motivo) {
        if (cerradoAdrede || avisoPerdida) return;
        avisoPerdida = true;
        receptor.accept(Campos.empaquetar(EventoModelo.CONEXION_PERDIDA, motivo));
    }

    @Override
    public synchronized void enviar(String... campos) {
        Conexion c = conexion;
        if (c == null || !c.estaAbierta()) {
            avisarPerdida("No hay conexión con el servidor");
            return;
        }
        if (!c.enviar(Campos.empaquetar(campos))) {
            avisarPerdida("No se pudo enviar al servidor");
        }
    }

    public synchronized void cerrar() {
        cerradoAdrede = true;
        Conexion c = conexion;
        if (c != null) c.cerrar();
        conexion = null;
    }
}
