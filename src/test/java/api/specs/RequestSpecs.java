package api.specs;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/** Request settings shared by the tests. */
public final class RequestSpecs {

    public static final String IDEMPOTENCY_KEY = "Idempotency-Key";

    private static final RequestSpecification JSON = new RequestSpecBuilder()
            .setContentType(ContentType.JSON)
            .setAccept(ContentType.JSON)
            .build();

    private RequestSpecs() {
    }

    /** Sends and accepts JSON. */
    public static RequestSpecification json() {
        return JSON;
    }

    /** JSON plus the Idempotency-Key header that POST /api/bookings requires. */
    public static RequestSpecification booking(String idempotencyKey) {
        return new RequestSpecBuilder()
                .addRequestSpecification(JSON)
                .addHeader(IDEMPOTENCY_KEY, idempotencyKey)
                .build();
    }
}
