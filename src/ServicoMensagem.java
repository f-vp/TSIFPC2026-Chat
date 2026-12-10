import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

public class ServicoMensagem implements Runnable {
    private static final Logger LOGGER = Logger.getLogger(ServicoMensagem.class.getName());
    private final List<Participante> participantes;
    private final Mensagem mensagem;

    public ServicoMensagem(List<Participante> participantes, Mensagem mensagem) {
        this.participantes = participantes;
        this.mensagem = mensagem;
    }

    @Override
    public void run() {
        if (mensagem.comando() == Comando.TEXTO) {
            LOGGER.info("(" + mensagem.apelido() + ") - " + mensagem.texto());
        } else if (mensagem.comando() == Comando.ENTRAR) {
            LOGGER.fine(mensagem.apelido() + " entrou no chat.");
        } else if (mensagem.comando() == Comando.SAIR) {
            LOGGER.fine(mensagem.apelido() + " saiu do chat.");
        }

        synchronized (participantes) {
            for (Participante participante : participantes) {
                
                try {
                    participante.enviar(mensagem);
                } catch (IOException e) {
                    LOGGER.severe("Erro ao enviar mensagem: " + e.getMessage());
                    participante.fechar();
                }
            }
        }
    }
}
