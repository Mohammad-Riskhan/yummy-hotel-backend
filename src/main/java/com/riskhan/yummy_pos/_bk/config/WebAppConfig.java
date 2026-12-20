package com.riskhan.yummy_pos._bk.config;

import java.io.IOException;
import java.nio.file.Path;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import lombok.RequiredArgsConstructor;

/** Serves the built React app from `app.web.dir`. In development this is empty and Vite serves it. */
@Configuration
@RequiredArgsConstructor
public class WebAppConfig implements WebMvcConfigurer {

	private static final String INDEX = "index.html";

	private final AppProperties properties;

	@Override
	public void addViewControllers(ViewControllerRegistry registry) {
		if (isEnabled()) {
			registry.addViewController("/").setViewName("forward:/" + INDEX);
		}
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		if (isEnabled()) {
			String location = Path.of(properties.web().dir()).toAbsolutePath().normalize().toUri().toString();
			registry.addResourceHandler("/**")
					.addResourceLocations(location.endsWith("/") ? location : location + "/")
					// The browser asks each time, so an update is visible at once.
					.setCacheControl(CacheControl.noCache())
					.resourceChain(false)
					.addResolver(new PageResolver());
		}
	}

	private boolean isEnabled() {
		return !properties.web().dir().isBlank();
	}

	/** Page addresses such as /orders/15 get index.html, so refreshing a page works. */
	private static final class PageResolver extends PathResourceResolver {

		@Override
		protected Resource getResource(String path, Resource location) throws IOException {
			Resource file = super.getResource(path, location);
			boolean isPage = !path.startsWith("api/") && !path.contains(".");
			return file == null && isPage ? super.getResource(INDEX, location) : file;
		}

	}

}
