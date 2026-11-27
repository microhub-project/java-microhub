package school.sptech;

import org.json.JSONObject;

import java.util.List;
import java.util.Map;

public class CicloMonitoramento implements Runnable {

    private final Configs configs;
    private final Monitoramento monitoramento;
    private final LeituraS3 leituraS3;
    private final List<Configs.InfoInstancia> instanciasDaEmpresa;
    private final String nomeArquivo;

    public CicloMonitoramento(Configs configs, Monitoramento monitoramento, LeituraS3 leituraS3,
                              List<Configs.InfoInstancia> instanciasDaEmpresa, String nomeArquivo) {
        this.configs = configs;
        this.monitoramento = monitoramento;
        this.leituraS3 = leituraS3;
        this.instanciasDaEmpresa = instanciasDaEmpresa;
        this.nomeArquivo = nomeArquivo;
    }

    @Override
    public void run() {
        try {
            System.out.println("\nIniciando ciclo de verificação...");

            // baixa o json inteiro uma única vez, para não fazer inumeras requisições ao bucket
            JSONObject jsonCompleto = leituraS3.baixarJsonDoS3(nomeArquivo);

            if (jsonCompleto == null) {
                System.out.println("Não foi possível ler o arquivo S3 neste ciclo. Tentando no próximo.");
                return;
            }

            for (Configs.InfoInstancia instancia : instanciasDaEmpresa) {
                System.out.println("\nAnalisando MAC: " + instancia.enderecoMac);

                //Verifica quais componentes esta instancia quer monitorar
                Configs.ConfigInstancia configuracao = configs.buscarConfiguracao(instancia.idInstancia);

                // extrai do JSON apenas os dados desta máquina
                Map<String, Double> leituras = leituraS3.extrairLeiturasDaInstancia(jsonCompleto, instancia.enderecoMac, configuracao);

                if (!leituras.isEmpty()) {
                    monitoramento.executarCiclo(instancia.idInstancia, leituras);
                }
            }
        } catch (RuntimeException e) {
            System.out.println("Erro no ciclo: " + e.getMessage() + ". Tentando de novo no próximo ciclo.");
        }
    }
}
