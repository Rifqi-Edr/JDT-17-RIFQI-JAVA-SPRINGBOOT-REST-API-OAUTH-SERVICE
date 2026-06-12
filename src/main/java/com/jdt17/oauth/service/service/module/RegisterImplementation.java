package com.jdt17.oauth.service.service.module;

import com.jdt17.oauth.service.components.runtime.exception.CoreThrowHandler;
import com.jdt17.oauth.service.data.module.UserDTO;
import com.jdt17.oauth.service.data.request.OauthRegisterRequest;
import com.jdt17.oauth.service.data.request.RequestWrapperDTO;
import com.jdt17.oauth.service.data.response.RestApiError;
import com.jdt17.oauth.service.data.response.RestApiResponse;
import com.jdt17.oauth.service.data.response.module.OauthRegisterResponse;
import com.jdt17.oauth.service.service.repository.OauthRepository;
import com.jdt17.oauth.service.service.utility.OauthJWTUtility;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegisterImplementation implements RegisterInterface {

    private static final int REG_ACCESS_TTL_SECONDS = 3600;

    private final OauthRepository oauthRepository;
    private final OauthJWTUtility oauthJWTUtility;
    private final MessageSource messageSource;

    @Override
    public RestApiResponse<OauthRegisterResponse> register(RequestWrapperDTO<OauthRegisterRequest> requestWrapperDTO) throws CoreThrowHandler {

        OauthRegisterRequest request = requestWrapperDTO.getRequest();
        Optional<UserDTO> existingUser = oauthRepository.getByUsersEmail(request.getOauthRegisterRequestEmail());

        if (existingUser.isPresent()) {
            throw new CoreThrowHandler(RestApiError.EMAIL_ALREADY_REGISTERED, messageSource);
        }

        UserDTO userDTO = UserDTO.builder()
                .usersEmail(request.getOauthRegisterRequestEmail())
                .usersFullname(request.getOauthRegisterRequestFullName())
                .usersCredentials(request.getOauthRegisterRequestPassword())
                .usersDevice(request.getOauthRegisterRequestDevice())
                .usersStatus(true)
                .usersCreatedDate(LocalDateTime.now())
                .build();

        oauthRepository.save(userDTO);
        log.info("[RegisterImplementation] User registered: {}", userDTO.getUsersEmail());

        String jwt = oauthJWTUtility.generateOAUTHToken(
                userDTO,
                REG_ACCESS_TTL_SECONDS,
                requestWrapperDTO.getRequestRemoteIp()
        );

        OauthRegisterResponse registerResponse = new OauthRegisterResponse();
        registerResponse.setAuthToken(jwt);
        registerResponse.setUsersFullName(userDTO.getUsersFullname());

        return RestApiResponse.<OauthRegisterResponse>builder()
                .restApiResponseHttpCode(HttpStatus.CREATED.value())
                .restApiResponseResult(registerResponse)
                .restApiResponseMessage("Registration successful")
                .build();
    }
}
