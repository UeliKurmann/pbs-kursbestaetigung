package ch.pbs.benevole.renderer.resources;

import jakarta.ws.rs.FormParam;

/**
 * Form parameters of a course. Separate from {@link KursParameterJson} because Quarkus REST does not allow a class
 * with {@link FormParam} fields as JSON body.
 */
public class KursParameterForm {

	@FormParam("name")
	String name;

	@FormParam("vorname")
	String vorname;

	@FormParam("wohnort")
	String wohnort;

	@FormParam("dauer")
	String dauer;

	@FormParam("kursOrt")
	String kursOrt;

	@FormParam("organisator")
	String organisator;

	@FormParam("geburtstag")
	String geburtstag;

	@FormParam("anrede")
	String anrede;

	public KursParameterJson toKursParameterJson() {
		final KursParameterJson parameter = new KursParameterJson();
		parameter.setName(name);
		parameter.setVorname(vorname);
		parameter.setWohnort(wohnort);
		parameter.setDauer(dauer);
		parameter.setKursOrt(kursOrt);
		parameter.setOrganisator(organisator);
		parameter.setGeburtstag(geburtstag);
		parameter.setAnrede(anrede);
		return parameter;
	}

}
