package com.riskhan.yummy_pos._bk.controller;

import java.io.IOException;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.riskhan.yummy_pos._bk.dto.request.SettingsRequest;
import com.riskhan.yummy_pos._bk.dto.response.SettingsResponse;
import com.riskhan.yummy_pos._bk.service.SettingService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/settings")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class SettingController {

	private final SettingService settingService;

	/** Cashiers need these to print bills. */
	@GetMapping
	@PreAuthorize("hasRole('CASHIER')")
	public SettingsResponse find() {
		return settingService.find();
	}

	@PutMapping
	public SettingsResponse update(@Valid @RequestBody SettingsRequest request) {
		return settingService.update(request);
	}

	@PostMapping("/logo")
	public SettingsResponse setLogo(@RequestParam MultipartFile file) throws IOException {
		return settingService.setLogo(file.getBytes());
	}

	@DeleteMapping("/logo")
	public SettingsResponse removeLogo() {
		return settingService.removeLogo();
	}

}
