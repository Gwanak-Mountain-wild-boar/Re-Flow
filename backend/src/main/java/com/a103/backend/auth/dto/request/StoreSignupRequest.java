package com.a103.backend.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@Schema(name = "StoreSignupRequest", description = "가맹점 회원가입 요청")
public class StoreSignupRequest {
    @Schema(example = "store@example.com")
    @NotBlank(message = "이메일은 필수입니다.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @Schema(example = "password")
    @NotBlank(message = "비밀번호는 필수입니다.")
    private String password;

    @Schema(example = "이름")
    @NotBlank(message = "이름은 필수입니다.")
    @Size(max = 20, message = "이름은 20자 이하여야 합니다.")
    private String name;

    @Schema(example = "가게")
    @NotBlank(message = "카테고리는 필수입니다.")
    private String category;

    @Schema(example = "11680")
    @NotBlank(message = "지역코드는 필수입니다.")
    private String regionCode;

    @Schema(example = "1234-12313")
    @NotBlank(message = "계좌번호는 필수입니다.")
    @Size(max = 30, message = "계좌번호는 30자 이하여야 합니다.")
    private String account;

    @Schema(example = "123456")
    @NotBlank(message = "핀 번호는 필수입니다.")
    @Pattern(regexp = "\\d{6}", message = "핀 번호는 6자리 숫자여야 합니다.")
    private String pin;

    @Schema(type = "string", format = "binary", description = "증빙 서류 파일")
    private MultipartFile document;
}
