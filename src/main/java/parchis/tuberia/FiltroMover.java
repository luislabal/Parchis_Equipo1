package parchis.tuberia;

import MODELO.Color;
import MODELO.Estado;
import MODELO.Ficha;
import MODELO.Tablero;
import java.util.EnumMap;
import java.util.Map;

public class FiltroMover implements Filtro {
    private final Tablero tablero = new Tablero();
    private final int idFicha;

    public FiltroMover(int idFicha) {
        this.idFicha = idFicha;
    }

    @Override
    public Estado procesar(Estado entrada) {
        if (entrada == null) return null;
        Color turno = entrada.turno();
        int dado = entrada.ultimoDado();

        if (idFicha < 1 || idFicha > 4) {
            throw new IllegalArgumentException("Ficha no valida.");
        }

        Map<Color, int[]> nuevasPos = new EnumMap<>(Color.class);
        for (var e : entrada.posiciones().entrySet()) {
            nuevasPos.put(e.getKey(), e.getValue().clone());
        }

        int[] pasos = nuevasPos.get(turno);
        int idx = idFicha - 1;
        int actual = pasos[idx];
        int destino = actual == Ficha.CASA ? 1 : actual + dado;

        if (actual == Ficha.META) {
            throw new IllegalArgumentException("Esa ficha ya esta en la meta.");
        }
        if (actual == Ficha.CASA) {
            if (dado != 5) throw new IllegalArgumentException("Necesitas un 5 para salir de casa.");
            pasos[idx] = 1;
        } else {
            if (actual + dado > Ficha.META) {
                throw new IllegalArgumentException("Movimiento no valido: te pasas de la meta.");
            }
            pasos[idx] = actual + dado;
        }

        int barrera = tablero.barreraEnCamino(entrada.posiciones(), turno, actual, destino);
        if (barrera != -1) {
            throw new IllegalArgumentException("Hay una barrera en la casilla " + barrera + ": no se puede pasar.");
        }

        return new Estado(
            turno,
            dado,
            entrada.ganador(),
            entrada.version() + 1,
            nuevasPos,
            entrada.activos()
        );
    }
}
