package tn.agence.paiement.ws;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import tn.agence.paiement.model.Paiement;
import tn.agence.paiement.service.CarteInvalideException;
import tn.agence.paiement.service.FondsInsuffisantException;
import tn.agence.paiement.service.PaiementService;

/** Contrat SOAP "hérité" de la banque (WSDL figé dans le dossier wsdl/). */
@WebService(serviceName = "PaiementService", portName = "PaiementPort", name = "PaiementPortType",
        targetNamespace = "http://agence.tn/paiement")
public class PaiementWebService {
    private final PaiementService service = new PaiementService();

    @WebMethod
    @WebResult(name = "paiement")
    public Paiement autoriserPaiement(@WebParam(name = "reference") String reference,
                                      @WebParam(name = "numeroCarte") String numeroCarte,
                                      @WebParam(name = "montant") BigDecimal montant)
            throws CarteInvalideFault, FondsInsuffisantFault {
        try {
            return service.autoriser(reference, numeroCarte, montant);
        } catch (CarteInvalideException e) {
            throw new CarteInvalideFault(e.getMessage());
        } catch (FondsInsuffisantException e) {
            throw new FondsInsuffisantFault(e.getMessage());
        }
    }

    @WebMethod
    @WebResult(name = "paiement")
    public Paiement annulerPaiement(@WebParam(name = "reference") String reference) {
        return service.annuler(reference);
    }

    @WebMethod
    @WebResult(name = "paiement")
    public Paiement consulterStatut(@WebParam(name = "reference") String reference) {
        return service.consulter(reference);
    }
}
