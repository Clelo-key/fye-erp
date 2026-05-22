package cn.fye.module.system.service.token;

import java.util.concurrent.TimeUnit;

import org.springframework.http.ResponseEntity;

import com.github.benmanes.caffeine.cache.Cache;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;
/**
 *@Author: Fly
 *@CreateTime: 2026-04-26
 *@Version: 1.0
 */
@Service
@Slf4j
public class MapTokenService {

	@Value("${geovisearth-key.tile-url}")
	private String tileUrl;

	@Value("${geovisearth-key.cia-url}")
	private String ciaUrl;

	@Value("${geovisearth-key.search-url}")
	private String searchUrl;

	@Value("${geovisearth-key.static-token}")
	private String token;

	@Resource
	private WebClient webClient;

	@Resource
	private Cache<String, byte[]> tileCache;

	@Resource
	private Cache<String, String> searchCache;

	public Mono<ResponseEntity<byte[]>> getTile(String type, String z, String x, String y) {
		String key = String.join(":", type, z, x, y);
		byte[] cache = tileCache.getIfPresent(key);
		if (cache != null) {
			return Mono.just(
					ResponseEntity.ok()
							.cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
							.body(cache)
			);
		}

		String url = buildUrl(type, z, x, y);

		return webClient.get()
				.uri(url)
				.retrieve()
				.toEntity(byte[].class)
				.map(res -> {
					byte[] body = res.getBody();

					if (body != null) {
						tileCache.put(key, body);
					}

					return buildImageResponse(res);
				})
				.onErrorResume(this::handleError);
	}

	public Mono<ResponseEntity<String>> search(String key) {
		String cache = searchCache.getIfPresent(key);
		if (cache != null) {
			return Mono.just(ResponseEntity.ok()
					.contentType(MediaType.APPLICATION_JSON)
					.body(cache));
		}

		String url = UriComponentsBuilder.fromUriString(searchUrl)
				.queryParam("keyword", key)
				.build()
				.toUriString();

		return webClient.get()
				.uri(url)
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.retrieve()
				.toEntity(String.class)
				.map(res -> {
					if (res.getBody() != null) {
						searchCache.put(key, res.getBody());
					}
					return ResponseEntity
							.status(res.getStatusCode())
							.contentType(MediaType.APPLICATION_JSON)
							.body(res.getBody());
				})
				.onErrorResume(this::handleError);
	}

	private ResponseEntity<byte[]> buildImageResponse(ResponseEntity<byte[]> res) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(
				res.getHeaders().getContentType() != null ?
						res.getHeaders().getContentType() :
						MediaType.IMAGE_PNG
		);
		headers.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic());

		return new ResponseEntity<>(res.getBody(), headers, res.getStatusCode());
	}

	private <T> Mono<ResponseEntity<T>> handleError(Throwable e) {
		log.error("地图服务异常", e);
		return Mono.just(ResponseEntity.status(HttpStatus.BAD_GATEWAY).build());
	}

	private String buildUrl(String type, String z, String x, String y) {
		String baseUrl = "cia".equalsIgnoreCase(type) ? ciaUrl : tileUrl;

		return UriComponentsBuilder.fromUriString(baseUrl)
				.pathSegment(z, x, y)
				.queryParam("format", "webp")
				.queryParam("tmsIds", "w")
				.queryParam("token", token)
				.build()
				.toUriString();
	}
}