# 解决什么问题：
- jdbcTemplate.update 便携版不返回主键,使用重载方法jdbcTemplate.update(PreparedStatementCreator + KeyHolder 拿自增 id)
# 缺了会怎么样：
- POST 响应体里 id=null，调用方不知道新建的是哪条记录；库里数据其实插进去了，是"拿回执"这一环断了
# 上下游衔接：
- MySQL AUTO_INCREMENT 生成 id → JDBC 驱动（Statement.RETURN_GENERATED_KEYS 开关）
→ Spring 执行完把 id 填进你递的 GeneratedKeyHolder 盒子 → getKey() 取出
→ Controller 组装带 id 的新 Task 返回。上游是 INSERT 语句本身，下游是 POST 响应体
# 反例：
- 反例 =`KeyHolder.getKey()` 静态调用编译失败 + 用错重载盒子永远没货。
