package parchis.tuberia;

import MODELO.Color;
import MODELO.Estado;
import MODELO.Ficha;
import MODELO.Tablero;
import java.util.EnumMap;
import java.util.Map;

public class FiltroCaptura implements Filtro {
    private final Tablero tablero = new Tablero();
    private final int idFichaMovida;

    public FiltroCaptura(int idFichaMovida) {
        this.idFichaMovida = idFichaMovida;
    }

    @Override
    public Estado procesar(Estado entrada) {
        if (entrada == null || idFichaMovida < 1 || idFichaMovida > 4) return entrada;

        Color turno = entrada.turno();
        int[] pasosTurno = entrada.posiciones().get(turno);
        int pasosFicha = pasosTurno[idFichaMovida - 1];

        if (pasosFicha < 1 || pasosFicha > Ficha.FIN_CIRCUITO) {
            return entrada;
        }

        int casilla = ((turno.salida - 1) + (pasosFicha - 1)) % Tablero.CASILLAS + 1;
        if (tablero.esSeguro(casilla)) {
            return entrada;
        }

        Map<Color, int[]> nuevasPos = new EnumMap<>(Color.class);
        for (var e : entrada.posiciones().entrySet()) {
            nuevasPos.put(e.getKey(), e.getValue().clone());
        }

        boolean huboCaptura = false;
        for (Color otro : entrada.activos()) {
            if (otro == turno) continue;
            int[] pasosOtro = nuevasPos.get(otro);
            for (int i = 0; i < 4; i++) {
                int p = pasosOtro[i];
                if (p >= 1 && p <= Ficha.FIN_CIRCUITO) {
                    int casillaOtro = ((otro.salida - 1) + (p - 1)) % Tablero.CASILLAS + 1;
                    if (casillaOtro == casilla) {
                        pasosOtro[i] = Ficha.CASA;
                        huboCaptura = true;
                    }
                }
            }
        }

        if (!huboCaptura) return entrada;

        return new Estado(
            turno,
            entrada.ultimoDado(),
            entrada.ganador(),
            entrada.version() + 1,
            nuevasPos,
            entrada.activos()
        );
    }
}
