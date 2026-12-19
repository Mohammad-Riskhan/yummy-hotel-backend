package com.riskhan.yummy_pos._bk.service;

import com.riskhan.yummy_pos._bk.dto.request.SettingsRequest;
import com.riskhan.yummy_pos._bk.dto.response.SettingsResponse;

public interface SettingService {

	SettingsResponse find();

	SettingsResponse update(SettingsRequest request);

	SettingsResponse setLogo(byte[] image);

	SettingsResponse removeLogo();

}
