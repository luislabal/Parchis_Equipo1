package VISTA;

import CONTROLADOR.Aplicacion;
import CONTROLADOR.Aplicacion.EstadoConexion;
import MODELO.EventoModelo;
import MODELO.IObservador;
import MODELO.ModeloPartida;

public class Interfaz extends javax.swing.JFrame implements IObservador {

    private final ModeloPartida modelo;


    public Interfaz() {
        this(Aplicacion.getModelo());
    }

    public Interfaz(ModeloPartida modelo) {
        initComponents();
        this.modelo = modelo;
        setLocationRelativeTo(null);
        actualizarEstadoConexion();
        modelo.agregarObservador(this);
    }

   
    private void actualizarEstadoConexion() {
        EstadoConexion e = Aplicacion.getEstadoConexion();
        switch (e) {
            case CONECTADO:
                lblEstados.setText("Estado: Conectado");
                lblEstados.setForeground(new java.awt.Color(0, 153, 0));
                lblEstados.setToolTipText("Conectado al servidor " + Aplicacion.getServidorActual());
                lblEstados.setCursor(java.awt.Cursor.getDefaultCursor());
                break;
            case CONECTANDO:
                lblEstados.setText("Estado: Conectando...");
                lblEstados.setForeground(new java.awt.Color(204, 122, 0));
                lblEstados.setToolTipText("Iniciando el servidor local");
                lblEstados.setCursor(java.awt.Cursor.getDefaultCursor());
                break;
            default:
                lblEstados.setText("Estado: Desconectado");
                lblEstados.setForeground(new java.awt.Color(204, 0, 0));
                lblEstados.setToolTipText("Sin servidor local. Se reintenta solo");
                lblEstados.setCursor(java.awt.Cursor.getDefaultCursor());
                break;
        }
        actualizarBotones();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        jTree1 = new javax.swing.JTree();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        btnConfigurarP = new javax.swing.JButton();
        btnUnirse = new javax.swing.JButton();
        btnusuario = new javax.swing.JButton();
        btnRegistrar = new javax.swing.JButton();
        lblEstados = new javax.swing.JLabel();

        jScrollPane1.setViewportView(jTree1);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel2.setFont(new java.awt.Font("Arial", 1, 36)); // NOI18N
        jLabel2.setText("PARCHIS");

        btnConfigurarP.setText("Configurar partida");
        btnConfigurarP.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnConfigurarPActionPerformed(evt);
            }
        });

        btnUnirse.setText("Unirse a la Partida");
        btnUnirse.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUnirseActionPerformed(evt);
            }
        });

        btnusuario.setText("Usuario");
        btnusuario.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnusuarioActionPerformed(evt);
            }
        });

        btnRegistrar.setText("Registrarse");
        btnRegistrar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRegistrarActionPerformed(evt);
            }
        });

        lblEstados.setText("Estado:");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(241, 241, 241)
                        .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 174, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(252, 252, 252)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(btnUnirse)
                            .addComponent(btnConfigurarP)
                            .addComponent(btnusuario, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnRegistrar, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(245, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(lblEstados, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(47, 47, 47))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblEstados)
                .addGap(51, 51, 51)
                .addComponent(jLabel2)
                .addGap(41, 41, 41)
                .addComponent(btnConfigurarP, javax.swing.GroupLayout.PREFERRED_SIZE, 49, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnUnirse, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnusuario, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnRegistrar, javax.swing.GroupLayout.PREFERRED_SIZE, 55, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(105, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnConfigurarPActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnConfigurarPActionPerformed
       ConfigurarPartida nd = new ConfigurarPartida();
       nd.setVisible(true);
       this.dispose();
    }//GEN-LAST:event_btnConfigurarPActionPerformed

    private void btnUnirseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUnirseActionPerformed
        UnirseSalas ns = new UnirseSalas();
        ns.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnUnirseActionPerformed

    private void btnusuarioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnusuarioActionPerformed
       InfoUsuario iu = new InfoUsuario();
       iu.setVisible(true);
       this.dispose();
    }//GEN-LAST:event_btnusuarioActionPerformed

    private void btnRegistrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegistrarActionPerformed
        Registro rg = new Registro();
        rg.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnRegistrarActionPerformed

 
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(Interfaz.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(Interfaz.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(Interfaz.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(Interfaz.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                avisarSiSePierdeLaConexion();
                abrirTableroAlVolverAPartida();
                Aplicacion.iniciarConexionAutomatica();
                new Interfaz().setVisible(true);
            }
        });
    }


    private static void abrirTableroAlVolverAPartida() {
        Aplicacion.getModelo().agregarObservador(new IObservador() {
            @Override
            public void actualizar(EventoModelo e) {
                if (!EventoModelo.PARTIDA_REANUDADA.equals(e.getTipo())) return;
                Tablero tablero = new Tablero();
                tablero.setVisible(true);
                for (java.awt.Window w : java.awt.Window.getWindows()) {
                    if (w != tablero) w.dispose();
                }
            }
        });
    }

    private static void avisarSiSePierdeLaConexion() {
        Aplicacion.getModelo().agregarObservador(new IObservador() {
            @Override
            public void actualizar(EventoModelo e) {
                if (EventoModelo.CONEXION_PERDIDA.equals(e.getTipo())) {
                    volverAlMenuPorDesconexion(e.getMensaje());
                }
            }
        });
    }

 
    
    private static void volverAlMenuPorDesconexion(String motivo) {
        Aplicacion.alPerderConexion();
        for (java.awt.Window w : java.awt.Window.getWindows()) w.dispose();
        Interfaz menu = new Interfaz();
        menu.setVisible(true);
        javax.swing.JOptionPane.showMessageDialog(menu,
                motivo + ".\nSe intentara reconectar automaticamente.\nCuando vuelva la conexion tendras que registrarte de nuevo.",
                "Conexion perdida", javax.swing.JOptionPane.WARNING_MESSAGE);
    }

    private void actualizarBotones() {
        boolean conectado = Aplicacion.estaConectado();
        boolean registrado = modelo.haySesion();
        boolean ocupado = modelo.estaEnPartida() || modelo.haySolicitudPropiaPendiente();
        String nombre = registrado ? modelo.getUsuarioActual().getNombre() : "";
        setTitle(registrado ? "Parchís - " + nombre : "Parchís");

        btnRegistrar.setEnabled(!registrado && conectado);
        btnRegistrar.setToolTipText(registrado ? "Ya estás registrado como " + nombre
                : (conectado ? "Registrate para poder jugar" : "Sin conexion con el servidor"));

        String motivo = !conectado ? "Sin conexion con el servidor"
                : (!registrado ? "Primero debes registrarte" : (ocupado ? "Ya participas en una partida" : null));
        btnConfigurarP.setEnabled(motivo == null);
        btnConfigurarP.setToolTipText(motivo == null ? "Crear una nueva partida" : motivo);
        btnUnirse.setEnabled(motivo == null);
        btnUnirse.setToolTipText(motivo == null ? "Buscar una sala y solicitar unirte" : motivo);

        btnusuario.setEnabled(registrado);
        btnusuario.setToolTipText(registrado ? "Ver tu informacion" : "Primero debes registrarte");
    }

    @Override
    public void actualizar(EventoModelo evento) {
        switch (evento.getTipo()) {
            case EventoModelo.USUARIO_REGISTRADO:
            case EventoModelo.PARTIDA_ABANDONADA:
            case EventoModelo.PARTIDA_CERRADA:
                actualizarBotones();
                break;
            case EventoModelo.ESTADO_CONEXION:
                actualizarEstadoConexion();
                break;
            default:
                break;
        }
    }

    @Override
    public void dispose() {
        if (modelo != null) {
            modelo.quitarObservador(this);
        }
        super.dispose();
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnConfigurarP;
    private javax.swing.JButton btnRegistrar;
    private javax.swing.JButton btnUnirse;
    private javax.swing.JButton btnusuario;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTree jTree1;
    private javax.swing.JLabel lblEstados;
    // End of variables declaration//GEN-END:variables
}
