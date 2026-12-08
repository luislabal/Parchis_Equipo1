package parchis.servidor;

import MODELO.Color;
import MODELO.Estado;
import MODELO.EventoModelo;
import MODELO.FormatoSav;
import MODELO.Partida;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import parchis.tuberia.FiltroCaptura;
import parchis.tuberia.FiltroCerrarTurno;
import parchis.tuberia.FiltroDado;
import parchis.tuberia.FiltroMover;
import parchis.tuberia.FiltroValidarTurno;
import parchis.tuberia.Pipeline;


final class ServicioJuego {

    static final String FASE_DADO = "DADO";     
    static final String FASE_FICHA = "FICHA";   
    static final String FASE_FIN = "FIN";       

    private final int idSala;
    private final Map<Color, SesionCliente> jugadores;
    private final Partida partida = new Partida();
    private final Random azar = new SecureRandom();
    private final java.util.Set<Color> ausentes = EnumSet.noneOf(Color.class);  
    private boolean dadoPendiente;
    private boolean terminada;

    ServicioJuego(int idSala, Map<Color, SesionCliente> jugadores) {
        this.idSala = idSala;
        this.jugadores = new EnumMap<>(jugadores);
    }

    boolean terminada() { return terminada; }

   
    boolean enPausa() { return !ausentes.isEmpty(); }

    void marcarAusente(SesionCliente s) {
        Color c = colorDe(s);
        if (c != null) ausentes.add(c);
    }

   
    void reconectar(SesionCliente nueva) {
        try {
            Color c = Color.valueOf(nueva.jugador.getColor());
            jugadores.put(c, nueva);
            ausentes.remove(c);
        } catch (RuntimeException ignorada) { }
    }

    List<String> listaAusentes() {
        List<String> r = new ArrayList<>();
        for (Color c : ausentes) {
            SesionCliente s = jugadores.get(c);
            if (s != null && s.jugador != null) r.add(s.jugador.getNombre());
        }
        return r;
    }

    String nombresAusentes() { return String.join(", ", listaAusentes()); }

    private void exigirSinPausa() {
        if (enPausa()) throw new IllegalStateException("Partida en pausa: esperando a que vuelva " + nombresAusentes() + ".");
    }

    void reenviarEstado(SesionCliente s) {
        s.enviar(mensajeEstado());
    }


    void arrancar() {
        partida.iniciar(EnumSet.copyOf(jugadores.keySet()));
        dadoPendiente = false;
        terminada = false;
        guardar();
        difundirEstado();
        difundir(EventoModelo.MENSAJE_JUEGO, "Empieza la partida. Primer turno: " + partida.getTurno() + ".");
    }

       void tirarDado(SesionCliente s) {
        Color color = colorDe(s);
        try {
            if (color == null) throw new IllegalStateException("No participas en esta partida.");
            if (terminada) throw new IllegalStateException("La partida ya terminó.");
            exigirSinPausa();
            if (dadoPendiente) throw new IllegalStateException("Ya tiraste el dado; elige una ficha.");

            int valor = azar.nextInt(6) + 1;
            Pipeline tuberiaDado = new Pipeline()
                    .agregar(new FiltroValidarTurno(color))
                    .agregar(new FiltroDado(color, valor));
            partida.importar(tuberiaDado.ejecutar(partida.exportar()));

            String extra = "";
            if (partida.movibles().isEmpty()) {
                extra = partida.motivoSinMovimientos() + " Se pasa el turno.";
                partida.pasarTurno();
                dadoPendiente = false;
            } else {
                dadoPendiente = true;
            }
            difundir(EventoModelo.DADO_LANZADO, color.name(), String.valueOf(valor), extra);
            guardar();
            difundirEstado();
        } catch (IllegalStateException | IllegalArgumentException e) {
            s.enviar(EventoModelo.ERROR_JUEGO, e.getMessage());
        }
    }

    void moverFicha(SesionCliente s, int idFicha) {
        Color color = colorDe(s);
        try {
            if (color == null) throw new IllegalStateException("No participas en esta partida.");
            if (terminada) throw new IllegalStateException("La partida ya terminó.");
            exigirSinPausa();
            if (!dadoPendiente) throw new IllegalStateException("Primero tira el dado.");
            if (partida.getTurno() != color) {
                throw new IllegalStateException("No es tu turno, juega " + partida.getTurno() + ".");
            }
            boolean movible = partida.movibles().stream().anyMatch(f -> f.getId() == idFicha);
            if (!movible) throw new IllegalArgumentException("Esa ficha no se puede mover.");

            Estado antes = partida.exportar();
            int dado = antes.ultimoDado();
            int desde = antes.posiciones().get(color)[idFicha - 1];

            Pipeline tuberiaMovimiento = new Pipeline()
                    .agregar(new FiltroValidarTurno(color))
                    .agregar(new FiltroMover(idFicha))
                    .agregar(new FiltroCaptura(idFicha))
                    .agregar(new FiltroCerrarTurno());
            Estado despues = tuberiaMovimiento.ejecutar(antes);
            partida.importar(despues);
            dadoPendiente = false;

            difundir(EventoModelo.MENSAJE_JUEGO, color + " movió la ficha " + idFicha
                    + (desde == 0 ? " (salió de casa)." : " (+" + dado + " pasos)."));
            String capturas = capturas(antes, despues, color);
            if (!capturas.isEmpty()) difundir(EventoModelo.MENSAJE_JUEGO, capturas);

            guardar();
            difundirEstado();
            if (partida.getGanador() != null) {
                terminada = true;
                difundir(EventoModelo.FIN_JUEGO, partida.getGanador().name());
            } else if (dado == 6) {
                difundir(EventoModelo.MENSAJE_JUEGO, color + " sacó 6 y repite turno.");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            s.enviar(EventoModelo.ERROR_JUEGO, e.getMessage());
        }
    }


    private Color colorDe(SesionCliente s) {
        for (Map.Entry<Color, SesionCliente> e : jugadores.entrySet()) {
            if (e.getValue() == s) return e.getKey();
        }
        return null;
    }

  
    private static String capturas(Estado antes, Estado despues, Color mueve) {
        StringBuilder sb = new StringBuilder();
        for (Color otro : Color.values()) {
            if (otro == mueve) continue;
            int[] a = antes.posiciones().get(otro);
            int[] d = despues.posiciones().get(otro);
            for (int i = 0; i < 4; i++) {
                if (a[i] != 0 && d[i] == 0) {
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(mueve).append(" capturó la ficha ").append(i + 1).append(" de ").append(otro).append('.');
                }
            }
        }
        return sb.toString();
    }

    private void difundirEstado() {
        difundir(mensajeEstado());
    }

    private String[] mensajeEstado() {
        Estado e = partida.exportar();
        String fase = terminada || e.ganador() != null ? FASE_FIN : (dadoPendiente ? FASE_FICHA : FASE_DADO);
        String movibles = dadoPendiente
                ? partida.movibles().stream().map(f -> String.valueOf(f.getId())).collect(Collectors.joining(","))
                : "";
        return new String[]{EventoModelo.ESTADO_JUEGO, FormatoSav.escribir(e), fase, movibles};
    }

    private void difundir(String... campos) {
        for (SesionCliente s : jugadores.values()) s.enviar(campos);
    }

 
    private void guardar() {
        try {
            Files.writeString(Paths.get("partida-sala" + idSala + ".sav"), FormatoSav.escribir(partida.exportar()));
        } catch (IOException ignorada) {
            
        }
    }
}
