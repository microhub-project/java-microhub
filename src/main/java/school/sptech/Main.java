package school.sptech;

import org.json.JSONObject;
import school.sptech.client.S3Provider;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        ConexaoBanco conexao = new ConexaoBanco();
        Configs configs = new Configs(conexao);
        AlertaBD alertaBD = new AlertaBD(conexao);
        Jira jira = new Jira();
        Alerta alerta = new Alerta(jira, alertaBD);
        Monitoramento monitoramento = new Monitoramento(configs, alerta);

        String nomeEmpresa = args.length > 0 ? args[0] : "Microhub";
        System.out.println("Iniciando monitoramento para a empresa: " + nomeEmpresa);

        List<Configs.InfoInstancia> instanciasDaEmpresa = configs.buscarInstanciasDaEmpresa(nomeEmpresa);

        if (instanciasDaEmpresa.isEmpty()) {
            System.out.println("Nenhuma instância encontrada no banco para a empresa: " + nomeEmpresa);
            return;
        }
        System.out.println("Total de instâncias encontradas: " + instanciasDaEmpresa.size());

        S3Provider s3Provider = new S3Provider();
        S3Client s3Client = s3Provider.getS3Client();
        String nomeBucket = Ambiente.obrigatoria("S3_BUCKET");

        String nomeFormatado = nomeEmpresa.toLowerCase().replace(" ", "_");
        String nomeArquivo = "03-client-gold/" + nomeFormatado + ".json";

        LeituraS3 leituraS3 = new LeituraS3(s3Client, nomeBucket);

        while (true) {
            try {
                System.out.println("\nIniciando ciclo de verificação...");

                // baixa o json inteiro uma única vez, para não fazer inumeras requisições ao bucket
                JSONObject jsonCompleto = leituraS3.baixarJsonDoS3(nomeArquivo);

                if (jsonCompleto != null) {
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
                } else {
                    System.out.println("Não foi possível ler o arquivo S3 neste ciclo. Tentando no próximo.");
                }

                Thread.sleep(30000);


            } catch (Exception e) {
                System.out.println("Erro no ciclo: " + e.getMessage());
                break;
            }
        }
    }
}
