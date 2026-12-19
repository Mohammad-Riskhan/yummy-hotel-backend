package com.riskhan.yummy_pos._bk.service.impl;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.riskhan.yummy_pos._bk.config.AppProperties;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.exception.NotFoundException;
import com.riskhan.yummy_pos._bk.service.ImageService;

import lombok.extern.slf4j.Slf4j;

/** Keeps images in a folder on this PC. File names are always created here, never taken from the user. */
@Slf4j
@Service
public class ImageServiceImpl implements ImageService {

	private static final Pattern FILE_NAME = Pattern.compile("[0-9a-f-]{36}\\.(jpg|png|webp)");

	private final Path folder;

	public ImageServiceImpl(AppProperties properties) {
		this.folder = Path.of(properties.images().dir());
	}

	@Override
	public String save(byte[] image) {
		String fileName = UUID.randomUUID() + "." + detectType(image);
		try {
			Files.createDirectories(folder);
			Files.write(folder.resolve(fileName), image);
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not save the image", ex);
		}
		return fileName;
	}

	@Override
	public Resource load(String fileName) {
		if (FILE_NAME.matcher(fileName).matches()) {
			Resource image = new FileSystemResource(folder.resolve(fileName));
			if (image.exists()) {
				return image;
			}
		}
		throw new NotFoundException("Image not found.");
	}

	@Override
	public void deleteUnusedLater(String oldImage, String newImage) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				String unused = status == STATUS_COMMITTED ? oldImage : newImage;
				if (unused != null) {
					delete(unused);
				}
			}
		});
	}

	private void delete(String fileName) {
		try {
			Files.deleteIfExists(folder.resolve(fileName));
		}
		catch (IOException ex) {
			// A leftover file is harmless, so do not fail the request.
			log.warn("Could not delete image {}", fileName, ex);
		}
	}

	/** Checks the content itself, because a file extension can be wrong. */
	private String detectType(byte[] image) {
		String start = new String(image, 0, Math.min(image.length, 12), StandardCharsets.ISO_8859_1);
		if (start.startsWith("\u00FF\u00D8\u00FF")) {
			return "jpg";
		}
		if (start.startsWith("\u0089PNG")) {
			return "png";
		}
		if (start.startsWith("RIFF") && start.endsWith("WEBP")) {
			return "webp";
		}
		throw new InvalidInputException("file", "Choose a JPG, PNG or WebP image.");
	}

}
