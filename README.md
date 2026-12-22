# MovieFlix Analytics

[![Testes do PR](https://github.com/leonardomacedx/movieflix-analytics/actions/workflows/pr-tests.yml/badge.svg)](https://github.com/leonardomacedx/movieflix-analytics/actions/workflows/pr-tests.yml)

API REST para cadastro e avaliação de filmes, construída com Java 21, Quarkus 3.40, Maven, PostgreSQL e Flyway.

## Tecnologias

- Java 21
- Quarkus 3.40
- Maven Wrapper
- Hibernate ORM com Panache
- PostgreSQL 17
- Flyway para migrations
- Bean Validation
- SmallRye OpenAPI + Swagger UI
- JUnit 5, REST Assured e Testcontainers
- Docker multi-stage e Docker Compose
- Nginx como proxy reverso
- GitHub Actions para CI/CD

## Como rodar

Pré-requisito: Docker com Docker Compose.

```bash
docker compose up --build -d
```

A aplicação ficará disponível através do Nginx em:

- API (OLTP): <http://localhost/api/movies>
- API Analytics (Data Mart): <http://localhost/api/analytics/summary>
- Dashboard Analytics (Chart.js): <http://localhost/analytics.html>
- Swagger UI: <http://localhost/q/swagger-ui>
- OpenAPI: <http://localhost/q/openapi>
- Health check: <http://localhost/q/health>

O Nginx é o único serviço publicado para acesso HTTP, e apenas em `127.0.0.1`. O PostgreSQL também fica restrito a `127.0.0.1`, para o desenvolvimento local. A aplicação não é publicada no host, então nenhum serviço fica acessível pela rede local ou pela internet.

```text
Navegador local
      │
      ▼
localhost:80
      │
      ▼
Nginx (movieflix-nginx)
      │
      ▼
app:8080 (movieflix-app)
      │
      ▼
db:5432 (movieflix-db)
```

Para acompanhar os logs:

```bash
docker compose logs -f nginx app
```

Para parar os containers:

```bash
docker compose down
```

Para parar e apagar também os dados do PostgreSQL:

```bash
docker compose down -v
```

## Configuração

O `docker-compose.yml` possui valores padrão e funciona sem nenhum arquivo adicional. Para personalizar portas, banco ou credenciais, crie um `.env` a partir do exemplo:

```bash
cp .env.example .env
```

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_NAME` | `movieflix` | Nome do banco |
| `DB_USER` | `movieflix` | Usuário do banco |
| `DB_PASSWORD` | `movieflix` | Senha do banco |
| `DB_PORT` | `5433` | Porta do PostgreSQL exposta apenas em `127.0.0.1` (mapeada para `5432` no container) |
| `NGINX_PORT` | `80` | Porta do Nginx exposta em `127.0.0.1` |
| `OMDB_API_KEY` | *(opcional)* | Chave gratuita da OMDb API para recoletar `data/lake/movies.csv` |

## Proxy reverso (Nginx)

O arquivo [`nginx/default.conf`](nginx/default.conf) configura o proxy para `http://app:8080` e encaminha os headers `Host`, `X-Real-IP`, `X-Forwarded-For`, `X-Forwarded-Proto`, `X-Forwarded-Host` e `X-Forwarded-Port`.

Para validar a configuração do Nginx:

```bash
docker compose exec nginx nginx -t
```

Se a porta `80` já estiver em uso na máquina, altere no `.env`:

```dotenv
NGINX_PORT=8088
```

O acesso passa a ser `http://localhost:8088`.

Também é possível usar `http://movieflix.localhost`, pois navegadores modernos resolvem o sufixo `.localhost` para `127.0.0.1`. Nesse caso, acesse:

- <http://movieflix.localhost/api/movies>
- <http://movieflix.localhost/q/swagger-ui>

Esse cenário é apenas local: não há DuckDNS, HTTPS público ou liberação de portas no roteador.

## API

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/movies` | Lista os filmes ordenados por título |
| `GET` | `/api/movies/{id}` | Busca um filme pelo ID |
| `POST` | `/api/movies` | Cadastra um filme |
| `PUT` | `/api/movies/{id}` | Atualiza um filme |
| `DELETE` | `/api/movies/{id}` | Exclui um filme |

### Cadastrar

```bash
curl -i -X POST http://localhost/api/movies \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Interestelar",
    "synopsis": "Uma equipe viaja por um buraco de minhoca em busca de um novo lar.",
    "genre": "Ficção científica",
    "releaseYear": 2014,
    "rating": 9
  }'
```

Resposta `201 Created`:

```json
{
  "id": 1,
  "title": "Interestelar",
  "synopsis": "Uma equipe viaja por um buraco de minhoca em busca de um novo lar.",
  "genre": "Ficção científica",
  "releaseYear": 2014,
  "rating": 9
}
```

### Listar

```bash
curl http://localhost/api/movies
```

### Buscar por ID

```bash
curl http://localhost/api/movies/1
```

### Atualizar

```bash
curl -X PUT http://localhost/api/movies/1 \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Interestelar",
    "synopsis": "Uma equipe viaja por um buraco de minhoca em busca de um novo lar.",
    "genre": "Ficção científica",
    "releaseYear": 2014,
    "rating": 10
  }'
```

### Excluir

```bash
curl -i -X DELETE http://localhost/api/movies/1
```

### Validação

- `title` é obrigatório e aceita no máximo 255 caracteres;
- `rating` é obrigatório e deve estar entre 0 e 10;
- `releaseYear`, quando informado, deve estar entre 1888 e 2100;
- `synopsis` aceita no máximo 2000 caracteres;
- `genre` aceita no máximo 80 caracteres.

Erros de validação retornam `400` com a lista de campos inválidos. Filmes inexistentes retornam `404`.

## Desenvolvimento local

Para rodar a aplicação fora do container, suba apenas o PostgreSQL:

```bash
docker compose up -d db
DB_PORT=5433 ./mvnw quarkus:dev
```

A aplicação se conectará ao PostgreSQL em `localhost:5433` (porta externa padrão do `docker-compose.yml`). Nesse modo, o Quarkus sobe diretamente em <http://localhost:8080>, sem passar pelo Nginx.

O PostgreSQL continua exposto apenas em `127.0.0.1`, então o banco não fica acessível pela rede.

Para empacotar localmente:

```bash
./mvnw clean package
java -jar target/quarkus-app/quarkus-run.jar
```

## Testes

Os testes usam Quarkus Dev Services com Testcontainers, que sobe automaticamente um PostgreSQL 17 temporário. É necessário ter o Docker em execução.

Para executar toda a suíte:

```bash
./mvnw test
```

Para executar apenas uma classe de testes:

```bash
./mvnw -Dtest=MovieResourceTest test
```

A suíte cobre:

- criação, listagem, busca, atualização e exclusão via API REST;
- validação de campos e respostas `400` e `404`;
- ordenação por título e normalização dos campos de texto;
- regras da camada de serviço;
- validações do DTO de entrada e mapeamento do DTO de saída.

## CI/CD

O fluxo é dividido em dois workflows:

1. [`.github/workflows/pr-tests.yml`](.github/workflows/pr-tests.yml) executa `./mvnw -B verify` quando um PR é aberto, atualizado ou reaberto. Se os testes falharem, o check fica vermelho e o merge é bloqueado; se passarem, o merge é liberado.
2. [`.github/workflows/publish-image.yml`](.github/workflows/publish-image.yml) é executado somente em pushes na `main`, ou seja, após o merge de um PR. Ele constrói a imagem e publica a tag `latest` no Docker Hub.

Pushes diretos na `main` devem ser bloqueados pela ruleset do repositório. Assim, a imagem só é publicada depois que o PR passou pelos testes e foi mergeado.

### Secrets

Para publicar a imagem, crie o repositório `movieflix-analytics` no Docker Hub e configure os seguintes secrets no GitHub:

| Secret | Descrição |
|---|---|
| `DOCKERHUB_USERNAME` | Usuário do Docker Hub |
| `DOCKERHUB_TOKEN` | Access token do Docker Hub com permissão de leitura e escrita |

A imagem é publicada como `<DOCKERHUB_USERNAME>/movieflix-analytics:latest`. Apenas a tag `latest` é mantida; cada merge na `main` sobrescreve a imagem anterior.

### Proteção da branch `main`

Configure uma ruleset ou branch protection rule com:

- exigência de pull request antes do merge;
- status check obrigatório `testes`;
- opção **Require branches to be up to date before merging**;
- bloqueio de force push e de exclusão da branch;
- nenhuma exceção de bypass.

Para um projeto individual, mantenha **Required approvals** em `0`, pois o autor do PR não consegue aprovar o próprio PR. O bloqueio do merge é feito pelo check de testes.

PRs vindos de forks executam os testes sem acesso aos secrets. Como a publicação só acontece após o merge na `main`, as credenciais do Docker Hub não são expostas durante a validação do PR.

## Arquitetura de Dados (Data Lake, ETL, DW e Data Mart)

Além do fluxo transacional (OLTP) de cadastro de filmes no schema `public`, o projeto implementa o ecossistema analítico completo separado por camadas no mesmo PostgreSQL 17:

```text
OMDb API (opcional)
        │
        ▼
Data Lake (data/lake/)
├── movies.csv
├── users.csv
└── ratings.csv
        │
        ▼  ETL em Java 21 (records + JDBC + transação idempotente)
Data Warehouse (schema dw - Star Schema)
├── dw.dim_movies
├── dw.dim_genres + dw.bridge_movie_genres
├── dw.dim_users
├── dw.fact_ratings
└── dw.etl_runs
        │
        ▼  VIEWs analíticas (Flyway V3)
Data Mart (schema dm)
├── dm.vw_top_10_movies_by_genre
├── dm.vw_avg_rating_by_age_group
├── dm.vw_ratings_by_country
├── dm.vw_movie_popularity
└── dm.vw_genre_performance
        │
        ├──▶ Consultas SQL (data/sql/analytical_queries.sql)
        └──▶ API /api/analytics/* + Dashboard (/analytics.html)
```

### 1. Data Lake (`data/lake/`)

Os arquivos CSV brutos já vêm versionados no repositório para permitir execução offline e testes automatizados no CI, contendo sujeiras realistas (espaços extras, `"N/A"` no padrão OMDb, variações de país como `"BR"`/`"brasil"`, duplicatas e linhas inválidas) para demonstrar tratamento de dados no ETL:

- [`data/lake/movies.csv`](data/lake/movies.csv)
- [`data/lake/users.csv`](data/lake/users.csv)
- [`data/lake/ratings.csv`](data/lake/ratings.csv)

Caso queira recoletar `data/lake/movies.csv` diretamente da **OMDb API**, configure uma chave gratuita em `OMDB_API_KEY` e execute o coletor:

```bash
./mvnw -q package -DskipTests
OMDB_API_KEY=sua_chave_aqui java -cp "target/quarkus-app/app/*:target/quarkus-app/lib/main/*:target/quarkus-app/lib/boot/*" \
  com.lmdp.movieflix.data.extract.OmdbDataLakeCollector
```

### 2. Executar o ETL (Data Lake → Data Warehouse)

Com o Docker Compose em execução (`docker compose up --build -d`), rode o serviço de ETL sob demanda:

```bash
docker compose --profile etl run --rm etl
```

O ETL em Java 21 (`MovieFlixEtlMain`) lê os CSVs com parser RFC 4180, limpa e normaliza os registros, descarta dados inválidos/duplicados, carrega as tabelas do schema `dw` via JDBC em lote com `UPSERT` (idempotente) e registra a execução em `dw.etl_runs`.

### 3. Consultas Analíticas via SQL (Data Mart)

Para executar todas as perguntas de negócio diretamente contra o Data Mart no PostgreSQL:

```bash
docker compose exec -T db psql -U movieflix -d movieflix -f - < data/sql/analytical_queries.sql
```

### 4. Endpoints REST de Analytics e Dashboard

Com o ETL carregado, os insights do Data Mart também ficam disponíveis via HTTP atrás do Nginx:

- Dashboard visual (Chart.js): <http://localhost/analytics.html>
- `GET /api/analytics/summary` — KPIs consolidados do DW/DM
- `GET /api/analytics/popular-movies?limit=5` — Top 5 filmes mais populares
- `GET /api/analytics/genres` — Avaliação média por gênero
- `GET /api/analytics/countries` — Número de avaliações e usuários ativos por país
- `GET /api/analytics/age-groups` — Nota média por faixa etária
- `GET /api/analytics/top-movies-by-genre?genre=Drama` — Top 10 filmes mais bem avaliados por gênero

## Banco de dados

As migrations ficam em `src/main/resources/db/migration`:

- `V1__create_movies_table.sql`: tabela transacional `public.movies` (OLTP).
- `V2__create_dw_schema.sql`: schema `dw` com dimensões, tabela ponte de gêneros, tabela fato `fact_ratings` e auditoria `etl_runs`.
- `V3__create_dm_views.sql`: schema `dm` com as 5 VIEWs do Data Mart.

O schema é criado pelo Flyway na inicialização; o Hibernate apenas valida o mapeamento das entidades transacionais.

## Estrutura

```text
data/
├── lake/            Arquivos CSV brutos do Data Lake (movies, users, ratings)
└── sql/             Consultas analíticas SQL prontas sobre o Data Mart

src/main/java/com/lmdp/movieflix/
├── domain/          Entidade Movie (OLTP)
├── repository/      MovieRepository com Panache
├── service/         Regras de negócio e transações (OLTP)
├── resource/        Endpoints REST e DTOs de filmes
├── exception/       Tratamento padronizado de erros
├── analytics/       Endpoints REST (/api/analytics/*) e repositório JDBC do Data Mart
└── data/
    ├── extract/     Coletor OMDb API (HttpClient + Jackson)
    ├── model/       Records imutáveis do ETL
    └── etl/         Parser CSV, transformações, carga JDBC e CLI do ETL

src/main/resources/
├── db/migration/    Migrations Flyway (V1 OLTP, V2 DW, V3 Data Mart)
└── META-INF/resources/
    └── analytics.html  Dashboard interativo (HTML + Chart.js)
```
