package tn.agence.facturation.ws;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import java.math.BigDecimal;
import tn.agence.facturation.model.Facture;
import tn.agence.facturation.service.FacturationException;
import tn.agence.facturation.service.FacturationService;

@WebService(serviceName = "FacturationService", portName = "FacturationPort", name = "FacturationPortType",
        targetNamespace = "http://agence.tn/facturation")
public class FacturationWebService {
    private final FacturationService service = new FacturationService();

    @WebMethod
    @WebResult(name = "facture")
    public Facture genererFacture(@WebParam(name = "reference") String reference,
                                  @WebParam(name = "clientEmail") String clientEmail,
                                  @WebParam(name = "libelle") String libelle,
                                  @WebParam(name = "montant") BigDecimal montant) throws FactureFault {
        try {
            return service.generer(reference, clientEmail, libelle, montant);
        } catch (FacturationException e) {
            throw new FactureFault(e.getMessage());
        }
    }

    @WebMethod
    @WebResult(name = "facture")
    public Facture consulterFacture(@WebParam(name = "reference") String reference) throws FactureFault {
        try {
            return service.consulter(reference);
        } catch (FacturationException e) {
            throw new FactureFault(e.getMessage());
        }
    }
}
