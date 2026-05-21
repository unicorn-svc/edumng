package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.request.AuthLoginRequest;
import com.unicorn.edumng.edumngsvc.dto.request.AuthRefreshRequest;
import com.unicorn.edumng.edumngsvc.dto.response.AuthLoginResponse;

public interface AuthService {

    AuthLoginResponse login(AuthLoginRequest request);

    AuthLoginResponse refresh(AuthRefreshRequest request);
}
