package com.riskhan.yummy_pos._bk.controller;

import java.time.Duration;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.riskhan.yummy_pos._bk.service.ImageService;

import lombok.RequiredArgsConstructor;

/** Public, because an img tag cannot send the Authorization header. */
@RestController
@RequestMapping("/api/menu-images")
@RequiredArgsConstructor
public class MenuImageController {

	private final ImageService imageService;

	@GetMapping("/{fileName}")
	public ResponseEntity<Resource> find(@PathVariable String fileName) {
		Resource image = imageService.load(fileName);
		return ResponseEntity.ok()
				.contentType(MediaTypeFactory.getMediaType(image).orElse(MediaType.APPLICATION_OCTET_STREAM))
				// A new image always gets a new name, so browsers can keep this one.
				.cacheControl(CacheControl.maxAge(Duration.ofDays(365)).immutable())
				.body(image);
	}

}
