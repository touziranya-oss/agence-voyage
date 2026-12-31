package tn.agence.voyage.client;

import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import tn.agence.commun.Env;
import tn.agence.voyage.soap.facturation.Facture;
import tn.agence.voyage.soap.facturation.FactureFault_Exception;
import tn.agence.voyage.soap.facturation.FacturationPortType;
import tn.agence.voyage.soap.facturation.FacturationService;

public class FacturationClient {
    private final FacturationService service =
            new FacturationService(FacturationClient.class.getResource("/wsdl/facturation.wsdl"));
    private final String adresse = Env.get("FACTURATION_URL", "http://localhost:8086/facturation");

    private FacturationPortType port() {
        return SoapReglages.configurer(service.getFacturationPort(), adresse, 10_000);
    }

    public Facture generer(String reference, String email, String libelle, BigDecimal montant)
            throws EchecParticipant {
        try {
            return port().genererFacture(reference, email, libelle, montant);
        } catch (FactureFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false);
        } catch (WebServiceException e) {
            throw new EchecParticipant("facturation-service ne répond pas", true);
        }
    }

    public Facture consulter(String reference) throws EchecParticipant {
        try {
            return port().consulterFacture(reference);
        } catch (FactureFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false);
        } catch (WebServiceException e) {
            throw new EchecParticipant("facturation-service ne répond pas", true);
        }
    }
}
