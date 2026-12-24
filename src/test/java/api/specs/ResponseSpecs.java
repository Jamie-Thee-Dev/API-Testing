package api.specs;

import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.ResponseSpecification;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

/** Response checks shared by the tests. */
public final class ResponseSpecs {

    private ResponseSpecs() {
    }

    /** The ApiError shape every error response must have, per the OpenAPI components. */
    public static ResponseSpecification apiError(int status) {
        return new ResponseSpecBuilder()
                .expectStatusCode(status)
                .expectContentType(ContentType.JSON)
                .expectBody("status", equalTo(status))
                .expectBody("error", not(emptyOrNullString()))
                .expectBody("message", not(emptyOrNullString()))
                .expectBody("timestamp", notNullValue())
                .expectBody("fields", notNullValue())
                .build();
    }
}
