package com.fsd41.review.auth;
import com.fsd41.review.domain.UserAccount;
import com.fsd41.review.service.AccountService;
import com.fsd41.review.web.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AccountService accounts;private final JwtService tokens;private final boolean secure;private final Clock clock;
    public AuthController(AccountService accounts,JwtService tokens,@Value("${app.cookie.secure}")boolean secure,Clock clock){
        this.accounts=accounts;this.tokens=tokens;this.secure=secure;this.clock=clock;
    }
    public record Register(@NotBlank @Size(max=100) String name,@NotBlank @Email @Size(max=180) String email,@NotBlank @Size(min=8,max=72) String password){}
    public record Login(@NotBlank @Email @Size(max=180) String email,@NotBlank @Size(max=72) String password){}
    @GetMapping("/csrf") public Map<String,String> csrf(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
    @PostMapping("/register") public ResponseEntity<ApiResponse<UserAccount.View>> register(@Valid @RequestBody Register v){
        return ResponseEntity.status(201).body(ApiResponse.created(accounts.register(v.name(),v.email(),v.password()).view()));
    }
    @PostMapping("/login") public ResponseEntity<ApiResponse<UserAccount.View>> login(@Valid @RequestBody Login v){
        UserAccount user=accounts.login(v.email(),v.password());JwtService.Issued issued=tokens.issue(user.id);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie(issued.token(),Duration.between(clock.instant(),issued.expiresAt())).toString()).body(ApiResponse.ok(user.view()));
    }
    @GetMapping("/me") public ApiResponse<UserAccount.View> me(@AuthenticationPrincipal SessionUser principal){return ApiResponse.ok(accounts.current(principal).view());}
    @PostMapping("/logout") public ResponseEntity<ApiResponse<String>> logout(@AuthenticationPrincipal SessionUser principal){
        accounts.logout(principal);return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,cookie("",Duration.ZERO).toString()).body(ApiResponse.ok("Signed out"));
    }
    private ResponseCookie cookie(String value,Duration age){return ResponseCookie.from(JwtFilter.COOKIE,value).httpOnly(true).secure(secure).sameSite("Lax").path("/").maxAge(age).build();}
}
