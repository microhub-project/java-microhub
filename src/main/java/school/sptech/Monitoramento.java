package school.sptech;

import java.util.ArrayList;
import java.util.Map;

public class Monitoramento {

    private final Configs configs;
    private final Alerta alerta;

    public Monitoramento(Configs configs, Alerta alerta) {
        this.configs = configs;
        this.alerta = alerta;
    }

    public void executarCiclo(String idInstancia, Map<String, Double> leituraPorComponente) {
        Configs.ConfigInstancia config = configs.buscarConfiguracao(idInstancia);

        ArrayList<Double> leituras = new ArrayList<>();
        for (String nomeTecnico : config.nomesTecnicos) {
            leituras.add(leituraPorComponente.get(nomeTecnico));
        }

        alerta.validar(
                idInstancia,
                config.idsComponente,
                new ArrayList<>(config.componentes),
                new ArrayList<>(config.unidades),
                new ArrayList<>(config.limitesMax),
                new ArrayList<>(config.limitesMin),
                leituras,
                new ArrayList<>(config.nomesComp)
        );
    }
}
