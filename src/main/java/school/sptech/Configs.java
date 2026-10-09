package school.sptech;

import org.springframework.jdbc.core.JdbcTemplate;
import java.util.ArrayList;
import java.util.List;

public class Configs {
    private final JdbcTemplate jdbcTemplate;

    public Configs(ConexaoBanco conexao) {
        this.jdbcTemplate = conexao.getJdbcTemplate();
    }

    public static class ConfigInstancia {

        public List<Integer> idsComponente = new ArrayList<>();
        public List<Integer> componentes = new ArrayList<>(); // 1 = monitorado, 0 = não
        public List<String> nomesComp = new ArrayList<>();
        public List<String> unidades = new ArrayList<>();
        public List<Double> limitesMax = new ArrayList<>();
        public List<Double> limitesMin = new ArrayList<>();
    }

    public ConfigInstancia buscarConfiguracao(int idInstancia) {
        String sql = """
                select itc.componente_id, itc.monitorado, itc.limite_maximo, itc.limite_minimo,
                       c.nome, c.unidade_medida
                from instancia_tem_componente itc
                join componente c on c.id = itc.componente_id
                where itc.instancia_id = ?
                  and itc.deletado_em is null
                order by c.id
                """;

        ConfigInstancia config = new ConfigInstancia();

        jdbcTemplate.query(sql, rs -> {
            config.idsComponente.add(rs.getInt("componente_id"));
            config.componentes.add(rs.getBoolean("monitorado") ? 1 : 0);
            config.nomesComp.add(rs.getString("nome"));
            config.unidades.add(rs.getString("unidade_medida"));

            double limiteMax = rs.getDouble("limite_maximo");
            config.limitesMax.add(rs.wasNull() ? null : limiteMax);

            double limiteMin = rs.getDouble("limite_minimo");
            config.limitesMin.add(rs.wasNull() ? null : limiteMin);
        }, idInstancia);

        return config;
    }

    public Integer buscarIdInstanciaPorMac(String enderecoMac) {
        String sql = """
                select id from instancia where endereco_mac = ? and deletado_em is null
                """;
        List<Integer> resultado = jdbcTemplate.query(sql,
                (rs, rowNum) -> rs.getInt("id"), enderecoMac);
        return resultado.isEmpty() ? null : resultado.get(0);
    }
}
