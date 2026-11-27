package school.sptech;

import org.springframework.jdbc.core.JdbcTemplate;

public class AlertaBD {

    public static final int STATUS_PENDENTE = 1;
    public static final int STATUS_EM_TRABALHO = 2;
    public static final int STATUS_RESOLVIDO = 3;

    private final JdbcTemplate jdbcTemplate;

    public AlertaBD(ConexaoBanco conexaoBanco) {
        this.jdbcTemplate = conexaoBanco.getJdbcTemplate();
    }

    public boolean existeAlertaAberto(String idInstancia, String idComponente, int prioridade) {
        String sql = """
                select count(*) from alerta
                where instancia_tem_componente_instancia_uuid = UUID_TO_BIN(?)
                  and instancia_tem_componente_componente_uuid = UUID_TO_BIN(?)
                  and prioridade = ?
                  and data_hora_resolvido is null
                """;
        Integer total = jdbcTemplate.queryForObject(sql, Integer.class, idInstancia, idComponente, prioridade);
        return total != null && total > 0;
    }

    public void salvarAlerta(String idInstancia, String idComponente, String descricao, int prioridade, double valorDetectado) {
        String sql = """
                insert into alerta (uuid, prioridade, descricao, valor_detectado, status,
                                    instancia_tem_componente_componente_uuid,
                                    instancia_tem_componente_instancia_uuid)
                values (UUID_TO_BIN(UUID()), ?, ?, ?, ?, UUID_TO_BIN(?), UUID_TO_BIN(?))
                """;
        jdbcTemplate.update(sql, prioridade, descricao, valorDetectado, STATUS_PENDENTE, idComponente, idInstancia);
    }

    public int resolverAlertasPendentes(String idInstancia, String idComponente, int prioridadeMinima) {
        String sql = """
                update alerta
                set status = ?, data_hora_resolvido = now(), responsavel = null
                where instancia_tem_componente_instancia_uuid = UUID_TO_BIN(?)
                  and instancia_tem_componente_componente_uuid = UUID_TO_BIN(?)
                  and status = ?
                  and prioridade >= ?
                  and data_hora_resolvido is null
                """;
        return jdbcTemplate.update(sql, STATUS_RESOLVIDO, idInstancia, idComponente, STATUS_PENDENTE, prioridadeMinima);
    }
}
