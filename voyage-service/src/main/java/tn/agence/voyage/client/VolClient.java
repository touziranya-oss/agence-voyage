package tn.agence.voyage.client;

import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import java.util.List;
import tn.agence.commun.Env;
import tn.agence.voyage.soap.vol.Vol;
import tn.agence.voyage.soap.vol.VolFault_Exception;
import tn.agence.voyage.soap.vol.VolPortType;
import tn.agence.voyage.soap.vol.VolService;

public class VolClient {
    private final VolService service = new VolService(VolClient.class.getResource("/wsdl/vol.wsdl"));
    private final String adresse = Env.get("VOL_URL", "http://localhost:8082/vol");

    private VolPortType port() {
        return SoapReglages.configurer(service.getVolPort(), adresse, 10_000);
    }

    public List<Vol> rechercher(String depart, String destination) {
        return port().rechercherVols(depart, destination);
    }

    public BigDecimal reserver(String reference, long volId, int places) throws EchecParticipant {
        try {
            return port().reserverVol(reference, volId, places).getMontant();
        } catch (VolFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false);
        } catch (WebServiceException e) {
            throw new EchecParticipant("vol-service ne répond pas", true);
        }
    }

    public void confirmer(String reference) throws EchecParticipant {
        try {
            port().confirmerReservation(reference);
        } catch (VolFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false);
        } catch (WebServiceException e) {
            throw new EchecParticipant("vol-service ne répond pas", true);
        }
    }

    public void annuler(String reference) throws EchecParticipant {
        try {
            port().annulerReservation(reference);
        } catch (VolFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false);
        } catch (WebServiceException e) {
            throw new EchecParticipant("vol-service ne répond pas", true);
        }
    }
}
