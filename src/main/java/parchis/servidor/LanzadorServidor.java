package parchis.servidor;

import java.io.File;
import java.io.IOException;

public final class LanzadorServidor {

    private LanzadorServidor() { }

    public static boolean lanzar(int puerto) {
        try {
            boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
            File bin = new File(System.getProperty("java.home"), "bin");
            File java = new File(bin, windows ? "javaw.exe" : "java");
            if (!java.exists()) java = new File(bin, windows ? "java.exe" : "java");

            ProcessBuilder pb = new ProcessBuilder(
                    java.getPath(),
                    "-cp", System.getProperty("java.class.path"),
                    ServidorMain.class.getName(),          
                    String.valueOf(puerto));
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(
                    new File(System.getProperty("java.io.tmpdir"), "parchis-servidor.log")));
            pb.start();
            System.out.println("[Conexion] Lanzando servidor independiente...");
            return true;
        } catch (IOException ex) {
            System.err.println("[Conexion] No se pudo lanzar el servidor independiente: " + ex.getMessage());
            return false;
        }
    }
}
