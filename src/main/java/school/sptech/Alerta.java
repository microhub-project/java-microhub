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

    public static final int PRIORIDADE_NORMAL = 0;
    public static final int PRIORIDADE_ATENCAO = 1;
    public static final int PRIORIDADE_CRITICO = 2;
    public static final double MARGEM_ATENCAO = 0.10;

    public void alertar(String idInstancia, String idComponente, Double leitura, String nome, Double limite, String unidade, int prioridade) {
        LocalDateTime dataHora = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        String dataFormatada = dataHora.format(formatter);
        Double porcentagem = ((leitura - limite) * 100.0) / limite;
        String indicador = "acima";
        if (porcentagem < 0) {
            indicador = "abaixo";
            porcentagem *= -1;
        }

        String nivel = prioridade == PRIORIDADE_CRITICO ? "CRÍTICO" : "ATENÇÃO";

        try {
            if (alertaBD.existeAlertaAberto(idInstancia, idComponente, prioridade)) {
                System.out.println("Já existe alerta aberto de " + nome + " com prioridade " + prioridade + ". Nenhum alerta novo foi gerado.");
                return;
            }
        } catch (Exception e) {
            System.out.println("Erro ao verificar alertas abertos no banco: " + e.getMessage());
            return;
        }

        String mensagem = """
                [%s] Seu %s está %.2f%% %s do limite de %.2f %s
                Leitura atual: %.2f %s
                Horário da Leitura: %s
                """.formatted(nivel, nome, porcentagem, indicador, limite, unidade, leitura, unidade, dataFormatada);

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
                    "Alerta " + nivel + ": " + nome + (prioridade == PRIORIDADE_CRITICO ? " no limite ou além" : " perto do limite")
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

            int prioridade = PRIORIDADE_NORMAL;
            Double limiteReferencia = null;

            if (limiteMin != null && leitura <= limiteMin) {
                prioridade = PRIORIDADE_CRITICO;
                limiteReferencia = limiteMin;
            } else if (limiteMax != null && leitura >= limiteMax) {
                prioridade = PRIORIDADE_CRITICO;
                limiteReferencia = limiteMax;
            } else if (limiteMin != null && leitura <= limiteMin * (1 + MARGEM_ATENCAO)) {
                prioridade = PRIORIDADE_ATENCAO;
                limiteReferencia = limiteMin;
            } else if (limiteMax != null && leitura >= limiteMax * (1 - MARGEM_ATENCAO)) {
                prioridade = PRIORIDADE_ATENCAO;
                limiteReferencia = limiteMax;
            }

            if (prioridade == PRIORIDADE_CRITICO) {
                alertar(idInstancia, idComponente, leitura, nomeComp, limiteReferencia, unidade, PRIORIDADE_CRITICO);
            } else if (prioridade == PRIORIDADE_ATENCAO) {
                resolverPendentes(idInstancia, idComponente, nomeComp, PRIORIDADE_CRITICO, "saiu do nível crítico");
                alertar(idInstancia, idComponente, leitura, nomeComp, limiteReferencia, unidade, PRIORIDADE_ATENCAO);
            } else {
                resolverPendentes(idInstancia, idComponente, nomeComp, PRIORIDADE_ATENCAO, "voltou ao normal");
            }
        }
    }

    private void resolverPendentes(String idInstancia, String idComponente, String nomeComp, int prioridadeMinima, String motivo) {
        try {
            int resolvidos = alertaBD.resolverAlertasPendentes(idInstancia, idComponente, prioridadeMinima);
            if (resolvidos > 0) {
                System.out.println(nomeComp + " " + motivo + ". " + resolvidos + " alerta(s) pendente(s) resolvido(s) automaticamente.");
            }
        } catch (Exception e) {
            System.out.println("Erro ao resolver alertas no banco: " + e.getMessage());
        }
    }
}
