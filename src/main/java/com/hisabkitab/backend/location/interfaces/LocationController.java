package com.hisabkitab.backend.location.interfaces;

import com.hisabkitab.backend.location.application.LocationService;
import com.hisabkitab.backend.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/master/api")
public class LocationController {
    private  final LocationService locationService;


    @GetMapping("/countries")
    public ResponseEntity<ApiResponse<List<DropdownResponse>>> getCountry(){
        return  ResponseEntity.ok(locationService.getCountry());
    }
    @GetMapping("/country/states")
    public ResponseEntity<ApiResponse<List<DropdownResponse>>> getSateByCountryId(@RequestParam Long countryId){
        return  ResponseEntity.ok(locationService.getStateByCountryId(countryId));

    }
}
