package ch.pbs.benevole.renderer.resources;

import jakarta.inject.Inject;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/benevole/renderer")
@Produces(MediaType.APPLICATION_JSON)
public class BenevoleRendererResource {

	private static final Logger LOG = LoggerFactory.getLogger(BenevoleRendererResource.class);

	@Inject
	Renderer renderer;

	@Inject
	PdfRequestCounter pdfRequestCounter;

	public BenevoleRendererResource() {
		// default constructor.
	}

	@POST
	@Path("/pdf/{kurs}/{lang}")
	@Produces("application/pdf")
	@Consumes(MediaType.APPLICATION_JSON)
	public Response getPdfFromJson(@PathParam("kurs") String kurs, @PathParam("lang") String lang, KursParameterJson kpj) {
		pdfRequestCounter.increment();
		LOG.info("Kurs: {}, Sprache: {}", kurs, lang);
		try {
			return Response.ok()//
					.header(HttpHeaders.CONTENT_DISPOSITION, createContentDisposition(kurs)) //
					.entity(renderer.renderPdf(kurs, lang, kpj)).build();
		} catch (Exception e) {
			LOG.error("Could not produce PDF.", e);
			return Response.serverError().build();
		}
	}

	@POST
	@Path("/pdf/{kurs}/{lang}")
	@Produces("application/pdf")
	@Consumes(MediaType.APPLICATION_FORM_URLENCODED)
	public Response getPdfFromUrlencoded(@PathParam("kurs") String kurs, @PathParam("lang") String lang, @BeanParam KursParameterForm form) {
		final KursParameterJson kpj = form.toKursParameterJson();
		pdfRequestCounter.increment();
		LOG.info("Kurs: {}, Sprache: {}", kurs, lang);
		try {
			return Response.ok()//
					.header(HttpHeaders.CONTENT_DISPOSITION, createContentDisposition(kurs)) //
					.entity(renderer.renderPdf(kurs, lang, kpj)).build();
		} catch (Exception e) {
			LOG.error("Could not produce PDF.", e);
			return Response.serverError().build();
		}
	}

	private String createContentDisposition(String kurs) {
		return String.format("attachment; filename=\"%s.pdf\"", kurs);
	}
}