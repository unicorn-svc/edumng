package com.unicorn.edumng.edumngsvc.service;

import com.unicorn.edumng.edumngsvc.dto.response.InstructorSettingsResponse;

public interface InstructorSettingsService {

    InstructorSettingsResponse getSettings(String instructorId);
}
