package MODELO;

import java.util.*;

public class Partida {
    private final Map<Color, List<Ficha>> fichas = new EnumMap<>(Color.class);
    private final Tablero tablero = new Tablero();
    private Set<Color> activos = EnumSet.allOf(Color.class);
    private Color turno = Color.values()[0];
    private int ultimoDado;
    private Color ganador;
    private int version;

    public Partida() {
        for (Color c : Color.values()) {
            List<Ficha> lista = new ArrayList<>();
            for (int i = 1; i <= 4; i++) lista.add(new Ficha(c, i));
            fichas.put(c, lista);
        }
    }

    public void iniciar(Set<Color> jugadores) {
        if (jugadores == null || jugadores.size() < 2)
            throw new IllegalArgumentException("Se necesitan al menos 2 jugadores");
        activos = EnumSet.copyOf(jugadores);
        turno = activos.iterator().next();
        ultimoDado = 0;
        ganador = null;
        version = 0;
        fichas.values().forEach(l -> l.forEach(f -> f.setPasos(Ficha.CASA)));
    }

    private void exigirEnCurso() {
        if (ganador != null) throw new IllegalStateException("El juego ya termino. Ganador: " + ganador);
    }

    public List<Ficha> movibles() { return movibles(true); }

    private List<Ficha> movibles(boolean conBarreras) {
        List<Ficha> res = new ArrayList<>();
        if (ganador != null) return res;
        Map<Color, int[]> pos = exportar().posiciones();
        for (Ficha f : fichas.get(turno)) {
            if (f.enMeta()) continue;
            if (f.enCasa()) {
                if (ultimoDado == 5 && (!conBarreras || tablero.barreraEnCamino(pos, turno, Ficha.CASA, 1) == -1)) res.add(f);
            } else if (f.getPasos() + ultimoDado <= Ficha.META) {
                if (!conBarreras || tablero.barreraEnCamino(pos, turno, f.getPasos(), f.getPasos() + ultimoDado) == -1) res.add(f);
            }
        }
        return res;
    }

    public void pasarTurno() {
        exigirEnCurso();
        if (!movibles().isEmpty()) throw new IllegalStateException("Tienes movimientos disponibles");
        turno = siguiente(turno);
        version++;
    }

    private Color siguiente(Color c) {
        Color[] todos = Color.values();
        Color s = c;
        do { s = todos[(s.ordinal() + 1) % todos.length]; } while (!activos.contains(s));
        return s;
    }

    public Color getTurno() { return turno; }
    public int getUltimoDado() { return ultimoDado; }
    public Color getGanador() { return ganador; }
    public int getVersion() { return version; }
    public Set<Color> getActivos() { return Collections.unmodifiableSet(activos); }

    public Estado exportar() {
        Map<Color, int[]> pos = new EnumMap<>(Color.class);
        fichas.forEach((c, l) -> {
            int[] a = new int[4];
            for (int i = 0; i < 4; i++) a[i] = l.get(i).getPasos();
            pos.put(c, a);
        });
        return new Estado(turno, ultimoDado, ganador, version, pos, EnumSet.copyOf(activos));
    }

    public String motivoSinMovimientos() {
        if (ganador != null || !movibles().isEmpty()) return null;
        if (!movibles(false).isEmpty())
            return "No se puede mover: una barrera (dos fichas en una misma casilla) te bloquea el paso.";
        boolean hayEnCasa = false, hayEnJuego = false;
        for (Ficha f : fichas.get(turno)) {
            if (f.enMeta()) continue;
            if (f.enCasa()) hayEnCasa = true; else hayEnJuego = true;
        }
        if (hayEnCasa && !hayEnJuego)
            return "No se puede mover: todas tus fichas estan en casa y necesitas sacar un 5 para sacar una";
        if (hayEnCasa)
            return "No se puede mover: con un " + ultimoDado + " ninguna ficha en juego puede avanzar sin pasarse de la meta, y para sacar una de casa necesitas un 5.";
        return "No se puede mover: con un " + ultimoDado + " ninguna ficha puede avanzar sin pasarse de la meta (hay que llegar con la cuenta exacta).";
    }

    public void importar(Estado e) {
        this.turno = e.turno();
        this.ultimoDado = e.ultimoDado();
        this.ganador = e.ganador();
        this.version = e.version();
        if (e.activos() != null && !e.activos().isEmpty()) this.activos = EnumSet.copyOf(e.activos());
        for (Color c : Color.values()) {
            int[] a = e.posiciones().get(c);
            if (a == null) continue;
            for (int i = 0; i < 4; i++) fichas.get(c).get(i).setPasos(a[i]);
        }
    }
}
