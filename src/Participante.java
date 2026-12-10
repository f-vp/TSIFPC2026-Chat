import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.logging.Logger;

public class Participante implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(Participante.class.getName());
    private final Socket socket;
    private final List<Participante> participantes;
    private final ExecutorService fofoqueiro;
    private ObjectOutputStream out;
    private String apelido;

    public Participante(Socket socket, List<Participante> participantes, ExecutorService fofoqueiro) {
        this.socket = socket;
        this.participantes = participantes;
        this.fofoqueiro = fofoqueiro;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

            Mensagem mensagem = (Mensagem) in.readObject();
            if (mensagem == null || mensagem.comando() != Comando.ENTRAR || mensagem.apelido() == null || mensagem.apelido().isBlank()) {
                LOGGER.severe("Comando de entrada invalido.");
                return;
            }

            apelido = mensagem.apelido();
            Future<?> ultimaTarefa;

            synchronized (participantes) {
                participantes.add(this);
                LOGGER.fine(apelido + " conectado. Participantes: " + participantes.size());
                ultimaTarefa = fofoqueiro.submit(new ServicoMensagem(participantes, mensagem));
            }

            while (true) {
                mensagem = (Mensagem) in.readObject();

                if (mensagem == null) {
                    LOGGER.severe("Mensagem invalida.");
                    break;
                }
                if (mensagem.comando() == Comando.SAIR) {
                    ultimaTarefa.get();
                    break;
                }
                if (mensagem.comando() == Comando.TEXTO) {
                    Mensagem texto = new Mensagem(Comando.TEXTO, apelido, mensagem.texto());
                    ultimaTarefa = fofoqueiro.submit(new ServicoMensagem(participantes, texto));
                }
            }
        } catch (EOFException e) {
            LOGGER.fine("Conexao encerrada: " + socket);
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            LOGGER.severe("Erro na comunicacao com " + socket + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | RejectedExecutionException e) {
            LOGGER.severe("Erro no fofoqueiro: " + e.getMessage());
        } finally {
            try {
                synchronized (participantes) {
                    if (participantes.remove(this)) {
                        LOGGER.fine(apelido + " desconectado. Participantes: " + participantes.size());
                        
                        fofoqueiro.execute(new ServicoMensagem(participantes, new Mensagem(Comando.SAIR, apelido, "")));
                    }
                }
            } catch (RejectedExecutionException e) {
                LOGGER.severe("Erro ao comunicar saida: " + e.getMessage());
            } finally {
                fechar();
            }
        }
    }

    public void enviar(Mensagem mensagem) throws IOException {
        out.reset();
        out.writeObject(mensagem);
        out.flush();
    }

    public void fechar() {
        try {
            socket.close();
        } catch (IOException e) {
            LOGGER.severe("Erro ao fechar socket: " + e.getMessage());
        }
    }
}
