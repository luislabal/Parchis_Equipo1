package MODELO;

import java.util.Map;
import java.util.Set;

public record Estado(Color turno, int ultimoDado, Color ganador, int version,
                     Map<Color, int[]> posiciones, Set<Color> activos) {}
