package ceb.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // =========================================================================
            // 1. TẮT BẢO VỆ CSRF (ĐIỂM MẤU CHỐT SỬA LỖI BẤM NÚT KHÔNG CHẠY)
            // Trong môi trường đồ án học thuật, tắt CSRF giúp các Form POST (Đăng nhập, Đăng ký)
            // hoạt động mượt mà mà không bị Spring Security chặn ngầm (lỗi 403).
            // =========================================================================
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests((req) -> req
                // 2. Cấp quyền truy cập tự do cho trang tĩnh và các endpoint Xác thực
                .requestMatchers("/", "/register", "/login", "/forgot-password", "/logout-success").permitAll()
                .requestMatchers("/css/**", "/js/**", "/images/**", "/fonts/**", "/webjars/**").permitAll()
                
                // 3. CHUẨN BẢO MẬT: Ngăn chặn truy cập trái phép bằng cách ép cứng Quyền (Role)
                .requestMatchers("/admin/**").hasAnyRole("ADMIN") 
                .requestMatchers("/user/**").hasAnyRole("USER")   
                
                // 4. Các request còn lại (như xem thông tin cá nhân) bắt buộc phải đăng nhập
                .anyRequest().authenticated()
            )
            .formLogin((form) -> form
                .loginPage("/login")
                .loginProcessingUrl("/login") // Lắng nghe dữ liệu POST từ form login
                .defaultSuccessUrl("/", true) // Đăng nhập thành công -> Trạm điều phối HomeController
                .failureUrl("/login?error")   // Đăng nhập thất bại -> Trả về trang login kèm cờ ?error
                .permitAll()
            )
            .logout((logout) -> logout
                // Chấp nhận HTTP GET từ thẻ <a> (Sửa lỗi 404 Whitelabel)
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "GET"))
                
                // Chuyển hướng đến trang đếm ngược 5 giây
                .logoutSuccessUrl("/logout-success")
                
                // Xóa sạch phiên làm việc
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );
            
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}