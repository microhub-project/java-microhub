package school.sptech;

import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Alerta {

    private final Jira jira;
    private final AlertaBD alertaBD;

    public Alerta(Jira jira, AlertaBD alertaBD) {
        this.jira = jira;
        this.alertaBD = alertaBD;
    }

    public void alertar(String idInstancia, String idComponente, Double leitura, String nome, Double limite, String unidade) {
        LocalDateTime dataHora = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String dataFormatada = dataHora.format(formatter);
        Double porcentagem = ((leitura - limite) * 100.0) / limite;
        String indicador = "acima";
        if (porcentagem < 0) {
            indicador = "abaixo";
            porcentagem *= -1;
        }

        int prioridade;
        if (porcentagem >= 20) {
            prioridade = 3; // alta
        } else if (porcentagem >= 10) {
            prioridade = 2; // media
        } else {
            prioridade = 1; // baixa
        }

        String mensagem = """
                Seu %s está %.2f%% %s do limite de %.2f %s
                Leitura atual: %.2f %s
                Horário da Leitura: %s
                """.formatted(nome, porcentagem, indicador, limite, unidade, leitura, unidade, dataFormatada);

        System.out.println(mensagem);

        try (FileWriter escritor = new FileWriter("alertas.log", true)) {
            escritor.write(mensagem + "\n");
        } catch (IOException e) {
            System.out.println("Erro ao registrar: " + e.getMessage());
        }

        try {
            alertaBD.salvarAlerta(idInstancia, idComponente, mensagem, prioridade, leitura);
        } catch (Exception e) {
            System.out.println("Erro ao salvar alerta no banco: " + e.getMessage());
        }

        try {
            jira.gerarChamado(
                    "Alerta: " + nome + " fora do limite"
            );
        } catch (Exception e) {
            System.out.println(
                    "Erro ao enviar alerta ao Jira: " + e.getMessage()
            );
        }
    }

    public void validar(String idInstancia, List<String> idsComponente, ArrayList<Integer> componentes,
                        ArrayList<String> unidades, ArrayList<Double> limitesMax, ArrayList<Double> limitesMin,
                        ArrayList<Double> leituras, ArrayList<String> nomesComp) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < componentes.size(); i++) {
            if (componentes.get(i).equals(1)) {
                indices.add(i);
            }
        }
        for (int i = 0; i < indices.size(); i++) {
            Double limiteMin = limitesMin.get(indices.get(i));
            Double limiteMax = limitesMax.get(indices.get(i));
            Double leitura = leituras.get(indices.get(i));
            if (leitura == null) continue;
            String nomeComp = nomesComp.get(indices.get(i));
            String unidade = unidades.get(indices.get(i));
            String idComponente = idsComponente.get(indices.get(i));

            if (limiteMin == null) {
                if (limiteMax != null && leitura > limiteMax) {
                    alertar(idInstancia, idComponente, leitura, nomeComp, limiteMax, unidade);
                }
            } else if (limiteMax == null) {
                if (leitura < limiteMin) {
                    alertar(idInstancia, idComponente, leitura, nomeComp, limiteMin, unidade);
                }
            } else {
                if (leitura < limiteMin) {
                    alertar(idInstancia, idComponente, leitura, nomeComp, limiteMin, unidade);
                } else if (leitura > limiteMax) {
                    alertar(idInstancia, idComponente, leitura, nomeComp, limiteMax, unidade);
                }
            }
        }
    }
}
