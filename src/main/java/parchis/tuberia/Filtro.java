package parchis.tuberia;

import MODELO.Estado;

public interface Filtro {
    Estado procesar(Estado estado);
}
