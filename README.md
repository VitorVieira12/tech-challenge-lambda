# Tech Challenge - Lambda Authentication

Função serverless AWS Lambda para autenticação de clientes por CPF.

## Tecnologias

- Java 21
- AWS Lambda
- PostgreSQL (JDBC)
- JWT (jjwt)
- AWS SAM

## Funcionalidades

- Validação de CPF com algoritmo oficial
- Consulta ao banco RDS PostgreSQL
- Geração de token JWT (validade 24h)
- Integração com API Gateway

## Estrutura

```
tech-challenge-lambda/
├── src/
│   ├── main/java/com/lambda/
│   │   ├── AuthHandler.java          # Handler principal
│   │   ├── model/Cliente.java        # Modelo de dados
│   │   └── util/CpfValidator.java    # Validador de CPF
│   └── test/java/
├── .github/workflows/deploy.yml      # CI/CD
├── pom.xml
├── template.yaml                      # AWS SAM
└── README.md
```

## Configuração

### Variáveis de Ambiente

```bash
DB_HOST=tech-challenge-db.xxx.rds.amazonaws.com:5432/tech_challenge
DB_USERNAME=admin
DB_PASSWORD=<secret>
JWT_SECRET=<secret>
```

### Secrets Manager

Criar secrets no AWS Secrets Manager:

```bash
aws secretsmanager create-secret \
  --name tech-challenge-db \
  --secret-string '{"username":"admin","password":"xxx","host":"xxx.rds.amazonaws.com"}'

aws secretsmanager create-secret \
  --name tech-challenge-jwt \
  --secret-string '{"secret":"your-jwt-secret-key-here"}'
```

## Deploy

```bash
# Build
mvn clean package

# Deploy com SAM
sam build
sam deploy --guided
```

## API

### POST /auth

**Request:**
```json
{
  "cpf": "12345678901"
}
```

**Response (200):**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "type": "Bearer",
  "expiresIn": 86400000,
  "clienteId": 1,
  "clienteNome": "João Silva"
}
```

**Response (400):**
```json
{
  "message": "CPF inválido",
  "statusCode": 400
}
```

**Response (401):**
```json
{
  "message": "Cliente não encontrado ou inativo",
  "statusCode": 401
}
```

## CI/CD

Pipeline GitHub Actions:
- Build com Maven
- Testes unitários
- Package
- Deploy para AWS Lambda

## Monitoramento

- CloudWatch Logs
- CloudWatch Metrics (invocações, erros, latência)
- X-Ray tracing


