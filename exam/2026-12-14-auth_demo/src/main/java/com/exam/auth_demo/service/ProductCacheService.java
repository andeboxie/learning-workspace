
@Service
public class ProductCacheService {
    private static final Logger log = LoggerFactory.getLogger(ProductCacheService.class);

    private static final String KEY_PREFIX = "productId:detail:";
    private static final Duration TTL = Duration.ofSeconds(120);

    private final ProductRepository productRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public ProductCacheService(ProductRepository productRepository, RedisTemplate<String, Object> redisTemplate) {
        this.productRepository = productRepository;
        this.redisTemplate = redisTemplate;
    }

    public Product findById(String productId) {
        String key = KEY_PREFIX + productId;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.info("缓存命中: key={}", key);
            return (Product) cached;
        }
        log.info("缓存未命中，回源 DB: key={}", key);
        Product data = productRepository.findById(productId);
        redisTemplate.opsForValue().set(key, data, TTL);
        log.info("已回填缓存: key={}, ttl={}s, rows={}", key, TTL.getSeconds(), data);
        return data;
    }

    public void evict(String productId) {
        String key = KEY_PREFIX + productId;
        redisTemplate.delete(key);
        log.info("写操作触发缓存失效: 删除 {} 个产品缓存 key", key);
    }
}
