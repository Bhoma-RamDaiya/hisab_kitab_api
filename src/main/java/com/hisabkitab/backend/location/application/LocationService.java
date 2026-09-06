package com.hisabkitab.backend.location.application;

import com.hisabkitab.backend.location.interfaces.DropdownResponse;
import com.hisabkitab.backend.shared.response.ApiResponse;

import java.util.List;

public interface LocationService {
    ApiResponse<List<DropdownResponse>> getCountry();
    ApiResponse<List<DropdownResponse>> getStateByCountryId(Long id);
}
