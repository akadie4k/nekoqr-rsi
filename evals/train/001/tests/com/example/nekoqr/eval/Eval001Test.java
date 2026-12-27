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

class Eval001Test {

    private final ShortLinkService service = mock(ShortLinkService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new RedirectController(service)).build();

    private String locationFor(String originalUrl) throws Exception {
        when(service.resolve("abc123")).thenReturn(originalUrl);
        return mvc.perform(get("/abc123"))
                .andExpect(status().isFound())
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void redirectsWhenUrlHasTwoHashes() throws Exception {
        String location = locationFor("https://example.com/a#b#c");
        assertTrue(location.equals("https://example.com/a#b#c") || location.equals("https://example.com/a#b%23c"), location);
    }

    @Test
    void ordinaryUrlIsUnchanged() throws Exception {
        assertEquals("https://example.com/a?x=1&y=2#top", locationFor("https://example.com/a?x=1&y=2#top"));
    }
}
