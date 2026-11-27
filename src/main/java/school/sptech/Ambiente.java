package school.sptech;

public class Ambiente {

    // Lê uma variável de ambiente (vem do .env quando o container sobe).
    // Se ela não existir, para o programa com uma mensagem clara,
    // em vez de dar um erro estranho lá na frente.
    public static String obrigatoria(String nome) {
        String valor = System.getenv(nome);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(
                    "Variável de ambiente " + nome + " não foi definida. Confira o arquivo .env."
            );
        }
        return valor;
    }
}
