package com.example.nekoqr.eval;

import com.example.nekoqr.controller.RedirectController;
import com.example.nekoqr.controller.ShortLinkController;
import com.example.nekoqr.exception.GlobalExceptionHandler;
import com.example.nekoqr.exception.LinkExpiredException;
import com.example.nekoqr.exception.LinkNotFoundException;
import com.example.nekoqr.mapper.ShortLinkMapper;
import com.example.nekoqr.service.ShortLinkService;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Eval101Test {

    private static final String BROWSER = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8";

    private final ShortLinkService service = mock(ShortLinkService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new RedirectController(service),
                    new ShortLinkController(Mappers.getMapper(ShortLinkMapper.class), service))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    private void assertHtmlPage(String path, int expectedStatus) throws Exception {
        MockHttpServletResponse response = mvc.perform(get(path).header("Accept", BROWSER))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andReturn().getResponse();
        assertTrue(response.getContentAsString().toLowerCase().contains("<html"), "body is not an HTML page");
        assertTrue(String.valueOf(response.getHeader("Cache-Control")).contains("no-store"), "page can be cached");
    }

    @Test
    void missingLinkShowsHtml() throws Exception {
        when(service.resolve("nope")).thenThrow(new LinkNotFoundException("nope"));
        assertHtmlPage("/nope", 404);
    }

    @Test
    void expiredLinkShowsHtml() throws Exception {
        when(service.resolve("old1")).thenThrow(new LinkExpiredException("old1"));
        assertHtmlPage("/old1", 410);
    }

    @Test
    void apiStillReturnsJson() throws Exception {
        when(service.getByCode("nope")).thenThrow(new LinkNotFoundException("nope"));
        mvc.perform(get("/api/v1/links/nope"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
