package api.utils;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.report.LevelResolver;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;

import java.nio.file.Path;

import static com.atlassian.oai.validator.report.ValidationReport.Level.IGNORE;

/**
 * Checks every response against the API's published OpenAPI spec.
 *
 * <p>Two rules are switched off. Request checks are off because negative tests send invalid
 * requests on purpose. "Status not in the spec" is off because the spec leaves out the 201,
 * 204, 400 and 404 responses of the tables and reservations endpoints (see TESTPLAN.md, known
 * findings); tests assert those statuses and their error shape explicitly instead.
 */
public final class ContractValidation {

    private ContractValidation() {
    }

    public static OpenApiValidationFilter filter() {
        Path spec = Path.of(Config.contractSpec());
        OpenApiInteractionValidator validator = OpenApiInteractionValidator
                .createForSpecificationUrl(spec.toUri().toString())
                .withLevelResolver(LevelResolver.create()
                        .withLevel("validation.request", IGNORE)
                        .withLevel("validation.response.status.unknown", IGNORE)
                        .build())
                .build();
        return new OpenApiValidationFilter(validator);
    }
}
