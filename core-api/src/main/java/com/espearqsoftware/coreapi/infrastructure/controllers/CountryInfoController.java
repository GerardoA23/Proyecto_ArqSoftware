package com.espearqsoftware.coreapi.infrastructure.controllers;

import com.espearqsoftware.coreapi.infrastructure.soap.CountryInfoClient;
import com.espearqsoftware.coreapi.wsdl.CapitalCityResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/country")
@RequiredArgsConstructor
public class CountryInfoController {

    private final CountryInfoClient countryInfoClient;

    @GetMapping("/{isoCode}/capital")
    public CapitalCityResponse getCapital(@PathVariable String isoCode) {
        return countryInfoClient.getCapitalCity(isoCode);
    }
}
