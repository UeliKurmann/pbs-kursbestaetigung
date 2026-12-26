package ch.pbs.benevole.renderer.resources;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.runtime.Startup;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Counts all PDF requests by POST as benevole_pdf_requests_total. Registered at startup, so that Prometheus sees the
 * value 0 before the first request. Otherwise increase() misses the first request after each restart.
 */
@Startup
@Singleton
public class PdfRequestCounter {

	private final Counter counter;

	@Inject
	PdfRequestCounter(final MeterRegistry registry) {
		counter = Counter.builder("benevole.pdf.requests").description("Number of PDF requests by POST").register(registry);
	}

	public void increment() {
		counter.increment();
	}

}
