package tn.agence.voyage.client;

import jakarta.xml.ws.WebServiceException;
import java.math.BigDecimal;
import tn.agence.commun.Env;
import tn.agence.voyage.soap.paiement.CarteInvalideFault_Exception;
import tn.agence.voyage.soap.paiement.FondsInsuffisantFault_Exception;
import tn.agence.voyage.soap.paiement.PaiementPortType;
import tn.agence.voyage.soap.paiement.PaiementService;

public class PaiementClient {
    private final PaiementService service =
            new PaiementService(PaiementClient.class.getResource("/wsdl/paiement.wsdl"));
    private final String adresse = Env.get("PAIEMENT_URL", "http://localhost:8085/paiement");
    private final int delai = Env.getInt("PAIEMENT_TIMEOUT_MS", 4000);

    private PaiementPortType port() {
        return SoapReglages.configurer(service.getPaiementPort(), adresse, delai);
    }

    public void autoriser(String reference, String carte, BigDecimal montant) throws EchecParticipant {
        try {
            port().autoriserPaiement(reference, carte, montant);
        } catch (CarteInvalideFault_Exception | FondsInsuffisantFault_Exception e) {
            throw new EchecParticipant(e.getMessage(), false); // refus certain
        } catch (WebServiceException e) {
            throw new EchecParticipant("Pas de réponse de la banque", true);
        }
    }

    public String consulterStatut(String reference) throws EchecParticipant {
        try {
            return port().consulterStatut(reference).getStatut();
        } catch (WebServiceException e) {
            throw new EchecParticipant("consulterStatut sans réponse", true);
        }
    }

    public void annuler(String reference) throws EchecParticipant {
        try {
            port().annulerPaiement(reference);
        } catch (WebServiceException e) {
            throw new EchecParticipant("Annulation du paiement impossible : " + e.getMessage(), true);
        }
    }
}
