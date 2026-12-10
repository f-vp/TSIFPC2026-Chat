import java.io.Serializable;

public record Mensagem(Comando comando, String apelido, String texto) implements Serializable {
    private static final long serialVersionUID = 1L;
}
