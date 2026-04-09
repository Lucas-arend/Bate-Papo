package Pack;

import java.io.*;
import java.net.*;
import java.util.*;

public class Servidor {
    private static final int PORTA = 8084;
    private static final int MAX_CLIENTES = 10;
    private static final int MAX_MSG_LEN = 200;

    private static final Map<String, String> USUARIOS = Collections.synchronizedMap(new HashMap<>());
    static {
        USUARIOS.put("alice", "1234");
        USUARIOS.put("bob", "abcd");
    }

    private static Set<PrintWriter> clientes = Collections.synchronizedSet(new HashSet<>());

    public static void main(String[] args) {
        System.out.println("Servidor de chat iniciado na porta " + PORTA);

        try (ServerSocket servidor = new ServerSocket(PORTA)) {
            while (true) {
                Socket socket = servidor.accept();

                synchronized (clientes) {
                    if (clientes.size() >= MAX_CLIENTES) {
                        PrintWriter tempOut = new PrintWriter(socket.getOutputStream(), true);
                        tempOut.println("Servidor cheio. Máximo de " + MAX_CLIENTES + " clientes atingido.");
                        socket.close();
                        continue;
                    }
                }

                System.out.println("Novo cliente conectado: " + socket.getInetAddress());
                new Thread(new ClienteHandler(socket)).start();
            }
        } catch (IOException e) {
            System.out.println("Erro no servidor: " + e.getMessage());
        }
    }

    private static class ClienteHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;

        public ClienteHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Perguntar credenciais
                out.println("Digite: USERNAME ou REGISTER");
                out.println("Depois: PASSWORD");

                String first = in.readLine();
                String passLine = in.readLine();

                if (first == null || passLine == null || !passLine.startsWith("PASSWORD:")) {
                    out.println("Formato inválido");
                    socket.close();
                    return;
                }

                String senha = passLine.substring(9).trim();

                if (first.startsWith("REGISTER:")) {
                    username = first.substring(9).trim();
                    if (USUARIOS.containsKey(username)) {
                        out.println("Usuário já existe");
                        socket.close();
                        return;
                    }
                    USUARIOS.put(username, senha);
                    out.println("Conta criada e autenticado como " + username);

                } else if (first.startsWith("USERNAME:")) {
                    username = first.substring(9).trim();
                    if (!USUARIOS.containsKey(username) || !USUARIOS.get(username).equals(senha)) {
                        out.println("Autenticação falhou");
                        socket.close();
                        return;
                    }
                    out.println("Autenticado como " + username);
                } else {
                    out.println("Comando inválido");
                    socket.close();
                    return;
                }

                clientes.add(out);

                String mensagem;
                while ((mensagem = in.readLine()) != null) {
                    if (mensagem.length() > MAX_MSG_LEN) {
                        out.println("Erro: mensagem muito longa");
                        continue;
                    }

                    System.out.println("[" + username + "] " + mensagem);
                    broadcast(username + ": " + mensagem);
                }
            } catch (IOException e) {
                System.out.println("Cliente desconectado: " + socket.getInetAddress());
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
                clientes.remove(out);
            }
        }

        private void broadcast(String mensagem) {
            synchronized (clientes) {
                for (PrintWriter pw : clientes) {
                    pw.println(mensagem);
                }
            }
        }
    }
}
