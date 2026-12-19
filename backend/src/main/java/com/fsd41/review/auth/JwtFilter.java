package com.fsd41.review.auth;
import com.fsd41.review.domain.*;
import io.jsonwebtoken.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
public final class JwtFilter extends OncePerRequestFilter {
    public static final String COOKIE="stagegate_session";
    private final JwtService tokens;private final MongoTemplate mongo;
    public JwtFilter(JwtService tokens,MongoTemplate mongo){this.tokens=tokens;this.mongo=mongo;}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        String token=null;
        Cookie[] cookies=request.getCookies();if(cookies!=null)for(Cookie c:cookies)if(COOKIE.equals(c.getName())){token=c.getValue();break;}
        if(token==null){String h=request.getHeader("Authorization");if(h!=null&&h.startsWith("Bearer "))token=h.substring(7);}
        if(token!=null&&!token.isBlank()&&SecurityContextHolder.getContext().getAuthentication()==null){
            try{
                Claims c=tokens.parse(token);
                if(c.getId()!=null&&c.getSubject()!=null&&c.getExpiration()!=null&&mongo.findById(c.getId(),RevokedToken.class)==null){
                    UserAccount u=mongo.findById(c.getSubject(),UserAccount.class);
                    if(u!=null&&u.active){
                        SessionUser user=new SessionUser(u.id,u.role,c.getId(),c.getExpiration().toInstant());
                        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user,null,List.of(new SimpleGrantedAuthority("ROLE_"+u.role.name()))));
                    }
                }
            }catch(JwtException|IllegalArgumentException ignored){SecurityContextHolder.clearContext();}
        }
        chain.doFilter(request,response);
    }
}
