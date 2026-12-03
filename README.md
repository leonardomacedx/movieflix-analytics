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
- GitHub Actions para CI/CD

## Como rodar

Pré-requisito: Docker com Docker Compose.

```bash
docker compose up --build -d
```

A aplicação ficará disponível em:

- API: <http://localhost:8080/api/movies>
- Swagger UI: <http://localhost:8080/q/swagger-ui>
- OpenAPI: <http://localhost:8080/q/openapi>
- Health check: <http://localhost:8080/q/health>

Para acompanhar os logs:

```bash
docker compose logs -f app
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
| `DB_PORT` | `5432` | Porta do PostgreSQL exposta na máquina |
| `APP_PORT` | `8080` | Porta da aplicação exposta na máquina |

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
curl -i -X POST http://localhost:8080/api/movies \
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
curl http://localhost:8080/api/movies
```

### Buscar por ID

```bash
curl http://localhost:8080/api/movies/1
```

### Atualizar

```bash
curl -X PUT http://localhost:8080/api/movies/1 \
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
curl -i -X DELETE http://localhost:8080/api/movies/1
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
./mvnw quarkus:dev
```

A aplicação usará, por padrão, `localhost:5432` e as credenciais definidas em `application.properties`.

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

## Banco de dados

As migrations ficam em `src/main/resources/db/migration`. A migration inicial cria a tabela `movies`, incluindo a constraint que garante notas entre 0 e 10.

O schema é criado pelo Flyway na inicialização; o Hibernate apenas valida o mapeamento das entidades.

## Estrutura

```text
src/main/java/com/lmdp/movieflix/
├── domain/          Entidade Movie
├── repository/      MovieRepository com Panache
├── service/         Regras de negócio e transações
├── resource/        Endpoints REST e DTOs
└── exception/       Tratamento padronizado de erros
```
