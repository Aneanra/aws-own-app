# aws-own-app

# Image Service

Spring Boot 3 / Java 17. Metadata in PostgreSQL (RDS), files in S3.

## Configure (env vars)
`DB_URL` (e.g. `jdbc:postgresql://<rds-host>:5432/images`), `DB_USERNAME`, `DB_PASSWORD`, `S3_BUCKET`, `AWS_REGION`.
AWS credentials come from the default chain (IAM role, env vars, `~/.aws`). The table is auto-created.

## Run
    mvn spring-boot:run

## Try it
    curl localhost:8080/health
    curl -F name=cat -F image=@cat.png localhost:8080/v1/images
    curl localhost:8080/v1/images
    curl "localhost:8080/v1/images?name=cat"
    curl -OJ "localhost:8080/v1/images/download?name=cat"
    curl -X DELETE localhost:8080/v1/images/<id>
