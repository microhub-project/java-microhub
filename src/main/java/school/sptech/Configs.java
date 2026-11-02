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

        public List<String> idsComponente = new ArrayList<>();
        public List<Integer> componentes = new ArrayList<>(); // 1 = monitorado, 0 = não
        public List<String> nomesComp = new ArrayList<>();
        public List<String> nomesTecnicos = new ArrayList<>();
        public List<String> unidades = new ArrayList<>();
        public List<Double> limitesMax = new ArrayList<>();
        public List<Double> limitesMin = new ArrayList<>();
    }

    public static class InfoInstancia {
        public String idInstancia;
        public String enderecoMac;

        public InfoInstancia(String idInstancia, String enderecoMac) {
            this.idInstancia = idInstancia;
            this.enderecoMac = enderecoMac;
        }
    }

    public ConfigInstancia buscarConfiguracao(String idInstancia) {
        String sql = """
                select BIN_TO_UUID(itc.componente_uuid) as componente_id, itc.monitorado, itc.limite_maximo, itc.limite_minimo,
                       c.nome, c.nome_tecnico, c.unidade_medida
                from instancia_tem_componente itc
                join componente c on c.uuid = itc.componente_uuid
                where itc.instancia_uuid = UUID_TO_BIN(?)
                  and itc.deletado_em is null
                order by c.nome
                """; // uuid é aleatório, order by c.id não funciona

        ConfigInstancia config = new ConfigInstancia();

        jdbcTemplate.query(sql, rs -> {
            config.idsComponente.add(rs.getString("componente_id"));
            config.componentes.add(rs.getBoolean("monitorado") ? 1 : 0);
            config.nomesComp.add(rs.getString("nome"));
            config.nomesTecnicos.add(rs.getString("nome_tecnico"));
            config.unidades.add(rs.getString("unidade_medida"));

            double limiteMax = rs.getDouble("limite_maximo");
            config.limitesMax.add(rs.wasNull() ? null : limiteMax);

            double limiteMin = rs.getDouble("limite_minimo");
            config.limitesMin.add(rs.wasNull() ? null : limiteMin);
        }, idInstancia);

        return config;
    }

    public List<InfoInstancia> buscarInstanciasDaEmpresa(String nomeEmpresa) {
        String sql = """
                select BIN_TO_UUID(i.uuid) as uuid_instancia, i.endereco_mac
                from instancia i
                join microsservico mc on i.microsservico_uuid = mc.uuid
                join empresa e on mc.empresa_uuid = e.uuid
                where e.nome_fantasia = ?
                  and i.deletado_em is null
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new InfoInstancia(
                rs.getString("uuid_instancia"),
                rs.getString("endereco_mac")
        ), nomeEmpresa);
    }

    public String buscarIdInstanciaPorMac(String enderecoMac) {
        String sql = """
                select BIN_TO_UUID(uuid) as uuid
                from instancia where endereco_mac = ? and deletado_em is null
                """;
        List<String> resultado = jdbcTemplate.query(sql,
                (rs, rowNum) -> rs.getString("uuid"), enderecoMac);
        return resultado.isEmpty() ? null : resultado.get(0);
    }

    public String buscarNomeEmpresaPorMac(String enderecoMac) {

        String sql = """
                select e.nome_fantasia
                from empresa e
                join microsservico mc on e.uuid = mc.empresa_uuid
                join instancia i on i.microsservico_uuid = mc.uuid
                where i.endereco_mac = ?
                  and i.deletado_em is null
                """;
        List<String> resultado = jdbcTemplate.query(sql,
                (rs, rowNum) -> rs.getString("nome_fantasia"), enderecoMac);
        return resultado.isEmpty() ? null : resultado.get(0);
    }
}
