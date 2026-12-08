package MODELO;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Lobby {

    private static final String SALISTE = "Saliste de la partida";
    private static final int MAX_CONEXIONES = 200;

    private final IReglasJuego reglas;
    private final Set<SesionCliente> sesiones = new LinkedHashSet<>();
    private final Map<Integer, SesionCliente> porJugador = new HashMap<>();      
    private final Map<Integer, Deque<SesionCliente>> colas = new HashMap<>();    
    private final Map<Integer, ServicioJuego> juegos = new HashMap<>();          

    private final Map<Integer, List<SesionCliente>> ausentes = new HashMap<>();

    public Lobby(IReglasJuego reglas) {
        this.reglas = reglas;
    }

    /** Cuantas ventanas (clientes) estan conectadas ahora mismo; lo usa el servidor independiente para apagarse solo. */
    synchronized int totalConectados() {
        return sesiones.size();
    }

    private static void log(String s) {
        System.out.println("[" + java.time.LocalTime.now().withNano(0) + "] " + s);
    }

     synchronized boolean conectar(SesionCliente s) {
        if (sesiones.size() >= MAX_CONEXIONES) {
            log("Rechazado " + s.direccion() + ": servidor lleno");
            return false;
        }
        sesiones.add(s);
        log("Conectado " + s.direccion() + "  (" + sesiones.size() + " conectados)");
        enviarSalas(s);
        return true;
    }

    synchronized void desconectar(SesionCliente s) {
        if (!sesiones.remove(s)) return;
        if (esperarReconexion(s)) {
            log("Desconectado " + s.direccion() + "  (" + sesiones.size() + " conectados)");
            return;
        }
        abandonar(s, false);
        if (s.jugador != null) {
            reglas.liberarNombre(s.jugador.getNombre());
            porJugador.remove(s.jugador.getId());
            log("Se fue " + s.jugador.getNombre());
        }
        log("Desconectado " + s.direccion() + "  (" + sesiones.size() + " conectados)");
    }

    synchronized void registrar(SesionCliente s, String nombre) {
        if (s.jugador != null) {
            s.enviar(EventoModelo.REGISTRO_RECHAZADO, "Ya estas registrado como " + s.jugador.getNombre());
            return;
        }
        SesionCliente previa = ausentePorNombre(nombre);
        if (previa != null && reanudar(s, previa)) return;
        String error = Validaciones.nombreUsuario(nombre);
        if (error == null && !reglas.nombreDisponible(nombre)) {
            error = "El nombre \"" + nombre.trim() + "\" ya esta en uso";
        }
        if (error != null) {
            s.enviar(EventoModelo.REGISTRO_RECHAZADO, error);
            return;
        }
        s.jugador = reglas.registrarJugador(nombre);
        porJugador.put(s.jugador.getId(), s);
        log("Registrado " + s.jugador.getNombre());
        s.enviar(EventoModelo.USUARIO_REGISTRADO, CodecModelo.codificar(s.jugador));
    }
    
    synchronized void crear(SesionCliente s, String nombreSala, String clave, int max) {
        String error = null;
        if (s.jugador == null) error = "Primero debes registrarte";
        else if (s.sala != null || s.solicitudSala != -1) error = "Ya participas en una partida";
        if (error == null) error = Validaciones.nombreSala(nombreSala);
        if (error == null) error = Validaciones.claveSala(clave);
        if (error == null) error = Validaciones.maxJugadores(max);
        if (error != null) {
            s.enviar(EventoModelo.CONFIGURACION_RECHAZADA, error);
            return;
        }
        s.sala = reglas.crearPartida(nombreSala, clave.trim(), max, s.jugador);
        colas.put(s.sala.getIdPartida(), new ArrayDeque<>());
        log(s.jugador.getNombre() + " creo la sala \"" + s.sala.getNombre() + "\" (" + max + " jugadores)");
        s.enviar(EventoModelo.PARTIDA_CREADA, CodecModelo.codificar(s.sala), "Partida creada");
        difundirSalas();
    }

    synchronized void unirse(SesionCliente s, int idSala, String clave) {
        String error = null;
        EstadoPartida sala = null;
        SesionCliente anfitrion = null;
        if (s.jugador == null) {
            error = "Primero debes registrarte";
        } else if (s.sala != null || s.solicitudSala != -1) {
            error = "Ya participas en una partida o tienes una solicitud pendiente";
        } else {
            for (EstadoPartida p : reglas.listarSalasDisponibles()) {
                if (p.getIdPartida() == idSala) sala = p;
            }
            if (sala == null) error = "La sala ya no esta disponible";
            else if (sala.estaLlena()) error = "La sala está llena";
            else if (!reglas.validarClave(idSala, clave)) error = "Clave incorrecta";
            else {
                anfitrion = anfitrionDe(sala);
                if (anfitrion == null) error = "La sala ya no está disponible";
            }
        }
        if (error != null) {
            s.enviar(EventoModelo.UNION_RECHAZADA, error);
            return;
        }
        Deque<SesionCliente> cola = colas.computeIfAbsent(idSala, k -> new ArrayDeque<>());
        cola.addLast(s);
        s.solicitudSala = idSala;
        log(s.jugador.getNombre() + " pide unirse a \"" + sala.getNombre() + "\"");
        s.enviar(EventoModelo.SOLICITUD_ENVIADA, CodecModelo.codificar(sala),
                "Solicitud enviada al anfitrion de \"" + sala.getNombre() + "\"");
        anfitrion.enviar(EventoModelo.SOLICITUD_RECIBIDA, CodecModelo.codificar(sala), textoCola(idSala),
                s.jugador.getNombre());
    }

    synchronized void cancelarSolicitud(SesionCliente s) {
        if (s.solicitudSala == -1) return;
        int id = s.solicitudSala;
        s.solicitudSala = -1;
        Deque<SesionCliente> cola = colas.get(id);
        if (cola != null && cola.remove(s)) {
            EstadoPartida sala = salaPorId(id);
            SesionCliente anf = sala == null ? null : anfitrionDe(sala);
            if (anf != null) {
                anf.enviar(EventoModelo.SOLICITUD_RESUELTA, CodecModelo.codificar(sala), textoCola(id),
                        s.jugador.getNombre() + " cancelo su solicitud");
            }
        }
    }

    synchronized void aceptar(SesionCliente s) {
        EstadoPartida sala = s.sala;
        String error = null;
        Deque<SesionCliente> cola = sala == null ? null : colas.get(sala.getIdPartida());
        if (!esAnfitrion(s)) error = "Solo el anfitrion puede aceptar solicitudes";
        else if (cola == null || cola.isEmpty()) error = "No hay solicitudes pendientes";
        else if (sala.estaLlena()) error = "La sala esta llena";
        if (error != null) {
            s.enviar(EventoModelo.RESOLUCION_INVALIDA, CodecModelo.codificar(sala), error);
            return;
        }
        SesionCliente nuevo = cola.pollFirst();
        nuevo.solicitudSala = -1;
        EstadoPartida e = reglas.agregarJugador(sala.getIdPartida(), nuevo.jugador);
        if (e == null) {
            nuevo.enviar(EventoModelo.UNION_RECHAZADA, "La sala ya no está disponible");
            s.enviar(EventoModelo.RESOLUCION_INVALIDA, CodecModelo.codificar(sala),
                    "No fue posible agregar a " + nuevo.jugador.getNombre());
            return;
        }
        nuevo.sala = e;
        log(nuevo.jugador.getNombre() + " entro a \"" + e.getNombre() + "\" (" + e.getJugadores().size() + "/" + e.getMaxJugadores() + ")");
        String estado = CodecModelo.codificar(e);
        nuevo.enviar(EventoModelo.UNION_ACEPTADA, estado, "Te aceptaron en \"" + e.getNombre() + "\"");
        s.enviar(EventoModelo.JUGADOR_UNIDO, estado, textoCola(e.getIdPartida()), nuevo.jugador.getNombre());
        for (SesionCliente m : miembros(e)) {
            if (m != s && m != nuevo) {
                m.enviar(EventoModelo.ESTADO_ACTUALIZADO, estado, nuevo.jugador.getNombre() + " se unio");
            }
        }
        if (e.estaLlena() && !cola.isEmpty()) {
            for (SesionCliente r : cola) {
                r.solicitudSala = -1;
                r.enviar(EventoModelo.UNION_RECHAZADA, "La sala se lleno");
            }
            cola.clear();
            s.enviar(EventoModelo.SOLICITUD_RESUELTA, estado, textoCola(e.getIdPartida()),
                    "La sala se lleno: se descartaron las solicitudes restantes");
        }
        difundirSalas();
    }

    synchronized void rechazar(SesionCliente s) {
        EstadoPartida sala = s.sala;
        String error = null;
        Deque<SesionCliente> cola = sala == null ? null : colas.get(sala.getIdPartida());
        if (!esAnfitrion(s)) error = "Solo el anfitrion puede rechazar solicitudes";
        else if (cola == null || cola.isEmpty()) error = "No hay solicitudes pendientes";
        if (error != null) {
            s.enviar(EventoModelo.RESOLUCION_INVALIDA, CodecModelo.codificar(sala), error);
            return;
        }
        SesionCliente r = cola.pollFirst();
        r.solicitudSala = -1;
        r.enviar(EventoModelo.UNION_RECHAZADA, "El anfitrion rechazo tu solicitud");
        s.enviar(EventoModelo.SOLICITUD_RESUELTA, CodecModelo.codificar(sala), textoCola(sala.getIdPartida()),
                "Rechazaste a " + r.jugador.getNombre());
    }

    synchronized void listo(SesionCliente s, boolean listo) {
        EstadoPartida sala = s.sala;
        if (s.jugador == null || sala == null) return;
        String error = null;
        if (!EstadoPartida.ESPERANDO.equals(sala.getEstado())) error = "La partida ya inicio";
        else if (esAnfitrion(s)) error = "El anfitrión siempre esta listo";
        if (error != null) {
            s.enviar(EventoModelo.ESTADO_ACTUALIZADO, CodecModelo.codificar(sala), error);
            return;
        }
        if (s.jugador.isPreparado() == listo) return;                       
        reglas.cambiarPreparado(sala.getIdPartida(), s.jugador.getId(), listo);
        log(s.jugador.getNombre() + (listo ? " está listo" : " ya no está listo") + " en \"" + sala.getNombre() + "\"");
        String estado = CodecModelo.codificar(sala);
        String msg = s.jugador.getNombre() + (listo ? " está listo" : " ya no está listo");
        for (SesionCliente m : miembros(sala)) {
            m.enviar(EventoModelo.ESTADO_ACTUALIZADO, estado, msg);
        }
    }
    
    synchronized void iniciar(SesionCliente s, int idPartida) {
        EstadoPartida sala = s.sala;
        String error = null;
        if (s.jugador == null || sala == null || sala.getIdPartida() != idPartida) error = "No perteneces a esa partida";
        else if (!esAnfitrion(s)) error = "Solo el anfitrión puede iniciar la partida";
        else if (!reglas.puedeIniciar(idPartida)) error = reglas.motivoBloqueoInicio(idPartida);
        if (error != null) {
            s.enviar(EventoModelo.INICIO_RECHAZADO, CodecModelo.codificar(sala), error);
            return;
        }
        EstadoPartida e = reglas.iniciarPartida(idPartida);
        log("Partida \"" + e.getNombre() + "\" iniciada con " + e.getJugadores().size() + " jugadores");
        Deque<SesionCliente> cola = colas.get(idPartida);
        if (cola != null) {
            for (SesionCliente r : cola) {
                r.solicitudSala = -1;
                r.enviar(EventoModelo.UNION_RECHAZADA, "La partida ya inició");
            }
            cola.clear();
        }
        String estado = CodecModelo.codificar(e);
        for (SesionCliente m : miembros(e)) {
            m.enviar(EventoModelo.PARTIDA_INICIADA, estado, "Partida iniciada");
        }
        difundirSalas();
        arrancarJuego(e);
    }

    /** Crea el juego de la sala (tuberias y filtros de Parchis.rar) y manda el tablero inicial a todos. */
    private void arrancarJuego(EstadoPartida sala) {
        Map<MODELO.Color, SesionCliente> porColor = new EnumMap<>(MODELO.Color.class);
        for (SesionCliente m : miembros(sala)) {
            porColor.put(MODELO.Color.valueOf(m.jugador.getColor()), m);
        }
        ServicioJuego juego = new ServicioJuego(sala.getIdPartida(), porColor);
        juegos.put(sala.getIdPartida(), juego);
        juego.arrancar();
    }

    synchronized void tirar(SesionCliente s) {
        ServicioJuego juego = juegoDe(s);
        if (juego == null) return;
        juego.tirarDado(s);
        if (juego.terminada()) cerrarSalaTerminada(s.sala);
    }

    synchronized void mover(SesionCliente s, int idFicha) {
        ServicioJuego juego = juegoDe(s);
        if (juego == null) return;
        juego.moverFicha(s, idFicha);
        if (juego.terminada()) cerrarSalaTerminada(s.sala);
    }

    private ServicioJuego juegoDe(SesionCliente s) {
        if (s.jugador == null || s.sala == null) {
            s.enviar(EventoModelo.ERROR_JUEGO, "No participas en ninguna partida");
            return null;
        }
        ServicioJuego juego = juegos.get(s.sala.getIdPartida());
        if (juego == null) {
            s.enviar(EventoModelo.ERROR_JUEGO, "La partida todavía no empieza");
        }
        return juego;
    }

    // ------------------------------------------------------------------ desconexion en plena partida
    /**
     * Alguien cerro la ventana (o se le cayo la conexion) SIN pulsar Abandonar en plena partida: no se cierra la sala.
     * Se guarda su sitio, la partida queda en pausa y se avisa al resto; el anfitrion decide si espera o la termina.
     * Devuelve false si no aplica (no estaba jugando, o ya no queda nadie conectado en la sala).
     */
    private boolean esperarReconexion(SesionCliente s) {
        if (s.jugador == null || s.sala == null) return false;
        EstadoPartida sala = s.sala;
        int id = sala.getIdPartida();
        ServicioJuego juego = juegos.get(id);
        if (juego == null || juego.terminada() || !EstadoPartida.EN_CURSO.equals(sala.getEstado())) return false;
        List<SesionCliente> restantes = miembros(sala);          // s ya no esta en "sesiones"
        if (restantes.isEmpty()) return false;                   // nadie queda para esperar o decidir

        List<SesionCliente> listaAusentes = ausentes.computeIfAbsent(id, k -> new ArrayList<>());
        if (!listaAusentes.contains(s)) {
            juego.marcarAusente(s);
            listaAusentes.add(s);
        }
        porJugador.remove(s.jugador.getId());
        String nombre = s.jugador.getNombre();
        log(nombre + " perdió la conexión en plena partida de \"" + sala.getNombre() + "\": se espera su regreso");
        String msg = nombre + " se desconectó. La partida queda en pausa hasta que vuelva o el anfitrión la termine.";
        String lista = Campos.empaquetar(juego.listaAusentes());
        for (SesionCliente m : restantes) {
            m.enviar(EventoModelo.JUGADOR_DESCONECTADO, nombre, lista, msg);
        }
        return true;
    }

    private SesionCliente ausentePorNombre(String nombre) {
        if (nombre == null) return null;
        String n = nombre.trim();
        for (List<SesionCliente> l : ausentes.values()) {
            for (SesionCliente a : l) {
                if (a.jugador != null && a.jugador.getNombre().equalsIgnoreCase(n)) return a;
            }
        }
        return null;
    }

    /** Quien se registra con el nombre de un jugador caido vuelve a su partida, a su color y a su turno. */
    private boolean reanudar(SesionCliente s, SesionCliente previa) {
        EstadoPartida sala = previa.sala;
        int id = sala.getIdPartida();
        ServicioJuego juego = juegos.get(id);
        List<SesionCliente> lista = ausentes.get(id);
        if (juego == null || lista == null || !lista.remove(previa)) {
            reglas.liberarNombre(previa.jugador.getNombre());   // dato huerfano: se limpia y se registra con normalidad
            if (lista != null && lista.isEmpty()) ausentes.remove(id);
            return false;
        }
        if (lista.isEmpty()) ausentes.remove(id);
        s.jugador = previa.jugador;
        s.sala = sala;
        porJugador.put(s.jugador.getId(), s);
        juego.reconectar(s);
        String nombre = s.jugador.getNombre();
        log(nombre + " volvió a la partida \"" + sala.getNombre() + "\"");

        String faltan = Campos.empaquetar(juego.listaAusentes());
        s.enviar(EventoModelo.USUARIO_REGISTRADO, CodecModelo.codificar(s.jugador));
        s.enviar(EventoModelo.PARTIDA_REANUDADA, CodecModelo.codificar(sala), "Volviste a la partida", faltan);
        juego.reenviarEstado(s);
        String resto = juego.enPausa() ? " Aún falta: " + juego.nombresAusentes() + "." : " La partida continúa.";
        for (SesionCliente m : miembros(sala)) {
            if (m != s) m.enviar(EventoModelo.JUGADOR_RECONECTADO, nombre, faltan, nombre + " se reconectó." + resto);
        }
        return true;
    }

    /** El anfitrion decide no esperar mas: la partida termina para todos. Solo vale mientras falte alguien. */
    synchronized void terminar(SesionCliente s) {
        EstadoPartida sala = s.sala;
        if (s.jugador == null || sala == null || !EstadoPartida.EN_CURSO.equals(sala.getEstado())) {
            s.enviar(EventoModelo.ERROR_JUEGO, "No participas en ninguna partida en curso");
            return;
        }
        if (!esAnfitrion(s)) {
            s.enviar(EventoModelo.ERROR_JUEGO, "Solo el anfitrión puede terminar la partida");
            return;
        }
        ServicioJuego juego = juegos.get(sala.getIdPartida());
        if (juego == null || !juego.enPausa()) {
            s.enviar(EventoModelo.ERROR_JUEGO, "Ya no falta ningún jugador: la partida continúa");
            return;
        }
        int id = sala.getIdPartida();
        String quienes = juego.nombresAusentes();
        List<SesionCliente> todos = miembros(sala);
        juegos.remove(id);
        colas.remove(id);
        reglas.cerrarPartida(id);
        liberarAusentes(id);
        log("El anfitrión terminó la partida \"" + sala.getNombre() + "\" (no volvió: " + quienes + ")");
        for (SesionCliente m : todos) {
            reiniciar(m);
            m.enviar(EventoModelo.PARTIDA_CERRADA, "El anfitrión terminó la partida porque no volvió: " + quienes + ".");
        }
        difundirSalas();
    }

    /** Se acabo la partida: los nombres de quienes no volvieron quedan libres otra vez. */
    private void liberarAusentes(int idSala) {
        List<SesionCliente> l = ausentes.remove(idSala);
        if (l == null) return;
        for (SesionCliente a : l) {
            if (sesiones.contains(a)) {
                // Abandono voluntario: el cliente sigue conectado y conserva su registro.
                reiniciar(a);
                if (a.jugador != null) porJugador.put(a.jugador.getId(), a);
            } else if (a.jugador != null) {
                // Desconexión real: el nombre queda libre si no vuelve.
                reglas.liberarNombre(a.jugador.getNombre());
            }
        }
    }

    /** Hay ganador: la sala se elimina y todos quedan libres para crear o unirse a otra partida. */
    private void cerrarSalaTerminada(EstadoPartida sala) {
        int id = sala.getIdPartida();
        List<SesionCliente> todos = miembros(sala);
        juegos.remove(id);
        colas.remove(id);
        reglas.cerrarPartida(id);
        liberarAusentes(id);
        for (SesionCliente m : todos) reiniciar(m);
        log("Terminó la partida \"" + sala.getNombre() + "\"");
        difundirSalas();
    }

    /** Alguien se fue en pleno juego (boton Abandonar o se cayo su conexion): la partida termina para todos. */
    private void cerrarSalaPorAbandono(SesionCliente quien, EstadoPartida sala, boolean avisar) {
        int id = sala.getIdPartida();
        String nombre = quien.jugador.getNombre();
        List<SesionCliente> resto = miembros(sala);
        resto.remove(quien);
        juegos.remove(id);
        colas.remove(id);
        reglas.cerrarPartida(id);
        liberarAusentes(id);
        reiniciar(quien);
        log(nombre + " abandonó la partida en curso \"" + sala.getNombre() + "\"");
        if (avisar) quien.enviar(EventoModelo.PARTIDA_ABANDONADA, SALISTE);
        for (SesionCliente m : resto) {
            reiniciar(m);
            m.enviar(EventoModelo.PARTIDA_CERRADA, nombre + " abandonó la partida. La partida terminó.");
        }
        difundirSalas();
    }


    /**
     * Un jugador invitado abandona voluntariamente durante la partida.
     * Se conserva su plaza como ausente para que el juego no se cierre y el
     * anfitrión reciba el mismo aviso que ante una desconexión inesperada.
     */
    private void pausarPorAbandono(SesionCliente quien, EstadoPartida sala, boolean avisar) {
        int id = sala.getIdPartida();
        ServicioJuego juego = juegos.get(id);
        if (juego == null || juego.terminada()) {
            if (avisar) quien.enviar(EventoModelo.PARTIDA_ABANDONADA, SALISTE);
            return;
        }
        List<SesionCliente> restantes = miembros(sala);
        restantes.remove(quien);
        if (restantes.isEmpty()) {
            cerrarSalaPorAbandono(quien, sala, avisar);
            return;
        }
        boolean yaAusente = ausentes.computeIfAbsent(id, k -> new ArrayList<>()).contains(quien);
        if (!yaAusente) {
            juego.marcarAusente(quien);
            ausentes.get(id).add(quien);
        }
        String nombre = quien.jugador.getNombre();
        String lista = Campos.empaquetar(juego.listaAusentes());
        String msg = nombre + " abandonó la partida. La partida queda en pausa hasta que vuelva o el anfitrión la termine.";
        log(nombre + " abandonó voluntariamente la partida " + sala.getNombre() + "; el anfitrión conserva el control");
        for (SesionCliente m : restantes) {
            m.enviar(EventoModelo.JUGADOR_DESCONECTADO, nombre, lista, msg);
        }
        if (avisar) quien.enviar(EventoModelo.PARTIDA_ABANDONADA, SALISTE);
    }

    synchronized void abandonar(SesionCliente s, boolean avisar) {
        if (s.jugador == null) return;
        if (s.sala == null) {
            boolean habiaSolicitud = s.solicitudSala != -1;
            cancelarSolicitud(s);
            if (avisar && habiaSolicitud) s.enviar(EventoModelo.PARTIDA_ABANDONADA, SALISTE);
            return;
        }
        EstadoPartida sala = s.sala;
        if (EstadoPartida.EN_CURSO.equals(sala.getEstado())) {
            // El anfitrión conserva el control de la sala. Si abandona un invitado,
            // la partida se pausa y el anfitrión decide si espera o la termina.
            if (esAnfitrion(s)) {
                cerrarSalaPorAbandono(s, sala, avisar);
            } else {
                pausarPorAbandono(s, sala, avisar);
            }
            return;
        }
        int id = sala.getIdPartida();
        boolean eraAnfitrion = esAnfitrion(s);
        List<SesionCliente> resto = miembros(sala);
        resto.remove(s);
        reglas.abandonar(id, s.jugador.getId());
        reiniciar(s);
        log((s.jugador == null ? "?" : s.jugador.getNombre()) + " salio de \"" + sala.getNombre() + "\"");
        if (avisar) s.enviar(EventoModelo.PARTIDA_ABANDONADA, SALISTE);
        if (eraAnfitrion) {
            for (SesionCliente m : resto) {
                reiniciar(m);
                m.enviar(EventoModelo.PARTIDA_CERRADA, "El anfitrion cerro la sala");
            }
            Deque<SesionCliente> cola = colas.remove(id);
            if (cola != null) {
                for (SesionCliente r : cola) {
                    r.solicitudSala = -1;
                    r.enviar(EventoModelo.UNION_RECHAZADA, "La sala se cerro");
                }
            }
        } else {
            String estado = CodecModelo.codificar(sala);
            for (SesionCliente m : resto) {
                m.enviar(EventoModelo.ESTADO_ACTUALIZADO, estado, "Un jugador salió de o partida");
            }
        }
        difundirSalas();
    }

    synchronized void enviarSalas(SesionCliente s) {
        s.enviar(mensajeSalas());
    }

    private void difundirSalas() {
        String[] m = mensajeSalas();
        for (SesionCliente s : sesiones) s.enviar(m);
    }

    private String[] mensajeSalas() {
        List<String> m = new ArrayList<>();
        m.add(EventoModelo.SALAS_ACTUALIZADAS);
        for (EstadoPartida p : reglas.listarSalasDisponibles()) m.add(CodecModelo.codificar(p));
        return m.toArray(new String[0]);
    }

    private boolean esAnfitrion(SesionCliente s) {
        return s.jugador != null && s.sala != null && s.jugador.isEsAnfitrion();
    }

    private void reiniciar(SesionCliente s) {
        s.sala = null;
        if (s.jugador != null) {
            s.jugador.setEsAnfitrion(false);
            s.jugador.setPreparado(false);
            s.jugador.setColor(null);
        }
    }

    private List<SesionCliente> miembros(EstadoPartida sala) {
        List<SesionCliente> r = new ArrayList<>();
        for (SesionCliente s : sesiones) {
            if (s.sala != null && s.sala.getIdPartida() == sala.getIdPartida()) r.add(s);
        }
        return r;
    }

    private SesionCliente anfitrionDe(EstadoPartida sala) {
        for (Jugador j : sala.getJugadores()) {
            if (j.isEsAnfitrion()) return porJugador.get(j.getId());
        }
        return null;
    }

    private EstadoPartida salaPorId(int id) {
        for (SesionCliente s : sesiones) {
            if (s.sala != null && s.sala.getIdPartida() == id) return s.sala;
        }
        return null;
    }

    private String textoCola(int idSala) {
        List<Jugador> js = new ArrayList<>();
        Deque<SesionCliente> cola = colas.get(idSala);
        if (cola != null) {
            for (SesionCliente r : cola) js.add(r.jugador);
        }
        return CodecModelo.codificarJugadores(js);
    }
}
