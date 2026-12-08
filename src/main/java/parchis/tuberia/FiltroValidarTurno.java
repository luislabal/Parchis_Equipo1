package parchis.tuberia;

import MODELO.Color;
import MODELO.Estado;

public class FiltroValidarTurno implements Filtro {
    private final Color color;

    public FiltroValidarTurno(Color color) {
        this.color = color;
    }

    @Override
    public Estado procesar(Estado entrada) {
        if (entrada == null) return null;
        if (entrada.ganador() != null) {
            throw new IllegalStateException("La partida ya termino.");
        }
        if (entrada.turno() != color) {
            throw new IllegalStateException("No es tu turno, juega " + entrada.turno() + ".");
        }
        return entrada;
    }
}
