package school.sptech;

import org.json.JSONObject;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class LeituraS3 {

    private final S3Client s3Client;
    private final String nomeBucket;

    public LeituraS3(S3Client s3Client, String nomeBucket) {
        this.s3Client = s3Client;
        this.nomeBucket = nomeBucket;
    }

    public Map<String, Double> buscarLeiturasDaInstancia(String nomeArquivo, String enderecoMac, Configs.ConfigInstancia configInstancia) {
        Map<String, Double> leituras = new HashMap<>();

        try {
            // Busca o arquivo no S3
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(nomeBucket)
                    .key(nomeArquivo)
                    .build();

            InputStream objectContent = s3Client.getObject(getObjectRequest, ResponseTransformer.toInputStream());
            String conteudoJson = new BufferedReader(new InputStreamReader(objectContent))
                    .lines().collect(Collectors.joining("\n"));

            // Converte o texto para JSON
            JSONObject jsonCompleto = new JSONObject(conteudoJson);

            // Entra na chave "instancias" e depois busca pelo MAC específico
            JSONObject instancias = jsonCompleto.getJSONObject("instancias");

            if (instancias.has(enderecoMac)) {
                JSONObject dadosDaInstancia = instancias.getJSONObject(enderecoMac);

                for (int i = 0; i < configInstancia.componentes.size(); i++) {

                    if(configInstancia.componentes.get(i).equals(1)) {
                        String nomeTecnico = configInstancia.nomesTecnicos.get(i);

                        if(dadosDaInstancia.has(nomeTecnico)) {
                            leituras.put(nomeTecnico, dadosDaInstancia.getDouble(nomeTecnico));
                        }
                    }
                }

                System.out.println("Leituras capturadas para o MAC " + enderecoMac + ": " + leituras);
            } else {
                System.out.println("Nenhuma leitura encontrada no JSON para o MAC: " + enderecoMac);
            }

        } catch (Exception e) {
            System.err.println("Erro ao ler ou processar o JSON do S3: " + e.getMessage());
        }

        return leituras;
    }
}
