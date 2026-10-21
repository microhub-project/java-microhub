package school.sptech;

import org.springframework.jdbc.core.JdbcTemplate;

public class AlertaBD {

    private final JdbcTemplate jdbcTemplate;

    public AlertaBD(ConexaoBanco conexaoBanco) {
        this.jdbcTemplate = conexaoBanco.getJdbcTemplate();
    }

    /**
     * prioridade TINYINT: 1 = baixa, 2 = média, 3 = alta.
     * status TINYINT — 0 = a resolver, 1 = resolvido.
     */
    public void salvarAlerta(String idInstancia, String idComponente, String descricao, int prioridade, double valorDetectado) {
        String sql = """
                insert into alerta (uuid,prioridade, descricao, valor_detectado, status,
                                     instancia_tem_componente_componente_uuid,
                                     instancia_tem_componente_instancia_uuid)
                values (UUID_TO_BIN(UUID()), ?, ?, ?, 0, UUID_TO_BIN(?), UUID_TO_BIN(?))
                """;
        jdbcTemplate.update(sql, prioridade, descricao, valorDetectado, idComponente, idInstancia);
    }
}
