package com.unicorn.edumng.edumngsvc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class AuthLoginResponse {

    private String accessToken;
    private String refreshToken;
    private String instructorId;
    private String instructorName;
    private String email;
}
