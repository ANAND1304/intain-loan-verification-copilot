package com.intain.loanverify.dto.auth;

public record LoginResponse(
        String token,
        String tokenType,
        UserSummary user
) {
    public static LoginResponse of(String token, UserSummary user) {
        return new LoginResponse(token, "Bearer", user);
    }
}
