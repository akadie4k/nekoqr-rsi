package com.example.nekoqr.controller;

import com.example.nekoqr.exception.LinkExpiredException;
import com.example.nekoqr.exception.LinkNotFoundException;
import com.example.nekoqr.service.ShortLinkService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.nio.charset.StandardCharsets;

@RestController
@RequiredArgsConstructor
public class RedirectController {

    private static final MediaType HTML_UTF8 = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    private final ShortLinkService shortLinkService;

    // 302 Found Temporary Redirect
    @GetMapping("/{code:[A-Za-z0-9_-]{3,16}}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        String originalUrl = shortLinkService.resolve(code);

        // Change URI to raw Location header instead of URI.create() to allow URLs with multiple '#'
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, originalUrl)
                .build();
    }

    // People open short links in a browser, so return they a page. The API still returns JSON.
    @ExceptionHandler(LinkNotFoundException.class)
    public ResponseEntity<Resource> handleLinkNotFound() {
        return getHtmlPage(HttpStatus.NOT_FOUND, "pages/link-not-found.html");
    }


    @ExceptionHandler(LinkExpiredException.class)
    public ResponseEntity<Resource> handleLinkExpired() {
        return getHtmlPage(HttpStatus.GONE, "pages/link-unavailable.html"); // 410
    }


    // set cacheControl to no-store : browsers may cache 404/410
    private ResponseEntity<Resource> getHtmlPage(HttpStatus status, String path) {
        return ResponseEntity.status(status)
                .contentType(HTML_UTF8)
                .cacheControl(CacheControl.noStore())
                .body(new ClassPathResource(path));
    }

}
