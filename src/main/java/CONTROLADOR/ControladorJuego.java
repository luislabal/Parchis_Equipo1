package CONTROLADOR;

import MODELO.ModeloPartida;

public class ControladorJuego {

    private final ModeloPartida modelo;

    public ControladorJuego(ModeloPartida modelo) {
        this.modelo = modelo;
    }

    public void tirarDado() {
        modelo.tirarDado();
    }

    public void moverFicha(int idFicha) {
        modelo.moverFicha(idFicha);
    }

    public void terminarPartida() {
        modelo.terminarPartida();
    }

    public void abandonarPartida() {
        modelo.abandonarPartida();
    }
}
