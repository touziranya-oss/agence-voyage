package tn.agence.vol.ws;

import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;
import java.util.List;
import tn.agence.vol.model.ReservationVol;
import tn.agence.vol.model.Vol;
import tn.agence.vol.service.VolException;
import tn.agence.vol.service.VolService;

/** Contrat SOAP "hérité" des vols (WSDL figé dans le dossier wsdl/). */
@WebService(serviceName = "VolService", portName = "VolPort", name = "VolPortType",
        targetNamespace = "http://agence.tn/vol")
public class VolWebService {
    private final VolService service = VolService.getInstance();

    @WebMethod
    @WebResult(name = "vol")
    public List<Vol> rechercherVols(@WebParam(name = "depart") String depart,
                                    @WebParam(name = "destination") String destination) {
        return service.rechercher(depart, destination);
    }

    @WebMethod
    @WebResult(name = "reservation")
    public ReservationVol reserverVol(@WebParam(name = "reference") String reference,
                                      @WebParam(name = "volId") long volId,
                                      @WebParam(name = "places") int places) throws VolFault {
        try {
            return service.reserver(reference, volId, places);
        } catch (VolException e) {
            throw new VolFault(e.getMessage());
        }
    }

    @WebMethod
    @WebResult(name = "reservation")
    public ReservationVol confirmerReservation(@WebParam(name = "reference") String reference) throws VolFault {
        try {
            return service.confirmer(reference);
        } catch (VolException e) {
            throw new VolFault(e.getMessage());
        }
    }

    @WebMethod
    @WebResult(name = "reservation")
    public ReservationVol annulerReservation(@WebParam(name = "reference") String reference) throws VolFault {
        try {
            return service.annuler(reference);
        } catch (VolException e) {
            throw new VolFault(e.getMessage());
        }
    }
}
