package MODELO;

import java.util.List;

public interface IReglasJuego {
    boolean puedeIniciar(int idSala);
    EstadoPartida iniciarPartida(int idSala);
    String motivoBloqueoInicio(int idSala);
    boolean nombreDisponible(String nombre);
    Jugador registrarJugador(String nombre);
    void liberarNombre(String nombre);
    EstadoPartida crearPartida(String nombreSala, String clave, int maxJugadores, Jugador anfitrion);
    List<EstadoPartida> listarSalasDisponibles();
    boolean validarClave(int idSala, String clave);
    EstadoPartida agregarJugador(int idSala, Jugador jugador);
    EstadoPartida cambiarPreparado(int idSala, int idJugador, boolean listo);
    void abandonar(int idSala, int idJugador);
    void cerrarPartida(int idSala);
}
