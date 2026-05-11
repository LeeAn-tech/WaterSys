package ceb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan; // Thêm import này

@SpringBootApplication
@ComponentScan(basePackages = "ceb") // Thêm dòng này để chắc chắn 100% nó quét thư mục "ceb"
public class WatermanagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(WatermanagementApplication.class, args);
    }
}