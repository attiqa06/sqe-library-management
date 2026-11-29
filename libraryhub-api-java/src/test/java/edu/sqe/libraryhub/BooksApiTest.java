package edu.sqe.libraryhub;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class BooksApiTest extends ApiTestBase {

    // ---------- Task 3: positive ----------

    @Test
    void createBookReturns201AndBookJson() {
        given().contentType(JSON)
            .body(Map.of("title", "Clean Code", "isbn", "9780132350884",
                         "author", "R. Martin", "totalCopies", 3))
        .when().post("/books")
        .then()
            .statusCode(201)                                              // layer 1
            .contentType(JSON)                                            // layer 1
            .body(matchesJsonSchemaInClasspath("schemas/book.schema.json")) // layer 2
            .body("title", equalTo("Clean Code"))                         // layer 3
            .body("isbn", equalTo("9780132350884"))
            .body("author", equalTo("R. Martin"))
            .body("availableCopies", equalTo(3));
    }

    @Test
    void listBooksReturnsAllAddedBooks() {
        addBook("9780132350884", 1);
        addBook("9780201633610", 2);

        given()
        .when().get("/books")
        .then()
            .statusCode(200)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/book-list.schema.json"))
            .body("size()", equalTo(2))
            .body("isbn", contains("9780132350884", "9780201633610"))
            .body("availableCopies", contains(1, 2));
    }

    @Test
    void getBookByIsbnReturnsThatBook() {
        addBook("9780132350884", 4);

        given()
        .when().get("/books/9780132350884")
        .then()
            .statusCode(200)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/book.schema.json"))
            .body("isbn", equalTo("9780132350884"))
            .body("title", equalTo("Clean Code"))
            .body("availableCopies", equalTo(4));
    }

    // ---------- Task 4: negative and boundary ----------

    @Test // N1
    void getUnknownIsbnReturns404() {
        given()
        .when().get("/books/0000000000000")
        .then()
            .statusCode(404)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/error.schema.json"))
            .body("error", notNullValue());
    }

    @Test // N3
    void createBookWithoutTitleReturns400MentioningTitle() {
        given().contentType(JSON)
            .body(Map.of("isbn", "9780132350884", "author", "R. Martin", "totalCopies", 1))
        .when().post("/books")
        .then()
            .statusCode(400)
            .body("error", containsString("title"));
    }

    @Test // N4 (BVA lower boundary: 0 invalid, 1 valid)
    void totalCopiesBoundaryZeroRejectedOneAccepted() {
        given().contentType(JSON)
            .body(Map.of("title", "T", "isbn", "111", "author", "A", "totalCopies", 0))
        .when().post("/books")
        .then().statusCode(400);

        given().contentType(JSON)
            .body(Map.of("title", "T", "isbn", "111", "author", "A", "totalCopies", 1))
        .when().post("/books")
        .then().statusCode(201);
    }

    @Test // N5
    void duplicateIsbnReturns409() {
        addBook("9780132350884", 1);

        given().contentType(JSON)
            .body(Map.of("title", "Other", "isbn", "9780132350884",
                         "author", "X", "totalCopies", 1))
        .when().post("/books")
        .then()
            .statusCode(409)
            .body("error", notNullValue());
    }

    @Test // N8 (optional): malformed JSON
    void malformedJsonReturns400() {
        given().contentType(JSON).body("{\"title\": ")
        .when().post("/books")
        .then().statusCode(400);
    }

    @Test // N8 (optional): wrong media type
    void textPlainBodyReturns415() {
        given().contentType("text/plain").body("hello")
        .when().post("/books")
        .then().statusCode(415);
    }

    // ---------- Task 5: schema contract and timing ----------

    @Test
    void bookListMatchesContractSchema() {
        addBook("9780132350884", 1);
        addBook("9780201633610", 2);

        given()
        .when().get("/books")
        .then()
            .statusCode(200)
            .body(matchesJsonSchemaInClasspath("schemas/book-list.schema.json"));
    }

    @Test
    void listBooksRespondsWithinOneSecond() {
        // Timing assertions on shared machines (CI runners, busy laptops) are noisy,
        // so the limit is deliberately generous: it catches gross regressions
        // (e.g. an accidental blocking call) without causing flaky failures.
        given()
        .when().get("/books")
        .then()
            .statusCode(200)
            .time(lessThan(1000L));
    }
}
