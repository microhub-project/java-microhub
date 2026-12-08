# MicroHub Java

<img src="https://drive.google.com/thumbnail?id=1F9ZayTh5WS-dyqXuZ1eFlD7_pl5naQwv&sz=w1000" alt="Logo MicroHub" width="500">

## Sobre o projeto

O Java MicroHub faz parte do projeto [MicroHub](https://github.com/microhub-project), uma plataforma de monitoramento de infraestrutura voltada para aplicações de e-commerce baseadas em microsserviços, que enfrentam períodos de alta demanda, como a Black Friday.

O Java MicroHub é responsável pelo **monitoramento das instâncias, identificação de situações que ultrapassam os limites estabelecidos e gerenciamento de alertas**, integrando o banco de dados MySQL, o Amazon S3 e o Jira.

Seus três principais componentes são:

- Leitura dos dados de monitoramento no AWS S3;
- Verificação das métricas e identificação de anomalias;
- Registro e gerenciamento de alertas, com integração ao Jira.

### Funcionamento do monitoramento

O microsserviço trabalha em conjunto com o [Python MicroHub](https://github.com/microhub-project/python-microhub), responsável pela coleta e pelo processamento das métricas das instâncias.

O fluxo de funcionamento é:

```text
Python MicroHub
      │
      ▼
AWS S3 (camada Gold)
      │
      ▼
Java MicroHub
      │
      ├──► MySQL (configurações e componentes monitorados)
      │
      ├──► Análise das métricas
      │
      ├──► MySQL (registro e atualização de alertas)
      │
      └──► Jira (abertura de chamados)
```

Ao iniciar, a aplicação recebe o nome da empresa que será monitorada e consulta o banco de dados MySQL para identificar suas instâncias cadastradas.

Em seguida, inicia um ciclo de monitoramento que se repete a cada **30 segundos**, realizando as seguintes operações:

1. Consulta as instâncias pertencentes à empresa informada;
2. Obtém as configurações dos componentes monitorados de cada instância, incluindo seus limites mínimos e máximos;
3. Realiza o download do arquivo JSON correspondente à empresa na camada Gold do AWS S3;
4. Extrai as métricas de cada instância utilizando seu endereço MAC como identificador;
5. Compara os valores coletados com os limites estabelecidos no banco de dados;
6. Identifica possíveis situações de atenção ou criticidade;
7. Registra os alertas no banco de dados e encaminha chamados ao Jira quando necessário.

O arquivo JSON é baixado apenas uma vez por ciclo, sendo reutilizado na análise de todas as instâncias da empresa.

### Identificação de alertas

A aplicação trabalha com três níveis de prioridade:

| Prioridade | Valor | Descrição |
|---|---|---|
| Normal | `0` | Métrica dentro dos limites estabelecidos |
| Atenção | `1` | Métrica próxima de ultrapassar um dos limites |
| Crítico | `2` | Métrica atingiu ou ultrapassou um dos limites |

A identificação dos níveis considera uma margem de atenção de **10% em relação aos limites configurados**.

- **Crítico:** ocorre quando a leitura atinge ou ultrapassa o limite mínimo ou máximo;
- **Atenção:** ocorre quando a leitura se aproxima de um dos limites, dentro da margem de 10%;
- **Normal:** ocorre quando a leitura retorna a uma condição fora das faixas de atenção e criticidade.

Quando uma métrica entra em uma condição de atenção, eventuais alertas críticos pendentes do mesmo componente são resolvidos automaticamente. Quando retorna à normalidade, os alertas pendentes de atenção também são resolvidos.

Além disso, a aplicação verifica se já existe um alerta aberto para a mesma instância, componente e prioridade, evitando a criação de alertas duplicados.

Os alertas identificados são:

- Exibidos no console da aplicação;
- Registrados localmente no arquivo `alertas.log`;
- Armazenados na tabela `alerta` do MySQL;
- Encaminhados ao Jira para abertura de chamados.

O registro no banco de dados permite que o sistema web do MicroHub consulte e apresente os alertas aos usuários responsáveis pelo gerenciamento da infraestrutura.

## Tecnologias

- Java `21`
- Maven
- Spring JDBC
- Apache Commons DBCP2
- MySQL Connector/J
- AWS SDK for Java v2 (S3)
- Jackson Databind
- JSON-java
- Jira

## Como utilizar

Após clonar o repositório, siga os passos abaixo para executar o microsserviço.

**Pré-requisitos:**

- [JDK 21](https://adoptium.net/) ou superior;
- [Maven](https://maven.apache.org/install.html);
- Banco de dados `MySQL` do MicroHub em execução;
- Um bucket AWS S3 contendo os arquivos JSON da camada Gold;
- Credenciais AWS com permissão de leitura (`s3:GetObject`) no bucket;
- Credenciais e acesso ao Jira utilizado pelo projeto.

### 1. Banco de dados

Caso ainda não possua o banco de dados do MicroHub configurado, acesse o diretório `src/database` do [Web Application](https://github.com/microhub-project/web-application/tree/main/src/database) e execute os arquivos:

- `db.sql`: criação das tabelas do banco de dados;
- `data.sql`: inserção de dados de exemplo.

O Java MicroHub utiliza principalmente as tabelas `empresa`, `microsservico`, `instancia`, `componente`, `instancia_tem_componente` e `alerta`.

As configurações dos componentes monitorados, incluindo seus limites mínimos e máximos, são obtidas diretamente do banco de dados.

### 2. Configuração das variáveis de ambiente

Na raiz do projeto, utilize o arquivo `.env.example` como referência para configurar as variáveis de ambiente necessárias.

```env
# Banco de dados
DB_URL=jdbc:mysql://localhost:3306/microhub
DB_USER=seu_usuario
DB_PASSWORD=sua_senha

# Jira
JIRA_URL=
JIRA_EMAIL=
JIRA_TOKEN=

# Bucket S3
S3_BUCKET=nome_do_bucket

# AWS
AWS_ACCESS_KEY_ID=
AWS_SECRET_ACCESS_KEY=
AWS_SESSION_TOKEN=
```

| Variável | Descrição |
|---|---|
| `DB_URL` | URL de conexão com o banco de dados MySQL |
| `DB_USER` | Usuário de acesso ao banco de dados |
| `DB_PASSWORD` | Senha de acesso ao banco de dados |
| `JIRA_URL` | Endereço da instância Jira |
| `JIRA_EMAIL` | E-mail utilizado na autenticação do Jira |
| `JIRA_TOKEN` | Token de autenticação do Jira |
| `S3_BUCKET` | Nome do bucket que armazena os arquivos JSON |
| `AWS_ACCESS_KEY_ID` | Chave de acesso da AWS |
| `AWS_SECRET_ACCESS_KEY` | Chave secreta da AWS |
| `AWS_SESSION_TOKEN` | Token de sessão, utilizado com credenciais temporárias |

> **Importante:** as variáveis precisam estar disponíveis no ambiente de execução da aplicação. A classe `Ambiente` utiliza `System.getenv()` para recuperá-las, portanto, a criação do arquivo `.env` não garante seu carregamento automático. Configure-as no sistema operacional ou na IDE.

> O arquivo `.env` já está no `.gitignore`. Nunca envie suas credenciais para o repositório.

### 3. Instalação e compilação

Na raiz do projeto, execute:

```bash
mvn clean install
```

O Maven instalará as dependências necessárias e realizará a compilação do projeto.

### 4. Execução

Para iniciar o monitoramento, execute a classe `Main`, localizada em:

```text
src/main/java/school/sptech/Main.java
```

Também é possível iniciar pelo Maven:

```bash
mvn exec:java -Dexec.mainClass="school.sptech.Main"
```

Por padrão, a aplicação utiliza o nome `Microhub` para identificar a empresa que será monitorada.

Para informar outra empresa, utilize um argumento:

```bash
mvn exec:java -Dexec.mainClass="school.sptech.Main" -Dexec.args="Nome da Empresa"
```

> O nome informado deve corresponder ao campo `nome_fantasia` cadastrado na tabela `empresa` do banco de dados.

### 5. Arquivo no AWS S3

A aplicação busca o arquivo JSON da empresa na camada Gold do data lake, seguindo o padrão:

```text
03-client-gold/{nome_da_empresa}.json
```

O nome da empresa é convertido para letras minúsculas e os espaços são substituídos por `_`.

Por exemplo:

```text
Empresa: Microhub
Arquivo: 03-client-gold/microhub.json
```

O arquivo deve conter os dados das instâncias no formato esperado pela aplicação, incluindo a propriedade `instancias`, com os endereços MAC e as métricas correspondentes.

A estrutura dos arquivos é gerada pelo processo de ETL do [Python MicroHub](https://github.com/microhub-project/python-microhub).

## Estrutura do projeto

```text
java-microhub
├── .env.example                 # Modelo das variáveis de ambiente
├── .gitignore
├── pom.xml                      # Dependências e configurações Maven
├── alertas.log                  # Histórico local dos alertas gerados
└── src
    └── main
        └── java
            └── school
                └── sptech
                    ├── Main.java              # Ponto de entrada e agendamento
                    ├── Ambiente.java          # Leitura das variáveis de ambiente
                    ├── ConexaoBanco.java      # Conexão com o MySQL
                    ├── Configs.java            # Consulta das configurações
                    ├── LeituraS3.java         # Leitura e extração dos dados do S3
                    ├── CicloMonitoramento.java # Execução dos ciclos de verificação
                    ├── Monitoramento.java      # Análise das métricas
                    ├── Alerta.java             # Identificação e gerenciamento de alertas
                    ├── AlertaBD.java           # Operações de alertas no MySQL
                    └── client
                        └── S3Provider.java    # Configuração do cliente AWS S3
```

## Integração com os demais microsserviços

O Java MicroHub é um dos componentes responsáveis pela identificação e gerenciamento de problemas na infraestrutura monitorada.

Sua integração com os demais repositórios ocorre da seguinte maneira:

| Repositório | Responsabilidade | Integração |
|---|---|---|
| [Web Application](https://github.com/microhub-project/web-application) | Sistema web e API principal | Consulta e gerenciamento dos alertas registrados no MySQL |
| [Python MicroHub](https://github.com/microhub-project/python-microhub) | Coleta, tratamento e armazenamento das métricas | Disponibiliza os arquivos JSON na camada Gold do S3 |
| [FinOps Predictability](https://github.com/microhub-project/finops-predictability) | Predição de custos e capacidade | Utiliza os históricos de infraestrutura armazenados no S3 |
| [File Analysis](https://github.com/microhub-project/file-analysis) | Simulação e disponibilização de dados para análises | Apoia análises de comportamento das instâncias |
| [Reports Generator](https://github.com/microhub-project/reports-generator) | Geração de relatórios em PDF | Utiliza os alertas registrados no banco de dados |

## Documentação

Para conhecer melhor o projeto MicroHub, acesse os seguintes materiais:

- [Repositório principal de documentação](https://github.com/microhub-project/docs)
- [Web Application](https://github.com/microhub-project/web-application)
- [Python MicroHub](https://github.com/microhub-project/python-microhub)
- [FinOps Predictability](https://github.com/microhub-project/finops-predictability)
- [File Analysis](https://github.com/microhub-project/file-analysis)
- [Reports Generator](https://github.com/microhub-project/reports-generator)

## Equipe MicroHub

- [Amanda Cardoso Reys](https://github.com/amandareys)
- [Andy Lin Araujo](https://github.com/Andylinaraujo)
- [Gabriel Matias da Palma](https://github.com/GabrielMatiasDaPalma)
- [Juan Oliveira Rodrigues](https://github.com/Juan-Oliveira-Rodrigues)
- [Lucas Raphael Garcia Quinália](https://github.com/lucasquinalia)
- [Yuri Aguilera Proença](https://github.com/aguilera-yuri)
