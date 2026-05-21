import org.apache.xmlrpc.XmlRpcClient;
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import java.util.Vector;

/**
 * ChatUserImpl: Client chat avec interface Swing.
 * Implémente ChatUser localement (displayMessage est appelé
 * par le thread de polling, et non plus par le serveur comme en RMI).
 * Plus besoin d'étendre UnicastRemoteObject.
 */
public class ChatUserImpl extends JFrame implements ChatUser {

    private String       title   = "Logiciel de discussion en ligne";
    private String       pseudo  = null;
    private XmlRpcClient client  = null;
    private boolean      running = false;

    // --- Swing components ---
    private JTextArea  txtOutput  = new JTextArea();
    private JTextField txtMessage = new JTextField();
    private JButton    btnSend    = new JButton("Envoyer");
    private JButton    btnQuit    = new JButton("Quitter");

    // -----------------------------------------------------------------------
    // Constructor
    // -----------------------------------------------------------------------
    public ChatUserImpl() {
        super();
        createIHM();
        requestPseudo();
        connectToServer();
    }

    // -----------------------------------------------------------------------
    // GUI creation
    // -----------------------------------------------------------------------
    public void createIHM() {
        JPanel panel = (JPanel) this.getContentPane();
        JScrollPane sclPane = new JScrollPane(txtOutput);
        panel.add(sclPane, BorderLayout.CENTER);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.add(this.txtMessage, BorderLayout.CENTER);
        southPanel.add(this.btnSend,    BorderLayout.EAST);
        southPanel.add(this.btnQuit,    BorderLayout.WEST);
        panel.add(southPanel, BorderLayout.SOUTH);

        // Fermeture de fenêtre → unsubscribe puis quitter
        this.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                window_windowClosing(e);
            }
        });

        btnQuit.addActionListener(e -> window_windowClosing(null));
        btnSend.addActionListener(e -> btnSend_actionPerformed(e));

        txtMessage.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent event) {
                if (event.getKeyChar() == '\n')
                    btnSend_actionPerformed(null);
            }
        });

        this.txtOutput.setBackground(new Color(220, 220, 220));
        this.txtOutput.setEditable(false);
        this.setSize(500, 400);
        this.setVisible(true);
        this.txtMessage.requestFocus();
    }

    // -----------------------------------------------------------------------
    // Demander le pseudo
    // -----------------------------------------------------------------------
    public void requestPseudo() {
        this.pseudo = JOptionPane.showInputDialog(
                this,
                "Entrez votre pseudo : ",
                this.title,
                JOptionPane.OK_OPTION);
        if (this.pseudo == null || this.pseudo.trim().isEmpty())
            System.exit(0);
    }

    // -----------------------------------------------------------------------
    // Connexion au serveur XML-RPC + subscribe
    // -----------------------------------------------------------------------
    public void connectToServer() {
        try {
            this.client = new XmlRpcClient("http://localhost:8080/RPC2");

            Vector<Object> params = new Vector<>();
            params.add(this.pseudo);
            Boolean ok = (Boolean) client.execute("chatroom.subscribe", params);

            if (!ok) {
                JOptionPane.showMessageDialog(this,
                        "Ce pseudo est déjà pris, veuillez en choisir un autre.",
                        "Pseudo indisponible",
                        JOptionPane.WARNING_MESSAGE);
                System.exit(0);
            }

            this.setTitle(this.title + " — " + this.pseudo);
            this.running = true;
            startPolling();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "Impossible de se connecter au serveur :\n" + e.getMessage(),
                    "Erreur de connexion",
                    JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    // -----------------------------------------------------------------------
    // Polling : interroger le serveur toutes les secondes
    // Remplace le callback displayMessage() de RMI
    // -----------------------------------------------------------------------
    private void startPolling() {
        Thread poller = new Thread(() -> {
            while (running) {
                try {
                    Vector<Object> params = new Vector<>();
                    params.add(pseudo);

                    @SuppressWarnings("unchecked")
                    Vector<String> messages = (Vector<String>) client.execute(
                            "chatroom.getMessages", params);

                    // On passe par l'interface ChatUser comme en RMI, mais localement
                    for (String msg : messages) {
                        displayMessage(msg);
                    }

                    Thread.sleep(1000);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    if (running) {
                        displayMessage("[Connexion perdue avec le serveur]");
                        running = false;
                    }
                }
            }
        });
        poller.setDaemon(true); // s'arrête avec l'application
        poller.start();
    }

    // -----------------------------------------------------------------------
    // Implémentation de ChatUser : appelée localement par le thread de polling
    // (remplace l'ancien callback réseau RMI)
    // -----------------------------------------------------------------------
    @Override
    public void displayMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            txtOutput.append(message + "\n");
            // Auto-scroll vers le bas
            txtOutput.setCaretPosition(txtOutput.getDocument().getLength());
        });
    }

    // -----------------------------------------------------------------------
    // Event handlers
    // -----------------------------------------------------------------------
    public void window_windowClosing(WindowEvent e) {
        running = false;
        try {
            if (this.client != null) {
                Vector<Object> params = new Vector<>();
                params.add(this.pseudo);
                client.execute("chatroom.unsubscribe", params);
            }
        } catch (Exception ex) {
            // Serveur peut-être déjà arrêté – on ignore
        }
        System.exit(0);
    }

    public void btnSend_actionPerformed(ActionEvent e) {
        String text = this.txtMessage.getText().trim();
        if (text.isEmpty()) return;
        try {
            Vector<Object> params = new Vector<>();
            params.add(this.pseudo);
            params.add(text);
            client.execute("chatroom.postMessage", params);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de l'envoi du message :\n" + ex.getMessage(),
                    "Erreur réseau",
                    JOptionPane.ERROR_MESSAGE);
        }
        this.txtMessage.setText("");
        this.txtMessage.requestFocus();
    }

    // -----------------------------------------------------------------------
    // Entry point
    // -----------------------------------------------------------------------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChatUserImpl());
    }
}