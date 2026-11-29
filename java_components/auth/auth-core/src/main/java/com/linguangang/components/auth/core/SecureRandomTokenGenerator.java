import java.security.SecureRandom;
import java.util.Base64;
import com.linguangang.components.auth.core.TokenGenerator;

public class SecureRandomTokenGenerator implements TokenGenerator {
    @Override
    public String generate() {
        // 安全随机数生成器（密码学强度，不可预测——不要用 new Random()）
        SecureRandom random = new SecureRandom();
        // 32 字节的随机缓冲区
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        // URL 安全的 Base64 编码，去掉末尾的 = 填充
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return "secure-token-" + token;
    }
}