package school.sptech;

public class Ambiente {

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
