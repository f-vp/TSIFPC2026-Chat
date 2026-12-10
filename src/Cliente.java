import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;
import java.util.logging.Logger;

public class Cliente implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Cliente.class.getName());
    private final Socket socket;
    private final ObjectInputStream in;
    private final ObjectOutputStream out;
    private final String apelido;


    public Cliente(Socket socket, String apelido) throws IOException {
        this.socket = socket;
        this.apelido = apelido;

        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();

        in = new ObjectInputStream(socket.getInputStream());
    }

    private void enviar(Comando comando, String texto) throws IOException {
        Mensagem mensagem = new Mensagem(comando, apelido, texto);

        out.reset();
        out.writeObject(mensagem);
        out.flush();
    }

    private void lerTeclado() {
        Scanner scanner = new Scanner(System.in);

        try {
            while (scanner.hasNextLine()) {
                String texto = scanner.nextLine();

                if (texto.equals("##sair##")) {
                    break;
                }

                enviar(Comando.TEXTO, texto);
            }

            enviar(Comando.SAIR, "");

        } catch (IOException e) {
            LOGGER.severe("Erro ao enviar mensagem: " + e.getMessage());

            try {
                socket.close();
            } catch (IOException ex) {
                LOGGER.severe("Erro ao fechar socket: " + ex.getMessage());
            }
        }
    }

    @Override
    public void run() {
        try {
            while (true) {
                Mensagem mensagem = (Mensagem) in.readObject();

                if (mensagem.comando() == Comando.TEXTO) {
                    LOGGER.info("(" + mensagem.apelido() + ") - " + mensagem.texto());
                } else if (mensagem.comando() == Comando.ENTRAR) {
                    LOGGER.info(mensagem.apelido() + " entrou no chat.");
                } else if (mensagem.comando() == Comando.SAIR) {
                    LOGGER.info(mensagem.apelido() + " saiu do chat.");
                }
            }
        } catch (EOFException e) {
            LOGGER.fine("Conexao encerrada pelo servidor.");
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            LOGGER.severe("Erro ao receber mensagem: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        if (args.length != 2) {
            LOGGER.severe("Uso: java -jar Cliente.jar <IP> <apelido>");
            return;
        }

        try (Socket socket = new Socket(args[0], 50123)) {
            Cliente cliente = new Cliente(socket, args[1]);

            cliente.enviar(Comando.ENTRAR, "");

            LOGGER.info("Conectado ao servidor. Digite ##sair## para sair.");

            Thread receptor = new Thread(cliente, "Receptor");
            receptor.start();

            Thread teclado = new Thread(new Runnable() {

                @Override
                public void run() {
                    cliente.lerTeclado();
                }
            }, "Teclado");
            
            teclado.setDaemon(true);
            teclado.start();

            receptor.join();
        } catch (IOException e) {
            LOGGER.severe("Erro na conexao: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
