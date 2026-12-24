# Runs the API test suite. Expects the API repository checked out in api/, for its OpenAPI spec:
#   docker build -t selassies-api-tests .
FROM maven:3.9.13-eclipse-temurin-21

WORKDIR /suite

# Dependencies first, in their own layer, so they are only downloaded when pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
COPY run-tests.sh .
COPY api/docs/openapi.yaml ./openapi.yaml

ENV API_BASE_URL=http://localhost:8080 \
    CONTRACT_SPEC=/suite/openapi.yaml

ENTRYPOINT ["sh", "run-tests.sh"]
