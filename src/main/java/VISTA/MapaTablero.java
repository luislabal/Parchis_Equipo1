package VISTA;

import MODELO.Color;
import MODELO.Ficha;
import MODELO.Tablero;


final class MapaTablero {

    private MapaTablero() { }

   
    private static final double X_IZQ = 230, X_CEN = 304.5, X_DER = 379;
    private static final double Y_SUP = 231, Y_CEN = 304.5, Y_INF = 378;
    
    private static final double[] FILAS_SUP = {17.5, 44.5, 71.5, 98.5, 125.5, 152.5, 179.5, 206.5};
    private static final double[] FILAS_INF = {402, 429.5, 456.5, 484, 511.5, 538.5, 565.5, 592.5};
    private static final double[] COLS_IZQ = {15.5, 42.5, 69.8, 97.2, 124.5, 151.5, 178.5, 206};
    private static final double[] COLS_DER = {402, 429.5, 456.5, 484, 511.5, 538.5, 565.5, 592.5};

   
    private static final double[][] CASILLA = new double[Tablero.CASILLAS + 1][];

    static {
        for (int n = 1; n <= 8; n++)   CASILLA[n] = new double[]{X_DER, FILAS_INF[8 - n]};     
        for (int n = 9; n <= 16; n++)  CASILLA[n] = new double[]{COLS_DER[n - 9], Y_INF};      
        CASILLA[17] = new double[]{COLS_DER[7], Y_CEN};
        for (int n = 18; n <= 25; n++) CASILLA[n] = new double[]{COLS_DER[25 - n], Y_SUP};    
        for (int n = 26; n <= 33; n++) CASILLA[n] = new double[]{X_DER, FILAS_SUP[33 - n]};    
        CASILLA[34] = new double[]{X_CEN, FILAS_SUP[0]};
        for (int n = 35; n <= 42; n++) CASILLA[n] = new double[]{X_IZQ, FILAS_SUP[n - 35]};    
        for (int n = 43; n <= 50; n++) CASILLA[n] = new double[]{COLS_IZQ[50 - n], Y_SUP};     
        CASILLA[51] = new double[]{COLS_IZQ[0], Y_CEN};
        for (int n = 52; n <= 59; n++) CASILLA[n] = new double[]{COLS_IZQ[n - 52], Y_INF};    
        for (int n = 60; n <= 67; n++) CASILLA[n] = new double[]{X_IZQ, FILAS_INF[n - 60]};    
        CASILLA[68] = new double[]{X_CEN, FILAS_INF[7]};
    }

    
    private static double[][] casa(Color c) {
        switch (c) {
            case AMARILLO: return new double[][]{{472.5, 497.5}, {512.5, 467.5}, {512.5, 537.5}, {552.5, 497.5}};
            case AZUL:     return new double[][]{{512.5, 137.5}, {562.5, 97.5}, {512.5, 57.5}, {462.5, 97.5}};
            case ROJO:     return new double[][]{{92.5, 137.5}, {52.5, 97.5}, {142.5, 97.5}, {92.5, 57.5}};
            default:       return new double[][]{{142.5, 497.5}, {62.5, 497.5}, {102.5, 467.5}, {102.5, 537.5}};  
        }
    }

   
    private static double[] pasillo(Color c, int k) {
        switch (c) {
            case AMARILLO: return new double[]{X_CEN, FILAS_INF[7 - k]};
            case AZUL:     return new double[]{COLS_DER[7 - k], Y_CEN};
            case ROJO:     return new double[]{X_CEN, FILAS_SUP[k]};
            default:       return new double[]{COLS_IZQ[k], Y_CEN};      
        }
    }

    
    private static double[] meta(Color c, int idx) {
        double cx, cy;
        switch (c) {
            case AMARILLO: cx = 304.5; cy = 352; break;
            case AZUL:     cx = 352;   cy = 304.5; break;
            case ROJO:     cx = 304.5; cy = 257; break;
            default:       cx = 257;   cy = 304.5; break;               
        }
        double dx = (idx % 2 == 0) ? -13 : 13;
        double dy = (idx < 2) ? -13 : 13;
        return new double[]{cx + dx, cy + dy};
    }

    
    static double[] casillaCircuito(int n) {
        return CASILLA[n].clone();
    }

    static double[] posicion(Color color, int pasos, int idx) {
        if (pasos <= Ficha.CASA) return casa(color)[idx].clone();
        if (pasos <= Ficha.FIN_CIRCUITO) {
            int n = ((color.salida - 1) + (pasos - 1)) % Tablero.CASILLAS + 1;
            return CASILLA[n].clone();
        }
        if (pasos < Ficha.META) return pasillo(color, pasos - Ficha.FIN_CIRCUITO);
        return meta(color, idx);
    }
}
