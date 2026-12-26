package ch.pbs.benevole.renderer.resources;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

import java.io.IOException;
import java.net.URL;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;

@QuarkusTest
public class RendererApiTest {

	private static final String JSON = """
			{"name":"Müller","vorname":"Gerda","wohnort":"Zürich","dauer":"28.09.2017 - 29.09.2017",
			"kursOrt":"Solothurn","organisator":"Pfadibewegung Schweiz (PBS)","geburtstag":"09.08.1977",
			"anrede":"Frau","unknown":"ignored"}""";

	@TestHTTPResource(value = "/healthcheck", management = true)
	URL healthcheck;

	@TestHTTPResource(value = "/prometheus-metrics", management = true)
	URL metrics;

	@ParameterizedTest
	@CsvSource({ "de", "fr", "it" })
	public void demoPdfForAllCourses(final String lang) throws IOException {
		for (final String kurs : new String[] { "al-kurs", "aufbaukurs", "basiskurs", "coachkurs", "futurakurs",
				"leitpfadikurs", "panoramakurs", "spektrumkurs", "topkurs" }) {
			assertThat(pdfText(given().get("/benevole/demo/pdf/{kurs}/{lang}", kurs, lang).then())).isNotBlank();
		}
	}

	@ParameterizedTest
	@ValueSource(strings = { "/benevole/renderer", "/kurs/renderer" })
	public void pdfFromJson(final String base) throws IOException {
		final ValidatableResponse response = given().contentType("application/json; charset=UTF-8").body(JSON)
				.post(base + "/pdf/basiskurs/de").then()
				.header("Content-Disposition", "attachment; filename=\"basiskurs.pdf\"");
		assertThat(pdfText(response)).contains("Müller", "Zürich", "Solothurn");
	}

	@ParameterizedTest
	@ValueSource(strings = { "/benevole/renderer", "/kurs/renderer" })
	public void pdfFromForm(final String base) throws IOException {
		final ValidatableResponse response = given().contentType("application/x-www-form-urlencoded; charset=UTF-8")
				.formParam("name", "Müller").formParam("vorname", "Zoé").formParam("wohnort", "Les Diablerets")
				.formParam("dauer", "28.09.2017 - 29.09.2017").formParam("kursOrt", "Genève")
				.formParam("organisator", "Pfadibewegung Schweiz (PBS)").formParam("geburtstag", "09.08.1977")
				.formParam("anrede", "M.")
				.post(base + "/pdf/topkurs/fr").then()
				.header("Content-Disposition", "attachment; filename=\"topkurs.pdf\"");
		assertThat(pdfText(response)).contains("Müller", "Zoé", "aux Diablerets", "Genève", "Mouvement Scout de Suisse");
	}

	@Test
	public void longFormFieldIsAccepted() throws IOException {
		final ValidatableResponse response = given().contentType("application/x-www-form-urlencoded; charset=UTF-8")
				.formParam("name", "Müller").formParam("vorname", "Zoé").formParam("wohnort", "Zürich")
				.formParam("dauer", "28.09.2017 - 29.09.2017").formParam("kursOrt", "Solothurn ".repeat(1000))
				.formParam("organisator", "PBS").formParam("geburtstag", "09.08.1977").formParam("anrede", "Frau")
				.post("/kurs/renderer/pdf/basiskurs/de").then();
		assertThat(pdfText(response)).contains("Solothurn");
	}

	@Test
	public void unknownCourseIsServerError() {
		given().contentType(ContentType.JSON).body(JSON).post("/kurs/renderer/pdf/unknown/de").then().statusCode(500);
	}

	@Test
	public void invalidJsonIsBadRequest() {
		given().contentType(ContentType.JSON).body("{").post("/kurs/renderer/pdf/basiskurs/de").then().statusCode(400);
	}

	@Test
	public void demoAndPing() {
		given().get("/benevole/demo/json").then().statusCode(200).body("name", equalTo("Rengel"));
		given().get("/benevole/demo/index").then().statusCode(200).contentType(ContentType.HTML)
				.body(containsString("Bénévole Renderer"), not(containsString("${timestamp}")));
		given().get("/benevole/check/ping").then().statusCode(200).body(equalTo("pong"));
	}

	@Test
	public void adminEndpoints() {
		given().get(healthcheck).then().statusCode(200).body("status", equalTo("UP"));
		given().get("/benevole/check/ping").then().statusCode(200);
		given().get(metrics).then().statusCode(200).body(containsString("http_server_requests_seconds"));
		given().get("/healthcheck").then().statusCode(404);
	}

	@Test
	public void pdfRequestsAreCounted() {
		final double before = pdfRequests();
		given().contentType(ContentType.JSON).body(JSON).post("/kurs/renderer/pdf/basiskurs/de").then().statusCode(200);
		given().contentType(ContentType.JSON).body(JSON).post("/benevole/renderer/pdf/unknown/de").then().statusCode(500);
		given().contentType(ContentType.URLENC).formParam("name", "Test").post("/kurs/renderer/pdf/basiskurs/de");
		given().get("/benevole/demo/pdf/basiskurs/de").then().statusCode(200);
		assertThat(pdfRequests() - before).isEqualTo(3);
	}

	private double pdfRequests() {
		return given().get(metrics).then().statusCode(200).extract().asString().lines()
				.filter(line -> line.startsWith("benevole_pdf_requests_total"))
				.mapToDouble(line -> Double.parseDouble(line.substring(line.lastIndexOf(' ') + 1))).findFirst().orElseThrow();
	}

	private static String pdfText(final ValidatableResponse response) throws IOException {
		final byte[] pdf = response.statusCode(200).contentType("application/pdf").extract().asByteArray();
		final PdfReader reader = new PdfReader(pdf);
		final StringBuilder text = new StringBuilder();
		for (int page = 1; page <= reader.getNumberOfPages(); page++) {
			text.append(new PdfTextExtractor(reader).getTextFromPage(page));
		}
		return text.toString();
	}

}
