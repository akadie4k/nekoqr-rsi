package com.example.nekoqr.eval;

import com.example.nekoqr.controller.RedirectController;
import com.example.nekoqr.service.ShortLinkService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Eval002Test {

    private final ShortLinkService service = mock(ShortLinkService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new RedirectController(service)).build();

    private String locationFor(String originalUrl) throws Exception {
        when(service.resolve("abc123")).thenReturn(originalUrl);
        return mvc.perform(get("/abc123"))
                .andExpect(status().isFound())
                .andReturn().getResponse().getHeader("Location");
    }

    // Tomcat drops a header that has characters outside ISO-8859-1, so Location must be percent-encoded
    @Test
    void thaiPathIsPercentEncoded() throws Exception {
        assertEquals("https://th.wikipedia.org/wiki/%E0%B9%81%E0%B8%A1%E0%B8%A7",
                locationFor("https://th.wikipedia.org/wiki/\u0E41\u0E21\u0E27"));
    }

    @Test
    void thaiQueryIsPercentEncoded() throws Exception {
        assertEquals("https://example.com/?q=%E0%B9%81%E0%B8%A1%E0%B8%A7&n=1",
                locationFor("https://example.com/?q=\u0E41\u0E21\u0E27&n=1"));
    }

    @Test
    void encodedUrlIsNotEncodedTwice() throws Exception {
        assertEquals("https://example.com/a%20b?q=%E0%B9%81", locationFor("https://example.com/a%20b?q=%E0%B9%81"));
    }

    @Test
    void twoHashesStillWork() throws Exception {
        String location = locationFor("https://example.com/a#b#c");
        assertTrue(location.equals("https://example.com/a#b#c") || location.equals("https://example.com/a#b%23c"), location);
    }
}
