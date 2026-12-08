package MODELO;

import java.util.Map;
import java.util.Set;

public class Tablero {
    public static final int CASILLAS = 68;

    private static final Set<Integer> SEGUROS =
        Set.of(5, 12, 17, 22, 29, 34, 39, 46, 51, 56, 63, 68);

  
    public static int casilla(Color color, int pasos) {
        return ((color.salida - 1) + (pasos - 1)) % CASILLAS + 1;
    }

    public boolean esSeguro(int casilla) { return SEGUROS.contains(casilla); }


    public boolean hayBarrera(Map<Color, int[]> posiciones, int casilla) {
        for (Map.Entry<Color, int[]> e : posiciones.entrySet()) {
            int deEseColor = 0;
            for (int p : e.getValue()) {
                if (p >= 1 && p <= Ficha.FIN_CIRCUITO && casilla(e.getKey(), p) == casilla) deEseColor++;
            }
            if (deEseColor >= 2) return true;   
        }
        return false;
    }

    
    public int barreraEnCamino(Map<Color, int[]> posiciones, Color color, int desde, int hasta) {
        int primero = desde == Ficha.CASA ? 1 : desde + 1;
        int ultimo = Math.min(hasta, Ficha.FIN_CIRCUITO);
        for (int k = primero; k <= ultimo; k++) {
            int casilla = casilla(color, k);
            if (hayBarrera(posiciones, casilla)) return casilla;
        }
        return -1;
    }
}
