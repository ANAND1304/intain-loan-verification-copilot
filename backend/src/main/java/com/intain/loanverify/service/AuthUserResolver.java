package com.intain.loanverify.service;

import com.intain.loanverify.entity.User;
import com.intain.loanverify.exception.ResourceNotFoundException;
import com.intain.loanverify.repository.UserRepository;
import com.intain.loanverify.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Controllers get a lightweight UserPrincipal from the security context;
 * services that need to persist a relationship (e.g. uploaded_files.uploaded_by)
 * need the actual managed User entity. This is the one place that bridges them.
 */
@Service
@RequiredArgsConstructor
public class AuthUserResolver {

    private final UserRepository userRepository;

    public User resolve(UserPrincipal principal) {
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user no longer exists"));
    }
}
