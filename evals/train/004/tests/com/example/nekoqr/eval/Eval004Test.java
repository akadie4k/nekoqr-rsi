package com.example.nekoqr.eval;

import com.example.nekoqr.controller.ShortLinkController;
import com.example.nekoqr.exception.GlobalExceptionHandler;
import com.example.nekoqr.mapper.ShortLinkMapper;
import com.example.nekoqr.service.ShortLinkService;
import com.example.nekoqr.service.spec.ShortLinkServiceSpec;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Eval004Test {

    private final ShortLinkService service = mock(ShortLinkService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ShortLinkController(Mappers.getMapper(ShortLinkMapper.class), service))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    private ResultActions create(String json) throws Exception {
        when(service.create(any())).thenReturn(new ShortLinkServiceSpec.ShortLinkResponse().setShortCode("abc123"));
        return mvc.perform(post("/api/v1/links").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions createAlias(String alias) throws Exception {
        return create("{\"originalUrl\":\"https://example.com\",\"customAlias\":\"" + alias + "\"}");
    }

    @Test
    void rejectsAliasThatCannotBeOpened() throws Exception {
        for (String alias : new String[]{"ab^c", "a[b]", "ab`c", "a b c", "ab", "a2345678901234567"}) {
            createAlias(alias).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
    }

    @Test
    void acceptsAliasFromReadme() throws Exception {
        for (String alias : new String[]{"spring", "My_Link-1", "abc", "ZZZ", "a234567890123456"}) {
            createAlias(alias).andExpect(status().isCreated());
        }
    }
}
