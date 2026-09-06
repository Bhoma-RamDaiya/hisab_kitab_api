package com.hisabkitab.backend.location.application;
import com.hisabkitab.backend.location.infrastructure.CountryRepository;
import com.hisabkitab.backend.location.infrastructure.StateRepository;
import com.hisabkitab.backend.location.interfaces.DropdownResponse;
import com.hisabkitab.backend.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;


@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService{
    private  final CountryRepository countryRepository;
    private  final StateRepository stateRepository;
    @Override
    public ApiResponse<List<DropdownResponse>> getCountry() {
        List<DropdownResponse> countryList = countryRepository.findAll()
                .stream()
                .map(countryEntity -> DropdownResponse.builder()
                        .text(countryEntity.getCountryName())
                        .value(countryEntity.getId())
                        .build())
                .toList();
        return ApiResponse.<List<DropdownResponse>>builder().data(countryList).success(true).message("Country Fetched successfully")
                .build();
    }

    @Override
    public ApiResponse<List<DropdownResponse>> getStateByCountryId(Long countryId) {
        List<DropdownResponse> stateList = stateRepository.findByCountryId(countryId)
                .stream()
                .map(stateEntity -> DropdownResponse.builder()
                        .text(stateEntity.getStateName())
                        .value(stateEntity.getId())
                        .gstCode(stateEntity.getGstStateCode())
                        .parentId(stateEntity.getCountry().getId())
                        .build())
                .toList();
        return ApiResponse.<List<DropdownResponse>>builder().data(stateList).success(true).message("Country Fetched successfully")
                .build();
    }
}
