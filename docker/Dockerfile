# Runs the API test suite. Build from the repository root, with the API repository checked out
# in api/ so its OpenAPI spec is in the build context:
#   docker build -f docker/Dockerfile -t selassies-api-tests .
FROM maven:3.9.13-eclipse-temurin-21

WORKDIR /suite

# Dependencies first, in their own layer, so they are only downloaded when pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
COPY api/docs/openapi.yaml ./openapi.yaml

ENV API_BASE_URL=http://localhost:8080 \
    CONTRACT_SPEC=/suite/openapi.yaml

# Run the tests, always build the Allure report (a failing run needs it most), then exit with
# the tests' own result so a failure still fails the container and the pipeline.
CMD ["sh", "-c", "mvn -B test; status=$?; mvn -B -q allure:report; exit $status"]
