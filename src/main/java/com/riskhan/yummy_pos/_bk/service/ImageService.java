package com.riskhan.yummy_pos._bk.service;

import org.springframework.core.io.Resource;

public interface ImageService {

	/** Saves a JPG, PNG or WebP image and returns its new file name. */
	String save(byte[] image);

	Resource load(String fileName);

	/** Deletes the replaced image after a commit, or the new one after a rollback. Either can be null. */
	void deleteUnusedLater(String oldImage, String newImage);

}
