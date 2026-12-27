package com.example.nekoqr.eval;

import com.example.nekoqr.controller.AuthController;
import com.example.nekoqr.exception.GlobalExceptionHandler;
import com.example.nekoqr.mapper.UserMapper;
import com.example.nekoqr.repository.UserRepository;
import com.example.nekoqr.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class Eval005Test {

    private static final String THAI = "\u0E01"; // one character, 3 bytes in UTF-8

    private final UserRepository repository = mock(UserRepository.class);
    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new AuthController(
                    new UserServiceImpl(repository, new BCryptPasswordEncoder(4), mapper), mapper))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    private ResultActions register(String password) throws Exception {
        when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
        return mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"neko\",\"password\":\"" + password + "\"}"));
    }

    @Test
    void rejectsPasswordOver72Bytes() throws Exception {
        register(THAI.repeat(25)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void acceptsPasswordUpTo72Bytes() throws Exception {
        for (String password : new String[]{"password", "a".repeat(72), THAI.repeat(8), THAI.repeat(24)}) {
            register(password).andExpect(status().isCreated());
        }
    }

    @Test
    void stillRejectsShortPassword() throws Exception {
        register("short").andExpect(status().isBadRequest());
    }
}
