q1:

1.它解决了新增后主键id不返回,可以拿到数据库自增组件,无需再查一次

2.缺少的话Java新增成功后无法获取主键id,会给后续业务带来id不存在或者空指针异常

3.前端post请求->controller接受参数->service组装实例->jdbcTemplate.update->KeyHolder执行insertSQL->mysql生成自增组件并返回->keyHolder获取->回填->组装vo->返回响应

4.只调用jdbcTemplate.update不传keyHolder,成功新增一行但不回填组件,给前端返回主键id为null

q2:
- 报错：`"<"运算符是为将来使用而保留的` （解析阶段直接拒绝，命令根本没执行）
- 两种替代：①`cmd /c "mysql -uroot -p --default-character-set=utf8mb4 task_db < 文件"` （字节直通）②`Get-Content -Raw -Encoding UTF8 文件 | mysql -uroot -p ...` （管道）③ 交互提示符下`source 文件`
- 升级处置 ：三次接触仍调不出 = 纪律问题不是智力问题。创建速查卡`docs/knowledge/cheatsheet-windows-commands.md` ，收录：mysql 执行 SQL 文件三法 +`mvn -f <pom路径>` 模式， 放工作区常驻可见位置 ，以后涉及这两类命令先查卡再敲

q3: 在无 pom 的目录下：`mvn spring-boot:run` 报什么错？走了哪条解析链？`mvn compile` 报什么错？为什么失败得快得多（0.1 秒 vs 3.5 秒）？
`mvn spring-boot:run` 报NoPluginFoundForPrefixException异常,走maven前缀->当前项目plugins->setting.xml->默认值,

`mvn compile` 报MissingProjectException,POM存在性检查没有就直接报错

q4:昨晚 POST 报 500，你第一步做的是什么动作？这个动作为什么能把故障域切成两半？如果 GET 也返回 500，头号嫌疑是什么？
第一步查询,可以判断是数据库问题还是代码问题直接切割影响域,如果get也返回500头号嫌疑是表结构问题

q5:RETURN_GENERATED_KEYS 开关写在代码的哪一行、哪个方法调用里？如果不开它，KeyHolder 盒子里会有什么？
- 开关不在`update` 上，在 PreparedStatementCreator lambda 里 ：`con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)` 的第二参数——造语句那一刻告诉 驱动 “执行完把自增键给我”
- 记忆锚点： 开关是对 JDBC 驱动说的，不是对 Spring 说的 ；Spring 只负责把驱动交回的钥匙放进盒子
- 不开：驱动没交钥匙 → 盒子空 →`getKey()` 返回 null →`.longValue()` 当场 NPE