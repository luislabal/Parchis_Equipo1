package parchis.tuberia;

import MODELO.Color;
import MODELO.Estado;

public class FiltroDado implements Filtro {
    private final Color color;
    private final int valor;

    public FiltroDado(Color color, int valor) {
        this.color = color;
        this.valor = valor;
    }

    @Override
    public Estado procesar(Estado entrada) {
        if (entrada == null) return null;
        if (entrada.turno() != color) {
            throw new IllegalStateException("No es tu turno, juega " + entrada.turno());
        }
        if (valor < 1 || valor > 6) {
            throw new IllegalArgumentException("El dado debe ser de 1 a 6");
        }
        return new Estado(
            entrada.turno(),
            valor,
            entrada.ganador(),
            entrada.version() + 1,
            entrada.posiciones(),
            entrada.activos()
        );
    }
}
