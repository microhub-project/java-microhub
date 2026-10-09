package school.sptech;

public class Main {
    public static void main(String[] args) throws Exception {
        ConexaoBanco conexao = new ConexaoBanco();
        Configs configs = new Configs(conexao);
        AlertaBD alertaBD = new AlertaBD(conexao);
        Jira jira = new Jira();
        Alerta alerta = new Alerta(jira, alertaBD);
        Monitoramento monitoramento = new Monitoramento(configs, alerta);

        String enderecoMac = args.length > 0 ? args[0] : "aa:bb:cc:dd:ee:01";
        Integer idInstancia = configs.buscarIdInstanciaPorMac(enderecoMac);
        if (idInstancia == null) {
            System.out.println("Instância não encontrada para o MAC: " + enderecoMac);
            return;
        }

        //
        // while (true) {
        //     try {
        //         Map<String, Double> leituras = ...;
        //         monitoramento.executarCiclo(idInstancia, leituras);
        //     } catch (Exception e) {
        //         System.out.println("Erro no ciclo: " + e.getMessage());
        //     }
        // }
    }
}
