package parchis.servidor;

import MODELO.Protocolo;
import parchis.servidor.ServidorParchis;


public final class ServidorMain {

    private static final long REVISION_MS = 5_000;
    private static final long GRACIA_SIN_CLIENTES_MS = 60_000;

    private ServidorMain() { }

    public static void main(String[] args) throws Exception {
        int puerto = Protocolo.PUERTO_POR_DEFECTO;
        if (args.length > 0) {
            try {
                puerto = Integer.parseInt(args[0].trim());
            } catch (NumberFormatException ignorado) { }
        }
        try {
            ServidorParchis.arrancar(puerto);
        } catch (java.io.IOException ex) {
            
            System.err.println("[Servidor] No se pudo iniciar en el puerto " + puerto + ": " + ex.getMessage());
            System.exit(1);
        }
        long sinClientesDesde = System.currentTimeMillis();
        while (true) {
            Thread.sleep(REVISION_MS);
            if (ServidorParchis.clientesConectados() > 0) {
                sinClientesDesde = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - sinClientesDesde > GRACIA_SIN_CLIENTES_MS) {
                System.out.println("[Servidor] Sin clientes conectados: apagando.");
                System.exit(0);
            }
        }
    }
}
