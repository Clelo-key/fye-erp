package cn.fye.module.system.controller.admin.token;

import cn.fye.framework.common.exception.enums.GlobalErrorCodeConstants;
import cn.fye.framework.tenant.core.aop.TenantIgnore;
import cn.fye.module.system.service.token.MapTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.TimeUnit;


/**
 * @Author: Fly
 * @CreateTime: 2026-02-01
 * @Version: 1.0
 */
@Slf4j
@Tag(name = "管理后台 - 第三方Token")
@TenantIgnore
@RestController
@RequestMapping("system/token")
@RequiredArgsConstructor
public class MapTokenController {

    private final MapTokenService mapTokenService;

    @GetMapping("/map/{type}/{z}/{x}/{y}")
    public Mono<ResponseEntity<byte[]>> getMapTileAsync(
            @PathVariable String type,
            @PathVariable String z,
            @PathVariable String x,
            @PathVariable String y) {
        return mapTokenService.getTile(type, z, x, y);
    }

    @GetMapping("/inputtips")
    public Mono<ResponseEntity<String>> getAddressListByKey(@RequestParam String key) {
        if (key == null || key.isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }
        return mapTokenService.search(key);
    }
}