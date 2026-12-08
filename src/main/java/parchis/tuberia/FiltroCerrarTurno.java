package parchis.tuberia;

import MODELO.Color;
import MODELO.Estado;
import MODELO.Ficha;
import java.util.Set;

public class FiltroCerrarTurno implements Filtro {
    public Color definirGanadorOSiguienteTurno(Estado entrada) {
        Color turno = entrada.turno();
        int[] pasos = entrada.posiciones().get(turno);
        boolean todasEnMeta = true;
        for (int p : pasos) {
            if (p != Ficha.META) {
                todasEnMeta = false;
                break;
            }
        }
        if (todasEnMeta) return turno;

        if (entrada.ultimoDado() == 6) return turno;

        Set<Color> activos = entrada.activos();
        Color[] todos = Color.values();
        Color s = turno;
        do {
            s = todos[(s.ordinal() + 1) % todos.length];
        } while (!activos.contains(s));
        return s;
    }

    @Override
    public Estado procesar(Estado entrada) {
        if (entrada == null) return null;
        Color turnoActual = entrada.turno();
        int[] pasos = entrada.posiciones().get(turnoActual);
        boolean gano = true;
        for (int p : pasos) {
            if (p != Ficha.META) {
                gano = false;
                break;
            }
        }

        if (gano) {
            return new Estado(
                turnoActual,
                entrada.ultimoDado(),
                turnoActual,
                entrada.version() + 1,
                entrada.posiciones(),
                entrada.activos()
            );
        }

        Color siguienteTurno = definirGanadorOSiguienteTurno(entrada);
        return new Estado(
            siguienteTurno,
            entrada.ultimoDado(),
            null,
            entrada.version() + 1,
            entrada.posiciones(),
            entrada.activos()
        );
    }
}
