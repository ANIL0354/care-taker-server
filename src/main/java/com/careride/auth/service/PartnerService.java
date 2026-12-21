package com.careride.auth.service;

import com.careride.auth.dto.CreatePartnerRequest;
import com.careride.user.dto.UserResponse;

import java.util.List;

public interface PartnerService {

    List<UserResponse> listPartners();

    UserResponse createPartner(CreatePartnerRequest request);
}
