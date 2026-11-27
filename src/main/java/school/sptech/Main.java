package school.sptech;

import school.sptech.client.S3Provider;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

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

        CicloMonitoramento ciclo = new CicloMonitoramento(configs, monitoramento, leituraS3, instanciasDaEmpresa, nomeArquivo);

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleWithFixedDelay(ciclo, 0, 30, TimeUnit.SECONDS);
    }
}
