package MODELO;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class FormatoSav {
    private FormatoSav() {}

    public static String escribir(Estado e) {
        StringBuilder sb = new StringBuilder();
        sb.append("VERSION=").append(e.version()).append('\n');
        sb.append("TURNO=").append(e.turno()).append('\n');
        sb.append("DADO=").append(e.ultimoDado()).append('\n');
        sb.append("GANADOR=").append(e.ganador() == null ? "NINGUNO" : e.ganador().name()).append('\n');
        sb.append("JUGADORES=").append(e.activos().stream().map(Color::name).collect(Collectors.joining(","))).append('\n');
        for (Color c : Color.values()) {
            int[] a = e.posiciones().get(c);
            sb.append(c.name()).append('=').append(a[0]).append(',').append(a[1])
              .append(',').append(a[2]).append(',').append(a[3]).append('\n');
        }
        return sb.toString();
    }

    public static Estado leer(String texto) {
        int version = 0, dado = 0;
        Color turno = Color.values()[0], ganador = null;
        Set<Color> activos = EnumSet.allOf(Color.class);
        Map<Color, int[]> pos = new EnumMap<>(Color.class);
        for (String l : (Iterable<String>) texto.lines()::iterator) {
            if (l.isBlank()) continue;
            String[] kv = l.split("=", 2);
            String v = kv[1].trim();
            switch (kv[0].trim()) {
                case "VERSION" -> version = Integer.parseInt(v);
                case "TURNO"   -> turno = Color.valueOf(v);
                case "DADO"    -> dado = Integer.parseInt(v);
                case "GANADOR" -> ganador = v.equals("NINGUNO") ? null : Color.valueOf(v);
                case "JUGADORES" -> {
                    Set<Color> s = EnumSet.noneOf(Color.class);
                    for (String n : v.split(",")) if (!n.isBlank()) s.add(Color.valueOf(n.trim()));
                    if (!s.isEmpty()) activos = s;
                }
                default -> {
                    Color c;
                    try { c = Color.valueOf(kv[0].trim()); }
                    catch (IllegalArgumentException ignorado) { continue; }
                    String[] n = v.split(",");
                    int[] a = new int[4];
                    for (int i = 0; i < 4; i++) a[i] = Integer.parseInt(n[i].trim());
                    pos.put(c, a);
                }
            }
        }
        for (Color c : Color.values()) pos.putIfAbsent(c, new int[4]);
        return new Estado(turno, dado, ganador, version, pos, activos);
    }
}
