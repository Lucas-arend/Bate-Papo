package Pack;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;

public class ClienteChatGUI {

    private JFrame frame;
    private JTextArea areaMensagens;
    private JTextField campoMensagem;
    private JButton botaoEnviar;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;

    public ClienteChatGUI(String host, int port) {
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            // Escolher login ou criação
            String[] opcoes = {"Login", "Criar conta"};
            int escolha = JOptionPane.showOptionDialog(null,
                    "Escolha uma opção:",
                    "Chat - Acesso",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null, opcoes, opcoes[0]);

            if (escolha == JOptionPane.CLOSED_OPTION) {
                socket.close();
                return;
            }

            String usuario = JOptionPane.showInputDialog(null, "Usuário:");
            String senha = JOptionPane.showInputDialog(null, "Senha:");
            if (usuario == null || senha == null) {
                socket.close();
                return;
            }

            in.readLine(); // "Digite: USERNAME ou REGISTER"
            in.readLine(); // "Depois: PASSWORD"

            if (escolha == 1) {
                out.println("REGISTER:" + usuario);
            } else {
                out.println("USERNAME:" + usuario);
            }
            out.println("PASSWORD:" + senha);

            String resposta = in.readLine();
            if (resposta == null || (!resposta.startsWith("Autenticado") && !resposta.startsWith("Conta criada"))) {
                JOptionPane.showMessageDialog(null, "Erro: " + resposta);
                socket.close();
                return;
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Erro ao conectar no servidor: " + e.getMessage());
            return;
        }

        frame = new JFrame("Chat - Cliente");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(400, 300);
        frame.setLayout(new BorderLayout());

        areaMensagens = new JTextArea();
        areaMensagens.setEditable(false);
        JScrollPane scroll = new JScrollPane(areaMensagens);
        frame.add(scroll, BorderLayout.CENTER);

        JPanel painelInferior = new JPanel(new BorderLayout());
        campoMensagem = new JTextField();
        botaoEnviar = new JButton("Enviar");

        painelInferior.add(campoMensagem, BorderLayout.CENTER);
        painelInferior.add(botaoEnviar, BorderLayout.EAST);

        frame.add(painelInferior, BorderLayout.SOUTH);

        botaoEnviar.addActionListener(e -> enviarMensagem());
        campoMensagem.addActionListener(e -> enviarMensagem());

        frame.setVisible(true);

        new Thread(this::ouvirServidor).start();
    }

    private void enviarMensagem() {
        String mensagem = campoMensagem.getText().trim();
        if (!mensagem.isEmpty()) {
            out.println(mensagem);
            campoMensagem.setText("");
        }
    }

    private void ouvirServidor() {
        try {
            String linha;
            while ((linha = in.readLine()) != null) {
                areaMensagens.append(linha + "\n");
            }
        } catch (IOException e) {
            areaMensagens.append("Conexão encerrada.\n");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClienteChatGUI("localhost", 8084));
    }
}
