package edu.sqe.libraryhub;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FinesApiTest extends ApiTestBase {

    @Test
    void fineLookupReturnsMemberDaysAndTier() {
        given().queryParam("daysOverdue", 15)
        .when().get("/members/7/fines")
        .then()
            .statusCode(200)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/fine.schema.json"))
            .body("memberId", equalTo(7))
            .body("daysOverdue", equalTo(15))
            .body("tier", equalTo("High"));
    }

    @ParameterizedTest // N9 (BVA on Lab 5/6 tiers)
    @CsvSource({"0,None", "1,Low", "7,Low", "8,Medium", "14,Medium",
                "15,High", "30,High", "31,Severe"})
    void fineTierBoundaries(int days, String tier) {
        given().queryParam("daysOverdue", days)
        .when().get("/members/7/fines")
        .then().statusCode(200).body("tier", equalTo(tier));
    }

    @Test // N9: invalid class
    void negativeDaysOverdueReturns400() {
        given().queryParam("daysOverdue", -1)
        .when().get("/members/7/fines")
        .then()
            .statusCode(400)
            .body(matchesJsonSchemaInClasspath("schemas/error.schema.json"));
    }

    @Test
    void missingDaysOverdueReturns400() {
        given()
        .when().get("/members/7/fines")
        .then().statusCode(400).body("error", containsString("daysOverdue"));
    }

    @Test
    void nonNumericDaysOverdueReturns400() {
        given().queryParam("daysOverdue", "abc")
        .when().get("/members/7/fines")
        .then().statusCode(400);
    }
}
