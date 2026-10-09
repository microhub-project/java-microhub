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
    public void salvarAlerta(int idInstancia, int idComponente, String descricao, int prioridade, double valorDetectado) {
        String sql = """
                insert into alerta (prioridade, descricao, valor_detectado, status,
                                     instancia_tem_componente_componente_id,
                                     instancia_tem_componente_instancia_id)
                values (?, ?, ?, 0, ?, ?)
                """;
        jdbcTemplate.update(sql, prioridade, descricao, valorDetectado, idComponente, idInstancia);
    }
}
