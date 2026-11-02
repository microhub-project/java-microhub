package school.sptech;

import school.sptech.client.S3Provider;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        ConexaoBanco conexao = new ConexaoBanco();
        Configs configs = new Configs(conexao);
        AlertaBD alertaBD = new AlertaBD(conexao);
        Jira jira = new Jira();
        Alerta alerta = new Alerta(jira, alertaBD);
        Monitoramento monitoramento = new Monitoramento(configs, alerta);

        String enderecoMac = args.length > 0 ? args[0] : "00:1A:2B:3C:4D:5E";
        String idInstancia = configs.buscarIdInstanciaPorMac(enderecoMac);
        if (idInstancia == null) {
            System.out.println("Instância não encontrada para o MAC: " + enderecoMac);
            return;
        }

        S3Provider s3Provider = new S3Provider();
        S3Client s3Client = s3Provider.getS3Client();

        String nomeBucket = "microhub-project-bucket-teste";

        String nomeEmpresaBanco = configs.buscarNomeEmpresaPorMac(enderecoMac);
        if(nomeEmpresaBanco == null) {
            System.out.println("Empresa não encontrada no banco para o MAC: " + enderecoMac);
            return;
        }

        String nomeFormatado = nomeEmpresaBanco.toLowerCase().replace(" ", "_");
        String nomeArquivo = "03-client-gold/" + nomeFormatado + ".json";

        LeituraS3 leituraS3 = new LeituraS3(s3Client, nomeBucket);

        while (true) {
            try {
                System.out.println("\nIniciando ciclo de verificação...");

                Configs.ConfigInstancia configuracao = configs.buscarConfiguracao(idInstancia);
                Map<String, Double> leituras = leituraS3.buscarLeiturasDaInstancia(nomeArquivo, enderecoMac, configuracao);

                // Se conseguiu ler dados, manda para o monitoramento
                if (!leituras.isEmpty()) {
                    monitoramento.executarCiclo(idInstancia, leituras);
                }

                Thread.sleep(30000);

            } catch (Exception e) {
                System.out.println("Erro no ciclo: " + e.getMessage());
                break;
            }
        }
    }
}
