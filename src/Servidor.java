import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

public class Servidor {
    private static final Logger LOGGER = Logger.getLogger(Servidor.class.getName());

    public static void main(String[] args) {
        List<Participante> participantes = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(5);
        ExecutorService fofoqueiro = Executors.newSingleThreadExecutor();

        try (ServerSocket listener = new ServerSocket(50123)) {
            LOGGER.info("Servidor aguardando conexoes na porta 50123.");

            while (true) {
                pool.execute(new Participante(listener.accept(), participantes, fofoqueiro));
            }
        } catch (IOException e) {
            LOGGER.severe("Erro no servidor: " + e.getMessage());
        } finally {
            pool.shutdown();
            fofoqueiro.shutdown();
        }
    }
}
