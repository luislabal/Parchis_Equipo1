package MODELO;

public final class Protocolo {

    private Protocolo() { }

    public static final String REGISTRAR = "REGISTRAR";
    public static final String CREAR = "CREAR";
    public static final String UNIRSE = "UNIRSE";
    public static final String CANCELAR_SOLICITUD = "CANCELAR_SOLICITUD";
    public static final String ACEPTAR = "ACEPTAR";
    public static final String RECHAZAR = "RECHAZAR";
    public static final String LISTO = "LISTO";
    public static final String INICIAR = "INICIAR";
    public static final String ABANDONAR = "ABANDONAR";
    public static final String SALAS = "SALAS";
    public static final String TIRAR = "TIRAR";
    public static final String MOVER = "MOVER";
    public static final String TERMINAR = "TERMINAR";
    public static final int PUERTO_POR_DEFECTO = 5000;
    public static final int PUERTO_DESCUBRIMIENTO = 5001;
    public static final String MSG_BUSCAR = "PARCHIS_BUSCAR";
    public static final String MSG_AQUI = "PARCHIS_AQUI";
}
