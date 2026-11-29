package edu.sqe.libraryhub;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ReturnApiTest extends ApiTestBase {

    @Test
    void returnBookRestoresAvailableCopy() {
        addBook("9780132350884", 1);
        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
            .when().post("/members/501/borrow").then().statusCode(200);

        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
        .when().post("/members/501/return")
        .then()
            .statusCode(200)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/inventory.schema.json"))
            .body("isbn", equalTo("9780132350884"))
            .body("availableCopies", equalTo(1));
    }

    @Test // N7
    void returnBookNotOnLoanToMemberReturns400() {
        addBook("9780132350884", 1);

        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
        .when().post("/members/501/return")
        .then()
            .statusCode(400)
            .body("error", containsString("not on loan"));
    }

    @Test
    void returnBookBorrowedByAnotherMemberReturns400() {
        addBook("9780132350884", 2);
        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
            .when().post("/members/1/borrow").then().statusCode(200);

        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
        .when().post("/members/2/return")
        .then().statusCode(400);
    }

    @Test
    void returnUnknownIsbnReturns404() {
        given().contentType(JSON).body(Map.of("isbn", "does-not-exist"))
        .when().post("/members/1/return")
        .then().statusCode(404);
    }
}
