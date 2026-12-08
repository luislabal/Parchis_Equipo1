package parchis.tuberia;

import MODELO.Estado;
import java.util.ArrayList;
import java.util.List;

public class Pipeline {
    private final List<Filtro> filtros = new ArrayList<>();

    public Pipeline agregar(Filtro filtro) {
        filtros.add(filtro);
        return this;
    }

    public Estado ejecutar(Estado entrada) {
        Estado actual = entrada;
        for (Filtro filtro : filtros) {
            if (actual == null) break;
            actual = filtro.procesar(actual);
        }
        return actual;
    }
}
