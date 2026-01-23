package com.espearqsoftware.coreapi.infrastructure.soap;

import com.espearqsoftware.coreapi.wsdl.CapitalCity;
import com.espearqsoftware.coreapi.wsdl.CapitalCityResponse;
import org.springframework.ws.client.core.support.WebServiceGatewaySupport;

public class CountryInfoClient extends WebServiceGatewaySupport {

    public CapitalCityResponse getCapitalCity(String isoCode) {
        CapitalCity request = new CapitalCity();
        request.setSCountryISOCode(isoCode);

        return (CapitalCityResponse) getWebServiceTemplate()
                .marshalSendAndReceive("http://webservices.oorsprong.org/websamples.countryinfo/CountryInfoService.wso", request);
    }
}
